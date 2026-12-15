package com.trinusphere.beebite.infrastructure.fiscal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trinusphere.beebite.application.fiscal.port.FiscalEmitterPort;
import com.trinusphere.beebite.domain.fiscal.entity.StoreFiscalConfig;
import com.trinusphere.beebite.domain.order.entity.Order;
import com.trinusphere.beebite.domain.order.entity.OrderItem;
import com.trinusphere.beebite.domain.order.valueobject.OrderType;
import com.trinusphere.beebite.domain.order.valueobject.PaymentMethod;
import com.trinusphere.beebite.domain.fiscal.exception.FiscalEmissionException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Adapter HTTP para emissão de NFC-e (Modelo 65) via Focus NFe (compatível com SEFAZ-MA / SVRS).
 */
@ApplicationScoped
public class FocusNfeFiscalEmitterAdapter implements FiscalEmitterPort {

    private static final Logger LOG = Logger.getLogger(FocusNfeFiscalEmitterAdapter.class);
    private static final String HOMOLOGACAO_BASE_URL = "https://homologacao.focusnfe.com.br";
    private static final String PRODUCAO_BASE_URL = "https://api.focusnfe.com.br";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    @Inject
    ObjectMapper objectMapper;

    @Override
    public FiscalEmissionResult emitNfce(
            StoreFiscalConfig config,
            Order order,
            String referenceCode,
            String customerCpf,
            Map<UUID, ProductFiscalInfo> productFiscalMap) {

        String baseUrl = "PRODUCAO".equalsIgnoreCase(config.getEnvironment())
                ? PRODUCAO_BASE_URL
                : HOMOLOGACAO_BASE_URL;

        Map<String, Object> payload = buildFocusNfcePayload(config, order, customerCpf, productFiscalMap);

        try {
            String jsonBody = objectMapper.writeValueAsString(payload);
            String encodedRef = URLEncoder.encode(referenceCode, StandardCharsets.UTF_8);
            String basicAuth = Base64.getEncoder()
                    .encodeToString((config.getApiToken() + ":").getBytes(StandardCharsets.UTF_8));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/v2/nfce?ref=" + encodedRef))
                    .timeout(Duration.ofSeconds(30))
                    .header("Authorization", "Basic " + basicAuth)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int statusCode = response.statusCode();
            String body = response.body() != null ? response.body() : "";

            LOG.infof("[FOCUS-NFE] NFC-e ref=%s env=%s http=%d", referenceCode, config.getEnvironment(), statusCode);

            JsonNode root = body.isBlank() ? objectMapper.createObjectNode() : objectMapper.readTree(body);

            if (statusCode >= 200 && statusCode < 300) {
                String rawStatus = textOrNull(root, "status");
                String normalizedStatus = normalizeStatus(rawStatus);
                String sefazCode = textOrNull(root, "status_sefaz");
                String sefazMsg = textOrNull(root, "mensagem_sefaz");
                Integer serie = intOrNull(root, "serie");
                Integer numero = intOrNull(root, "numero");
                String chave = textOrNull(root, "chave_nfe");
                String protocolo = textOrNull(root, "protocolo");
                String danfePath = textOrNull(root, "caminho_danfe");
                String xmlPath = textOrNull(root, "caminho_xml_nota_fiscal");
                String qrcodeUrl = textOrNull(root, "qrcode_url");

                return new FiscalEmissionResult(
                        normalizedStatus,
                        sefazCode,
                        sefazMsg,
                        serie != null ? serie : config.getNfceSerie(),
                        numero,
                        chave,
                        protocolo,
                        toAbsoluteUrl(baseUrl, danfePath),
                        toAbsoluteUrl(baseUrl, xmlPath),
                        qrcodeUrl
                );
            }

            String errMsg = textOrNull(root, "mensagem");
            if (errMsg == null || errMsg.isBlank()) {
                errMsg = textOrNull(root, "mensagem_sefaz");
            }
            if (errMsg == null || errMsg.isBlank()) {
                errMsg = "Erro HTTP " + statusCode + " ao comunicar com Focus NFe.";
            }
            String errCode = textOrNull(root, "codigo");
            return new FiscalEmissionResult(
                    "REJEITADA",
                    errCode != null ? errCode : String.valueOf(statusCode),
                    errMsg,
                    config.getNfceSerie(),
                    null,
                    null,
                    null,
                    null,
                    null,
                    null
            );
        } catch (FiscalEmissionException e) {
            throw e;
        } catch (Exception e) {
            LOG.errorf(e, "[FOCUS-NFE] Falha ao emitir NFC-e ref=%s", referenceCode);
            throw new FiscalEmissionException("Falha de comunicação com a Focus NFe: " + e.getMessage());
        }
    }

    private Map<String, Object> buildFocusNfcePayload(
            StoreFiscalConfig config,
            Order order,
            String customerCpf,
            Map<UUID, ProductFiscalInfo> productFiscalMap) {

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("natureza_operacao", "VENDA AO CONSUMIDOR");
        body.put("data_emissao", OffsetDateTime.now(ZoneOffset.ofHours(-3)).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME));
        body.put("presenca_comprador", order.getType() == OrderType.DELIVERY ? "4" : "1");
        body.put("modalidade_frete", "9");

        // Emitente (SEFAZ-MA / São Luís)
        body.put("cnpj_emitente", config.getCnpj());
        body.put("nome_emitente", config.getLegalName());
        if (config.getTradeName() != null && !config.getTradeName().isBlank()) {
            body.put("nome_fantasia_emitente", config.getTradeName());
        }
        body.put("inscricao_estadual_emitente", config.getStateRegistration());
        body.put("regime_tributario_emitente", String.valueOf(config.getTaxRegime()));
        body.put("logradouro_emitente", config.getStreet());
        body.put("numero_emitente", config.getStreetNumber());
        if (config.getComplement() != null && !config.getComplement().isBlank()) {
            body.put("complemento_emitente", config.getComplement());
        }
        body.put("bairro_emitente", config.getNeighborhood());
        body.put("municipio_emitente", config.getCityName());
        body.put("uf_emitente", config.getStateUf());
        body.put("cep_emitente", config.getZipCode());

