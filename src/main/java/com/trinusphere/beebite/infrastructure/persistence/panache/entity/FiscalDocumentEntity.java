package com.trinusphere.beebite.infrastructure.persistence.panache.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "fiscal_document")
public class FiscalDocumentEntity extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    public UUID id;

    @Column(name = "store_id", nullable = false)
    public UUID storeId;

    @Column(name = "order_id", nullable = false)
    public UUID orderId;

    @Column(name = "provider", nullable = false, length = 30)
    public String provider = "FOCUS_NFE";

    @Column(name = "reference_code", nullable = false, unique = true, length = 120)
    public String referenceCode;

    @Column(name = "model", nullable = false, length = 5)
    public String model = "65";

    @Column(name = "environment", nullable = false, length = 20)
    public String environment = "HOMOLOGACAO";

    @Column(name = "serie")
    public Integer serie;

    @Column(name = "number")
    public Integer number;

    @Column(name = "access_key", length = 60)
    public String accessKey;

    @Column(name = "protocol", length = 60)
    public String protocol;

    @Column(name = "status", nullable = false, length = 30)
    public String status;

    @Column(name = "sefaz_status_code", length = 20)
    public String sefazStatusCode;

    @Column(name = "sefaz_message", columnDefinition = "TEXT")
    public String sefazMessage;

    @Column(name = "danfe_url", columnDefinition = "TEXT")
    public String danfeUrl;

    @Column(name = "xml_url", columnDefinition = "TEXT")
    public String xmlUrl;

    @Column(name = "qrcode_url", columnDefinition = "TEXT")
    public String qrcodeUrl;

    @Column(name = "customer_cpf", length = 20)
    public String customerCpf;

    @Column(name = "issued_at", nullable = false)
    public LocalDateTime issuedAt;

    @Column(name = "updated_at", nullable = false)
    public LocalDateTime updatedAt;
}
