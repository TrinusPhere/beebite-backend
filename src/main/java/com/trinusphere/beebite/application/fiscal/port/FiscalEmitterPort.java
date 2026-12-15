package com.trinusphere.beebite.application.fiscal.port;

import com.trinusphere.beebite.domain.fiscal.entity.StoreFiscalConfig;
import com.trinusphere.beebite.domain.order.entity.Order;

import java.util.Map;
import java.util.UUID;

public interface FiscalEmitterPort {

    record ProductFiscalInfo(String ncm, String cfop, String csosn, String cest, String originCode) {
    }

    record FiscalEmissionResult(
            String status,
            String sefazStatusCode,
            String sefazMessage,
            Integer serie,
            Integer number,
            String accessKey,
            String protocol,
            String danfeUrl,
            String xmlUrl,
            String qrcodeUrl
    ) {
    }

    FiscalEmissionResult emitNfce(
            StoreFiscalConfig config,
            Order order,
            String referenceCode,
            String customerCpf,
            Map<UUID, ProductFiscalInfo> productFiscalMap
    );
}
