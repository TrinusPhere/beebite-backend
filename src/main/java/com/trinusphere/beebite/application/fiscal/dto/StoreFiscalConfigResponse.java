package com.trinusphere.beebite.application.fiscal.dto;

import com.trinusphere.beebite.domain.fiscal.entity.StoreFiscalConfig;

public record StoreFiscalConfigResponse(
        String storeId,
        String provider,
        String environment,
        boolean hasApiToken,
        boolean hasCscToken,
        boolean readyForNfce,
        String cnpj,
        String legalName,
        String tradeName,
        String stateRegistration,
        int taxRegime,
        String street,
        String streetNumber,
        String complement,
        String neighborhood,
        String cityName,
        String cityIbgeCode,
        String stateUf,
        String zipCode,
        int nfceSerie,
        int nfceNextNumber,
        String cscId,
        String defaultNcm,
        String defaultCfop,
        String defaultCsosn
) {
    public static StoreFiscalConfigResponse from(StoreFiscalConfig c) {
        return new StoreFiscalConfigResponse(
                c.getStoreId().toString(),
                c.getProvider(),
                c.getEnvironment(),
                c.getApiToken() != null && !c.getApiToken().isBlank(),
                c.getCscToken() != null && !c.getCscToken().isBlank(),
                c.isReadyForNfce(),
                c.getCnpj(),
                c.getLegalName(),
                c.getTradeName(),
                c.getStateRegistration(),
                c.getTaxRegime(),
                c.getStreet(),
                c.getStreetNumber(),
                c.getComplement(),
                c.getNeighborhood(),
                c.getCityName(),
                c.getCityIbgeCode(),
                c.getStateUf(),
                c.getZipCode(),
                c.getNfceSerie(),
                c.getNfceNextNumber(),
                c.getCscId(),
                c.getDefaultNcm(),
                c.getDefaultCfop(),
                c.getDefaultCsosn()
        );
    }
}
