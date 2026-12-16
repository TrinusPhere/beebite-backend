package com.trinusphere.beebite.application.auth;

import com.trinusphere.beebite.application.auth.dto.AccessibleStoreResponse;
import com.trinusphere.beebite.application.auth.dto.LoginRequest;
import com.trinusphere.beebite.application.auth.dto.LoginResponse;
import com.trinusphere.beebite.application.auth.port.PasswordEncoder;
import com.trinusphere.beebite.application.auth.port.PasswordTransportCipher;
import com.trinusphere.beebite.application.auth.port.TokenProvider;
import com.trinusphere.beebite.application.sync.PullEdgeCatalogDeltaUseCase;
import com.trinusphere.beebite.domain.auth.entity.User;
import com.trinusphere.beebite.domain.auth.exception.InvalidCredentialsException;
import com.trinusphere.beebite.domain.auth.repository.UserRepository;
import com.trinusphere.beebite.domain.auth.valueobject.Permission;
import com.trinusphere.beebite.domain.auth.valueobject.Role;
import com.trinusphere.beebite.domain.shared.exception.ForbiddenAccessException;
import com.trinusphere.beebite.domain.store.entity.Store;
import com.trinusphere.beebite.domain.store.repository.StoreRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class LoginUseCase {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenProvider tokenProvider;
    private final ListAccessibleStoresUseCase listAccessibleStoresUseCase;
    private final StoreRepository storeRepository;
    private final PasswordTransportCipher passwordTransportCipher;
    private final PullEdgeCatalogDeltaUseCase pullEdgeCatalogDeltaUseCase;

    public LoginUseCase(UserRepository userRepository, PasswordEncoder passwordEncoder, TokenProvider tokenProvider) {
        this(userRepository, passwordEncoder, tokenProvider, null, null, null, null);
    }

    public LoginUseCase(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            TokenProvider tokenProvider,
            ListAccessibleStoresUseCase listAccessibleStoresUseCase) {
        this(userRepository, passwordEncoder, tokenProvider, listAccessibleStoresUseCase, null, null, null);
    }

    public LoginUseCase(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            TokenProvider tokenProvider,
            ListAccessibleStoresUseCase listAccessibleStoresUseCase,
            StoreRepository storeRepository) {
        this(userRepository, passwordEncoder, tokenProvider, listAccessibleStoresUseCase, storeRepository, null, null);
    }

    public LoginUseCase(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            TokenProvider tokenProvider,
            ListAccessibleStoresUseCase listAccessibleStoresUseCase,
            StoreRepository storeRepository,
            PasswordTransportCipher passwordTransportCipher) {
        this(userRepository, passwordEncoder, tokenProvider, listAccessibleStoresUseCase, storeRepository,
                passwordTransportCipher, null);
    }

    @Inject
    public LoginUseCase(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            TokenProvider tokenProvider,
            ListAccessibleStoresUseCase listAccessibleStoresUseCase,
            StoreRepository storeRepository,
            PasswordTransportCipher passwordTransportCipher,
            PullEdgeCatalogDeltaUseCase pullEdgeCatalogDeltaUseCase) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.listAccessibleStoresUseCase = listAccessibleStoresUseCase;
        this.storeRepository = storeRepository;
        this.passwordTransportCipher = passwordTransportCipher;
        this.pullEdgeCatalogDeltaUseCase = pullEdgeCatalogDeltaUseCase;
    }

    public LoginResponse execute(LoginRequest request) {
        String cleanLogin = request.login() != null ? request.login().trim() : "";
        String rawPassword = passwordTransportCipher != null
                ? passwordTransportCipher.decryptIfEncrypted(request.password())
                : request.password();

        User user = resolveAuthenticatedUser(cleanLogin, rawPassword);
        if (user == null && pullEdgeCatalogDeltaUseCase != null && pullEdgeCatalogDeltaUseCase.isEdgeMode()) {
            // Opção híbrida (Edge): tenta um pull sob demanda imediato da Nuvem para capturar
            // usuários recém-criados ou senhas recém-alteradas pelo celular, sem quebrar modo offline.
            pullEdgeCatalogDeltaUseCase.execute();
            user = resolveAuthenticatedUser(cleanLogin, rawPassword);
        }
        if (user == null) {
            throw new InvalidCredentialsException();
        }

        UUID effectiveStoreId = user.getStoreId();
        List<AccessibleStoreResponse> accessibleStores = (listAccessibleStoresUseCase != null && user.getId() != null)
                ? listAccessibleStoresUseCase.execute(user.getId(), effectiveStoreId)
                : List.of();

        if (user.getRole() != Role.SUPER_ADMIN) {
            if (listAccessibleStoresUseCase != null && user.getId() != null) {
                String currentStoreIdStr = effectiveStoreId.toString();
                boolean homeStoreAccessible = accessibleStores.stream()
                        .anyMatch(s -> s.storeId().equals(currentStoreIdStr) && s.storeActive());

                if (!homeStoreAccessible) {
                    Optional<AccessibleStoreResponse> activeAlternative = accessibleStores.stream()
                            .filter(AccessibleStoreResponse::storeActive)
                            .findFirst();
                    if (activeAlternative.isEmpty()) {
                        throw new ForbiddenAccessException(
                                "Unidade suspensa ou inativa no SaaS. Entre em contato com o suporte Trinusphere.");
                    }
                    effectiveStoreId = UUID.fromString(activeAlternative.get().storeId());
                    accessibleStores = listAccessibleStoresUseCase.execute(user.getId(), effectiveStoreId);
                }
            } else if (storeRepository != null) {
                Optional<Store> primaryStoreOpt = storeRepository.findById(user.getStoreId());
                if (primaryStoreOpt.isPresent() && !primaryStoreOpt.get().isActive()) {
                    throw new ForbiddenAccessException(
                            "Unidade suspensa ou inativa no SaaS. Entre em contato com o suporte Trinusphere.");
                }
            }
        }

        String finalStoreIdStr = effectiveStoreId.toString();
        AccessibleStoreResponse activeAccess = accessibleStores.stream()
                .filter(s -> s.storeId().equals(finalStoreIdStr))
                .findFirst()
                .orElse(null);

        Role effectiveRole = (activeAccess != null && activeAccess.role() != null)
                ? Role.valueOf(activeAccess.role())
                : user.getRole();
        List<Permission> effectivePermissions = (activeAccess != null && activeAccess.permissions() != null)
                ? activeAccess.permissions().stream().map(Permission::fromValue).toList()
                : user.getPermissions();

        boolean matchesPrimaryDefaults = effectiveStoreId.equals(user.getStoreId())
                && effectiveRole == user.getRole()
                && effectivePermissions.equals(user.getPermissions());

        String token = matchesPrimaryDefaults
                ? tokenProvider.generateToken(user)
                : tokenProvider.generateTokenForStore(user, effectiveStoreId, effectiveRole, effectivePermissions);

        List<String> perms = effectivePermissions.stream().map(Permission::getValue).toList();

        return new LoginResponse(
                token,
                86400L,
                new LoginResponse.UserSummary(
                        user.getId() != null ? user.getId().toString() : null,
                        user.getName(),
                        user.getLogin(),
                        effectiveRole.name(),
                        perms,
                        finalStoreIdStr
                ),
                accessibleStores
        );
    }

    private User resolveAuthenticatedUser(String cleanLogin, String rawPassword) {
        Optional<User> opt = userRepository.findByLogin(cleanLogin);
        if (opt.isEmpty()) {
            return null;
        }
        User candidate = opt.get();
        if (!candidate.isActive()) {
            return null;
        }
        if (!passwordEncoder.matches(rawPassword, candidate.getPasswordHash())) {
            return null;
        }
        return candidate;
    }
}
