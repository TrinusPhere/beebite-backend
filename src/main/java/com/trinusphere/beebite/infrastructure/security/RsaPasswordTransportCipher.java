package com.trinusphere.beebite.infrastructure.security;

import com.trinusphere.beebite.application.auth.port.PasswordTransportCipher;
import com.trinusphere.beebite.domain.auth.exception.InvalidCredentialsException;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import javax.crypto.Cipher;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Base64;

@ApplicationScoped
public class RsaPasswordTransportCipher implements PasswordTransportCipher {

    private static final Logger LOG = Logger.getLogger(RsaPasswordTransportCipher.class);
    private static final OAEPParameterSpec OAEP_SHA256 = new OAEPParameterSpec(
            "SHA-256",
            "MGF1",
            MGF1ParameterSpec.SHA256,
            PSource.PSpecified.DEFAULT
    );

    @ConfigProperty(name = "mp.jwt.verify.publickey.location", defaultValue = "jwt/publicKey.pem")
    String publicKeyLocation;

    @ConfigProperty(name = "smallrye.jwt.sign.key.location", defaultValue = "jwt/privateKey.pem")
    String privateKeyLocation;

    private String publicKeyPem;
    private PrivateKey privateKey;

    @PostConstruct
    void init() {
        try {
            this.publicKeyPem = loadKeyText(publicKeyLocation);
            String privatePem = loadKeyText(privateKeyLocation);
            if (privatePem != null && !privatePem.isBlank()) {
                this.privateKey = parsePrivateKey(privatePem);
            }
        } catch (Exception e) {
            LOG.warnf("Não foi possível inicializar RsaPasswordTransportCipher: %s", e.getMessage());
        }
    }

    @Override
    public String getPublicKeyPem() {
        return publicKeyPem != null ? publicKeyPem : "";
    }

    @Override
    public String decryptIfEncrypted(String rawOrEncrypted) {
        if (rawOrEncrypted == null || !rawOrEncrypted.startsWith(PREFIX)) {
            return rawOrEncrypted;
        }
        if (privateKey == null) {
            throw new InvalidCredentialsException();
        }
        try {
            String base64 = rawOrEncrypted.substring(PREFIX.length()).trim();
            byte[] cipherBytes = Base64.getDecoder().decode(base64);
            Cipher cipher = Cipher.getInstance("RSA/ECB/OAEPPadding");
            cipher.init(Cipher.DECRYPT_MODE, privateKey, OAEP_SHA256);
            byte[] plainBytes = cipher.doFinal(cipherBytes);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            LOG.warn("Falha ao decifrar senha protegida por RSA-OAEP.");
            throw new InvalidCredentialsException();
        }
    }

    private String loadKeyText(String location) throws Exception {
        if (location == null || location.isBlank()) {
            return null;
        }
        String normalized = location.trim();
        if (normalized.startsWith("classpath:")) {
            normalized = normalized.substring("classpath:".length());
        }
        if (normalized.startsWith("file:")) {
            return Files.readString(Path.of(normalized.substring("file:".length())), StandardCharsets.UTF_8);
        }
        Path filePath = Path.of(normalized);
        if (Files.exists(filePath)) {
            return Files.readString(filePath, StandardCharsets.UTF_8);
        }
        try (InputStream is = Thread.currentThread().getContextClassLoader().getResourceAsStream(normalized)) {
            if (is == null) {
                return null;
            }
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private PrivateKey parsePrivateKey(String pem) throws Exception {
        String clean = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s+", "");
        byte[] decoded = Base64.getDecoder().decode(clean);
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(decoded));
    }
}
