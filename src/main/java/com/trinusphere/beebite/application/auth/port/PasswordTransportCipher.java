package com.trinusphere.beebite.application.auth.port;

/**
 * Port — decifra senhas trafegadas com proteção RSA-OAEP (prefixo ENC_RSA:)
 * mantendo 100% de retrocompatibilidade com clientes que enviam texto puro sobre TLS.
 */
public interface PasswordTransportCipher {

    String PREFIX = "ENC_RSA:";

    String getPublicKeyPem();

    String decryptIfEncrypted(String rawOrEncrypted);
}
