package com.trinusphere.beebite.infrastructure.persistence.panache.repository;

import com.trinusphere.beebite.domain.fiscal.entity.StoreFiscalConfig;
import com.trinusphere.beebite.domain.fiscal.repository.StoreFiscalConfigRepository;
import com.trinusphere.beebite.infrastructure.persistence.panache.entity.StoreFiscalConfigEntity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class PanacheStoreFiscalConfigRepository implements StoreFiscalConfigRepository {

    @Inject
    EntityManager em;

    @Override
    public Optional<StoreFiscalConfig> findByStoreId(UUID storeId) {
        return StoreFiscalConfigEntity.<StoreFiscalConfigEntity>find("storeId", storeId)
                .firstResultOptional()
                .map(this::toDomain);
    }

    @Override
    @Transactional
    public StoreFiscalConfig save(StoreFiscalConfig c) {
        StoreFiscalConfigEntity e = c.getId() != null
                ? em.find(StoreFiscalConfigEntity.class, c.getId())
                : StoreFiscalConfigEntity.<StoreFiscalConfigEntity>find("storeId", c.getStoreId()).firstResult();
        if (e == null) {
            e = new StoreFiscalConfigEntity();
            e.storeId = c.getStoreId();
            e.createdAt = c.getCreatedAt() != null ? c.getCreatedAt() : LocalDateTime.now();
        }
        e.provider = c.getProvider();
        e.environment = c.getEnvironment();
        e.apiToken = c.getApiToken();
        e.cnpj = c.getCnpj();
        e.legalName = c.getLegalName();
        e.tradeName = c.getTradeName();
        e.stateRegistration = c.getStateRegistration();
        e.taxRegime = (short) c.getTaxRegime();
        e.street = c.getStreet();
        e.streetNumber = c.getStreetNumber();
        e.complement = c.getComplement();
        e.neighborhood = c.getNeighborhood();
        e.cityName = c.getCityName();
        e.cityIbgeCode = c.getCityIbgeCode();
        e.stateUf = c.getStateUf();
        e.zipCode = c.getZipCode();
        e.nfceSerie = c.getNfceSerie();
        e.nfceNextNumber = c.getNfceNextNumber();
        e.cscId = c.getCscId();
        e.cscToken = c.getCscToken();
        e.defaultNcm = c.getDefaultNcm();
        e.defaultCfop = c.getDefaultCfop();
        e.defaultCsosn = c.getDefaultCsosn();
        e.updatedAt = LocalDateTime.now();

        if (e.id == null) {
            em.persist(e);
        } else {
            e = em.merge(e);
        }
        em.flush();
        return toDomain(e);
    }

    private StoreFiscalConfig toDomain(StoreFiscalConfigEntity e) {
        return StoreFiscalConfig.reconstitute(
                e.id, e.storeId, e.provider, e.environment, e.apiToken,
                e.cnpj, e.legalName, e.tradeName, e.stateRegistration, e.taxRegime,
                e.street, e.streetNumber, e.complement, e.neighborhood,
                e.cityName, e.cityIbgeCode, e.stateUf, e.zipCode,
                e.nfceSerie, e.nfceNextNumber, e.cscId, e.cscToken,
                e.defaultNcm, e.defaultCfop, e.defaultCsosn,
                e.createdAt, e.updatedAt
        );
    }
}
