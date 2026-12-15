package com.trinusphere.beebite.domain.fiscal.repository;

import com.trinusphere.beebite.domain.fiscal.entity.StoreFiscalConfig;

import java.util.Optional;
import java.util.UUID;

public interface StoreFiscalConfigRepository {

    Optional<StoreFiscalConfig> findByStoreId(UUID storeId);

    StoreFiscalConfig save(StoreFiscalConfig config);
}
