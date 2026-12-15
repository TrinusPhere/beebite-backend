package com.trinusphere.beebite.application.fiscal.dto;

public record StoreFiscalConfigRequest(
        String provider,
        String environment,
        String apiToken,
        String cnpj,
        String legalName,
        String tradeName,
        String stateRegistration,
        Integer taxRegime,
        String street,
        String streetNumber,
        String complement,
        String neighborhood,
        String cityName,
        String cityIbgeCode,
        String stateUf,
        String zipCode,
        Integer nfceSerie,
        Integer nfceNextNumber,
        String cscId,
        String cscToken,
        String defaultNcm,
        String defaultCfop,
        String defaultCsosn
) {
}
