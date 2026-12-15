package com.trinusphere.beebite.domain.fiscal.entity;

import com.trinusphere.beebite.domain.shared.StoreGuard;

import java.time.LocalDateTime;
import java.util.UUID;

public class FiscalDocument implements StoreGuard.StoreScoped {

    private UUID id;
    private final UUID storeId;
    private final UUID orderId;
    private final String provider;
    private final String referenceCode;
    private final String model;
    private final String environment;
    private Integer serie;
    private Integer number;
    private String accessKey;
    private String protocol;
    private String status;
    private String sefazStatusCode;
    private String sefazMessage;
    private String danfeUrl;
    private String xmlUrl;
    private String qrcodeUrl;
    private String customerCpf;
    private LocalDateTime issuedAt;
    private LocalDateTime updatedAt;

    public FiscalDocument(UUID storeId, UUID orderId, String provider, String referenceCode,
                          String model, String environment, String customerCpf) {
        this.storeId = storeId;
        this.orderId = orderId;
        this.provider = provider;
        this.referenceCode = referenceCode;
        this.model = model;
        this.environment = environment;
        this.customerCpf = customerCpf;
        this.status = "PROCESSANDO";
        this.issuedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @SuppressWarnings("java:S107")
    public static FiscalDocument reconstitute(
            UUID id, UUID storeId, UUID orderId, String provider, String referenceCode,
            String model, String environment, Integer serie, Integer number,
            String accessKey, String protocol, String status, String sefazStatusCode,
            String sefazMessage, String danfeUrl, String xmlUrl, String qrcodeUrl,
            String customerCpf, LocalDateTime issuedAt, LocalDateTime updatedAt) {
        FiscalDocument doc = new FiscalDocument(storeId, orderId, provider, referenceCode, model, environment, customerCpf);
        doc.id = id;
        doc.serie = serie;
        doc.number = number;
        doc.accessKey = accessKey;
        doc.protocol = protocol;
        doc.status = status;
        doc.sefazStatusCode = sefazStatusCode;
        doc.sefazMessage = sefazMessage;
        doc.danfeUrl = danfeUrl;
        doc.xmlUrl = xmlUrl;
        doc.qrcodeUrl = qrcodeUrl;
        doc.issuedAt = issuedAt;
        doc.updatedAt = updatedAt;
        return doc;
    }

    public void applyGatewayResult(
            String status, String sefazStatusCode, String sefazMessage,
            Integer serie, Integer number, String accessKey, String protocol,
            String danfeUrl, String xmlUrl, String qrcodeUrl) {
        this.status = status;
        this.sefazStatusCode = sefazStatusCode;
        this.sefazMessage = sefazMessage;
        this.serie = serie;
        this.number = number;
        this.accessKey = accessKey;
        this.protocol = protocol;
        this.danfeUrl = danfeUrl;
        this.xmlUrl = xmlUrl;
        this.qrcodeUrl = qrcodeUrl;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isAuthorized() {
        return "AUTORIZADA".equalsIgnoreCase(status);
    }

    public UUID getId() { return id; }
    @Override public UUID getStoreId() { return storeId; }
    public UUID getOrderId() { return orderId; }
    public String getProvider() { return provider; }
    public String getReferenceCode() { return referenceCode; }
    public String getModel() { return model; }
    public String getEnvironment() { return environment; }
    public Integer getSerie() { return serie; }
    public Integer getNumber() { return number; }
    public String getAccessKey() { return accessKey; }
    public String getProtocol() { return protocol; }
    public String getStatus() { return status; }
    public String getSefazStatusCode() { return sefazStatusCode; }
    public String getSefazMessage() { return sefazMessage; }
    public String getDanfeUrl() { return danfeUrl; }
    public String getXmlUrl() { return xmlUrl; }
    public String getQrcodeUrl() { return qrcodeUrl; }
    public String getCustomerCpf() { return customerCpf; }
    public LocalDateTime getIssuedAt() { return issuedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
