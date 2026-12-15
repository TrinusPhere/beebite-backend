package com.trinusphere.beebite.application.fiscal;

import com.trinusphere.beebite.application.fiscal.dto.StoreFiscalConfigRequest;
import com.trinusphere.beebite.application.fiscal.dto.StoreFiscalConfigResponse;
import com.trinusphere.beebite.domain.fiscal.entity.StoreFiscalConfig;
import com.trinusphere.beebite.domain.fiscal.repository.StoreFiscalConfigRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.UUID;

@ApplicationScoped
public class SaveStoreFiscalConfigUseCase {

    private final StoreFiscalConfigRepository repository;

    @Inject
    public SaveStoreFiscalConfigUseCase(StoreFiscalConfigRepository repository) {
        this.repository = repository;
    }

    public StoreFiscalConfigResponse execute(UUID storeId, StoreFiscalConfigRequest req) {
        StoreFiscalConfig config = repository.findByStoreId(storeId)
                .orElseGet(() -> new StoreFiscalConfig(storeId));

        config.update(
                req.provider(),
                req.environment(),
                req.apiToken(),
                req.cnpj(),
                req.legalName(),
                req.tradeName(),
                req.stateRegistration(),
                req.taxRegime() != null ? req.taxRegime() : 1,
                req.street(),
                req.streetNumber(),
                req.complement(),
                req.neighborhood(),
                req.cityName(),
                req.cityIbgeCode(),
                req.stateUf(),
                req.zipCode(),
                req.nfceSerie() != null ? req.nfceSerie() : 1,
                req.nfceNextNumber() != null ? req.nfceNextNumber() : 1,
                req.cscId(),
                req.cscToken(),
                req.defaultNcm(),
                req.defaultCfop(),
                req.defaultCsosn()
        );

        StoreFiscalConfig saved = repository.save(config);
        return StoreFiscalConfigResponse.from(saved);
    }
}
