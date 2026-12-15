package com.trinusphere.beebite.application.fiscal;

import com.trinusphere.beebite.application.fiscal.dto.StoreFiscalConfigResponse;
import com.trinusphere.beebite.domain.fiscal.entity.StoreFiscalConfig;
import com.trinusphere.beebite.domain.fiscal.repository.StoreFiscalConfigRepository;
import com.trinusphere.beebite.domain.store.repository.StoreRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.UUID;

@ApplicationScoped
public class GetStoreFiscalConfigUseCase {

    private final StoreFiscalConfigRepository repository;
    private final StoreRepository storeRepository;

    @Inject
    public GetStoreFiscalConfigUseCase(StoreFiscalConfigRepository repository, StoreRepository storeRepository) {
        this.repository = repository;
        this.storeRepository = storeRepository;
    }

    public StoreFiscalConfigResponse execute(UUID storeId) {
        StoreFiscalConfig config = repository.findByStoreId(storeId).orElseGet(() -> {
            StoreFiscalConfig defaults = new StoreFiscalConfig(storeId);
            if (storeRepository != null) {
                storeRepository.findById(storeId).ifPresent(store -> defaults.update(
                        "FOCUS_NFE", "HOMOLOGACAO", null,
                        store.getCnpj(), store.getName(), store.getName(), null, 1,
                        null, null, null, null,
                        "São Luís", "2111300", "MA", null,
                        1, 1, null, null,
                        "21069090", "5102", "102"
                ));
            }
            return defaults;
        });
        return StoreFiscalConfigResponse.from(config);
    }
}
