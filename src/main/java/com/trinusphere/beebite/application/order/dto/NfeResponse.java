package com.trinusphere.beebite.application.order.dto;

public record NfeResponse(
        String orderId,
        String nfeNumber,
        String nfeKey,
        String emittedAt,
        String status,
        String protocol,
        String danfeUrl,
        String xmlUrl,
        String qrcodeUrl,
        String sefazMessage,
        String environment,
        String model
) {
    public NfeResponse(String orderId, String nfeNumber, String nfeKey, String emittedAt, String status) {
        this(orderId, nfeNumber, nfeKey, emittedAt, status, null, null, null, null, null, null, "65");
    }
}
