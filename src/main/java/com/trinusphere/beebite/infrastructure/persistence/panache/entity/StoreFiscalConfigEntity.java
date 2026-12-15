package com.trinusphere.beebite.infrastructure.persistence.panache.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "store_fiscal_config")
public class StoreFiscalConfigEntity extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    public UUID id;

    @Column(name = "store_id", nullable = false, unique = true)
    public UUID storeId;

    @Column(name = "provider", nullable = false, length = 30)
    public String provider = "FOCUS_NFE";

    @Column(name = "environment", nullable = false, length = 20)
    public String environment = "HOMOLOGACAO";

    @Column(name = "api_token", columnDefinition = "TEXT")
    public String apiToken;

    @Column(name = "cnpj", length = 20)
    public String cnpj;

    @Column(name = "legal_name", length = 200)
    public String legalName;

    @Column(name = "trade_name", length = 200)
    public String tradeName;

    @Column(name = "state_registration", length = 30)
    public String stateRegistration;

    @Column(name = "tax_regime", nullable = false)
    public short taxRegime = 1;

    @Column(name = "street", length = 200)
    public String street;

    @Column(name = "street_number", length = 30)
    public String streetNumber;

    @Column(name = "complement", length = 120)
    public String complement;

    @Column(name = "neighborhood", length = 120)
    public String neighborhood;

    @Column(name = "city_name", length = 120)
    public String cityName = "São Luís";

    @Column(name = "city_ibge_code", length = 10)
    public String cityIbgeCode = "2111300";

    @Column(name = "state_uf", length = 2)
    public String stateUf = "MA";

    @Column(name = "zip_code", length = 15)
    public String zipCode;

    @Column(name = "nfce_serie", nullable = false)
    public int nfceSerie = 1;

    @Column(name = "nfce_next_number", nullable = false)
    public int nfceNextNumber = 1;

    @Column(name = "csc_id", length = 20)
    public String cscId;

    @Column(name = "csc_token", length = 120)
    public String cscToken;

    @Column(name = "default_ncm", length = 10)
    public String defaultNcm = "21069090";

    @Column(name = "default_cfop", length = 10)
    public String defaultCfop = "5102";

    @Column(name = "default_csosn", length = 10)
    public String defaultCsosn = "102";

    @Column(name = "created_at", nullable = false)
    public LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    public LocalDateTime updatedAt;
}