        // Destinatário opcional (CPF na nota)
        String cleanCpf = customerCpf != null ? customerCpf.replaceAll("\\D", "") : "";
        if (cleanCpf.length() == 11) {
            body.put("cpf_destinatario", cleanCpf);
            if (order.getCustomerName() != null && !order.getCustomerName().isBlank()) {
                body.put("nome_destinatario", order.getCustomerName().trim());
            }
        }

        // Itens
        List<Map<String, Object>> items = new ArrayList<>();
        BigDecimal totalProducts = BigDecimal.ZERO;
        int idx = 1;
        for (OrderItem item : order.getItems()) {
            ProductFiscalInfo fiscal = item.getProductId() != null ? productFiscalMap.get(item.getProductId()) : null;
            String ncm = firstNonBlank(fiscal != null ? fiscal.ncm() : null, config.getDefaultNcm(), "21069090");
            String cfop = firstNonBlank(fiscal != null ? fiscal.cfop() : null, config.getDefaultCfop(), "5102");
            String csosn = firstNonBlank(fiscal != null ? fiscal.csosn() : null, config.getDefaultCsosn(), "102");
            String origin = firstNonBlank(fiscal != null ? fiscal.originCode() : null, "0", "0");

            int qty = Math.max(1, item.getQuantity());
            BigDecimal lineTotal = item.getTotalPrice() != null
                    ? item.getTotalPrice().setScale(2, RoundingMode.HALF_UP)
                    : item.getUnitPrice().multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
            BigDecimal unitPrice = lineTotal.divide(BigDecimal.valueOf(qty), 2, RoundingMode.HALF_UP);
            totalProducts = totalProducts.add(lineTotal);

            Map<String, Object> itemMap = new LinkedHashMap<>();
            itemMap.put("numero_item", String.valueOf(idx));
            itemMap.put("codigo_produto", item.getProductId() != null ? item.getProductId().toString().substring(0, 8) : "ITEM" + idx);
            itemMap.put("descricao", item.getProductName());
            itemMap.put("codigo_ncm", ncm);
            itemMap.put("cfop", cfop);
            itemMap.put("unidade_comercial", "UN");
            itemMap.put("quantidade_comercial", String.valueOf(qty));
            itemMap.put("valor_unitario_comercial", unitPrice.toPlainString());
            itemMap.put("valor_bruto", lineTotal.toPlainString());
            itemMap.put("unidade_tributavel", "UN");
            itemMap.put("quantidade_tributavel", String.valueOf(qty));
            itemMap.put("valor_unitario_tributavel", unitPrice.toPlainString());
            itemMap.put("icms_origem", origin);
            itemMap.put("icms_situacao_tributaria", csosn);
            if (fiscal != null && fiscal.cest() != null && !fiscal.cest().isBlank()) {
                itemMap.put("cest", fiscal.cest().replaceAll("\\D", ""));
            }
            items.add(itemMap);
            idx++;
        }
        body.put("items", items);

        // Taxa de entrega como outras despesas acessórias, se houver
        BigDecimal deliveryCost = order.getDeliveryCost() != null ? order.getDeliveryCost().setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;
        BigDecimal totalPaid = totalProducts.add(deliveryCost);
        if (deliveryCost.compareTo(BigDecimal.ZERO) > 0 && !items.isEmpty()) {
            items.get(0).put("valor_outras_despesas", deliveryCost.toPlainString());
        }

        // Forma de pagamento
        Map<String, Object> paymentMap = new LinkedHashMap<>();
        paymentMap.put("forma_pagamento", mapPaymentMethod(order.getPaymentMethod()));
        paymentMap.put("valor_pagamento", totalPaid.toPlainString());
        body.put("formas_pagamento", List.of(paymentMap));

        return body;
    }

    private String mapPaymentMethod(PaymentMethod method) {
        if (method == null) return "99";
        return switch (method) {
            case DINHEIRO -> "01";
            case CREDITO -> "03";
            case DEBITO -> "04";
            case PIX -> "17";
        };
    }

    private String normalizeStatus(String raw) {
        if (raw == null) return "PROCESSANDO";
        return switch (raw.toLowerCase()) {
            case "autorizado" -> "AUTORIZADA";
            case "cancelado" -> "CANCELADA";
            case "erro_autorizacao", "denegado" -> "REJEITADA";
            default -> "PROCESSANDO";
        };
    }

    private String toAbsoluteUrl(String baseUrl, String path) {
        if (path == null || path.isBlank()) return null;
        if (path.startsWith("http://") || path.startsWith("https://")) return path;
        return baseUrl + (path.startsWith("/") ? path : "/" + path);
    }

    private String textOrNull(JsonNode node, String field) {
        if (node == null || !node.has(field) || node.get(field).isNull()) return null;
        String val = node.get(field).asText();
        return val.isBlank() ? null : val;
    }

    private Integer intOrNull(JsonNode node, String field) {
        if (node == null || !node.has(field) || node.get(field).isNull()) return null;
        try {
            return Integer.parseInt(node.get(field).asText().replaceAll("\\D", ""));
        } catch (Exception e) {
            return null;
        }
    }

    private String firstNonBlank(String a, String b, String fallback) {
        if (a != null && !a.isBlank()) return a.trim();
        if (b != null && !b.isBlank()) return b.trim();
        return fallback;
    }
}
