package com.trinusphere.beebite.domain.fiscal.entity;

import com.trinusphere.beebite.domain.shared.StoreGuard;

import java.time.LocalDateTime;
import java.util.UUID;

public class StoreFiscalConfig implements StoreGuard.StoreScoped {

    private UUID id;
    private final UUID storeId;
    private String provider;
    private String environment;
    private String apiToken;
    private String cnpj;
    private String legalName;
    private String tradeName;
    private String stateRegistration;
    private int taxRegime;
    private String street;
    private String streetNumber;
    private String complement;
    private String neighborhood;
    private String cityName;
    private String cityIbgeCode;
    private String stateUf;
    private String zipCode;
    private int nfceSerie;
    private int nfceNextNumber;
    private String cscId;
    private String cscToken;
    private String defaultNcm;
    private String defaultCfop;
    private String defaultCsosn;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public StoreFiscalConfig(UUID storeId) {
        if (storeId == null) {
            throw new IllegalArgumentException("storeId é obrigatório");
        }
        this.storeId = storeId;
        this.provider = "FOCUS_NFE";
        this.environment = "HOMOLOGACAO";
        this.taxRegime = 1;
        this.cityName = "São Luís";
        this.cityIbgeCode = "2111300";
        this.stateUf = "MA";
        this.nfceSerie = 1;
        this.nfceNextNumber = 1;
        this.defaultNcm = "21069090";
        this.defaultCfop = "5102";
        this.defaultCsosn = "102";
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @SuppressWarnings("java:S107")
    public static StoreFiscalConfig reconstitute(
            UUID id, UUID storeId, String provider, String environment, String apiToken,
            String cnpj, String legalName, String tradeName, String stateRegistration, int taxRegime,
            String street, String streetNumber, String complement, String neighborhood,
            String cityName, String cityIbgeCode, String stateUf, String zipCode,
            int nfceSerie, int nfceNextNumber, String cscId, String cscToken,
            String defaultNcm, String defaultCfop, String defaultCsosn,
            LocalDateTime createdAt, LocalDateTime updatedAt) {
        StoreFiscalConfig cfg = new StoreFiscalConfig(storeId);
        cfg.id = id;
        cfg.provider = provider != null ? provider : "FOCUS_NFE";
        cfg.environment = environment != null ? environment : "HOMOLOGACAO";
        cfg.apiToken = apiToken;
        cfg.cnpj = cnpj;
        cfg.legalName = legalName;
        cfg.tradeName = tradeName;
        cfg.stateRegistration = stateRegistration;
        cfg.taxRegime = taxRegime > 0 ? taxRegime : 1;
        cfg.street = street;
        cfg.streetNumber = streetNumber;
        cfg.complement = complement;
        cfg.neighborhood = neighborhood;
        cfg.cityName = cityName;
        cfg.cityIbgeCode = cityIbgeCode;
        cfg.stateUf = stateUf;
        cfg.zipCode = zipCode;
        cfg.nfceSerie = nfceSerie > 0 ? nfceSerie : 1;
        cfg.nfceNextNumber = nfceNextNumber > 0 ? nfceNextNumber : 1;
        cfg.cscId = cscId;
        cfg.cscToken = cscToken;
        cfg.defaultNcm = defaultNcm != null ? defaultNcm : "21069090";
        cfg.defaultCfop = defaultCfop != null ? defaultCfop : "5102";
        cfg.defaultCsosn = defaultCsosn != null ? defaultCsosn : "102";
        cfg.createdAt = createdAt;
        cfg.updatedAt = updatedAt;
        return cfg;
    }

    @SuppressWarnings("java:S107")
    public void update(
            String provider, String environment, String apiToken,
            String cnpj, String legalName, String tradeName, String stateRegistration, int taxRegime,
            String street, String streetNumber, String complement, String neighborhood,
            String cityName, String cityIbgeCode, String stateUf, String zipCode,
            int nfceSerie, int nfceNextNumber, String cscId, String cscToken,
            String defaultNcm, String defaultCfop, String defaultCsosn) {
        this.provider = (provider != null && !provider.isBlank()) ? provider.trim().toUpperCase() : "FOCUS_NFE";
        this.environment = "PRODUCAO".equalsIgnoreCase(environment) ? "PRODUCAO" : "HOMOLOGACAO";
        if (apiToken != null && !apiToken.isBlank()) {
            this.apiToken = apiToken.trim();
        }
        this.cnpj = digitsOnly(cnpj);
        this.legalName = trimOrNull(legalName);
        this.tradeName = trimOrNull(tradeName);
        this.stateRegistration = digitsOnly(stateRegistration);
        this.taxRegime = (taxRegime >= 1 && taxRegime <= 3) ? taxRegime : 1;
        this.street = trimOrNull(street);
        this.streetNumber = trimOrNull(streetNumber);
        this.complement = trimOrNull(complement);
        this.neighborhood = trimOrNull(neighborhood);
        this.cityName = trimOrDefault(cityName, "São Luís");
        this.cityIbgeCode = digitsOrDefault(cityIbgeCode, "2111300");
        this.stateUf = (stateUf != null && !stateUf.isBlank()) ? stateUf.trim().toUpperCase() : "MA";
        this.zipCode = digitsOnly(zipCode);
        this.nfceSerie = nfceSerie > 0 ? nfceSerie : 1;
        this.nfceNextNumber = nfceNextNumber > 0 ? nfceNextNumber : 1;
        this.cscId = trimOrNull(cscId);
        if (cscToken != null && !cscToken.isBlank()) {
            this.cscToken = cscToken.trim();
        }
        this.defaultNcm = digitsOrDefault(defaultNcm, "21069090");
        this.defaultCfop = digitsOrDefault(defaultCfop, "5102");
        this.defaultCsosn = digitsOrDefault(defaultCsosn, "102");
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isReadyForNfce() {
        return apiToken != null && !apiToken.isBlank()
                && cnpj != null && cnpj.length() == 14
                && legalName != null && !legalName.isBlank()
                && stateRegistration != null && !stateRegistration.isBlank()
                && street != null && !street.isBlank()
                && streetNumber != null && !streetNumber.isBlank()
                && neighborhood != null && !neighborhood.isBlank()
                && zipCode != null && zipCode.length() == 8;
    }

    private static String digitsOnly(String value) {
        if (value == null) return null;
        String d = value.replaceAll("\\D", "");
        return d.isEmpty() ? null : d;
    }

    private static String digitsOrDefault(String value, String fallback) {
        String d = digitsOnly(value);
        return d != null ? d : fallback;
    }

    private static String trimOrNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }

    private static String trimOrDefault(String value, String fallback) {
        String t = trimOrNull(value);
        return t != null ? t : fallback;
    }

    public UUID getId() { return id; }
    @Override public UUID getStoreId() { return storeId; }
    public String getProvider() { return provider; }
    public String getEnvironment() { return environment; }
    public String getApiToken() { return apiToken; }
    public String getCnpj() { return cnpj; }
    public String getLegalName() { return legalName; }
    public String getTradeName() { return tradeName; }
    public String getStateRegistration() { return stateRegistration; }
    public int getTaxRegime() { return taxRegime; }
    public String getStreet() { return street; }
    public String getStreetNumber() { return streetNumber; }
    public String getComplement() { return complement; }
    public String getNeighborhood() { return neighborhood; }
    public String getCityName() { return cityName; }
    public String getCityIbgeCode() { return cityIbgeCode; }
    public String getStateUf() { return stateUf; }
    public String getZipCode() { return zipCode; }
    public int getNfceSerie() { return nfceSerie; }
    public int getNfceNextNumber() { return nfceNextNumber; }
    public String getCscId() { return cscId; }
    public String getCscToken() { return cscToken; }
    public String getDefaultNcm() { return defaultNcm; }
    public String getDefaultCfop() { return defaultCfop; }
    public String getDefaultCsosn() { return defaultCsosn; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
