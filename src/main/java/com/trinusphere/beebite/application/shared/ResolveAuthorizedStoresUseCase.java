package com.trinusphere.beebite.application.shared;

import com.trinusphere.beebite.application.auth.ListAccessibleStoresUseCase;
import com.trinusphere.beebite.application.auth.dto.AccessibleStoreResponse;
import com.trinusphere.beebite.domain.shared.exception.ForbiddenAccessException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Resolve quais lojas um gestor pode consultar em visões consolidadas (scope=all)
 * ou filtradas por loja específica (storeId=...), garantindo isolamento multi-tenant.
 */
@ApplicationScoped
public class ResolveAuthorizedStoresUseCase {

    private final ListAccessibleStoresUseCase listAccessibleStoresUseCase;

    @Inject
    public ResolveAuthorizedStoresUseCase(ListAccessibleStoresUseCase listAccessibleStoresUseCase) {
        this.listAccessibleStoresUseCase = listAccessibleStoresUseCase;
    }

    public List<UUID> execute(UUID userId, UUID activeStoreId, String scope, String requestedStoreId) {
        boolean isAll = scope != null && "all".equalsIgnoreCase(scope.trim());
        boolean hasExplicitStore = requestedStoreId != null && !requestedStoreId.isBlank();

        if (!isAll && !hasExplicitStore) {
            return List.of(activeStoreId);
        }

        List<AccessibleStoreResponse> accessible = listAccessibleStoresUseCase.execute(userId, activeStoreId);
        List<UUID> authorizedIds = accessible.stream()
                .filter(AccessibleStoreResponse::storeActive)
                .map(s -> UUID.fromString(s.storeId()))
                .distinct()
                .toList();

        if (isAll) {
            return authorizedIds.isEmpty() ? List.of(activeStoreId) : authorizedIds;
        }

        UUID targetId = UUID.fromString(requestedStoreId.trim());
        Set<UUID> authorizedSet = authorizedIds.stream().collect(Collectors.toSet());
        if (!authorizedSet.contains(targetId) && !targetId.equals(activeStoreId)) {
            throw new ForbiddenAccessException("Você não possui acesso à unidade selecionada.");
        }
        return List.of(targetId);
    }
}
