package com.trinusphere.beebite.application.order;

import com.trinusphere.beebite.application.fiscal.port.FiscalEmitterPort;
import com.trinusphere.beebite.application.order.dto.NfeResponse;
import com.trinusphere.beebite.domain.fiscal.entity.FiscalDocument;
import com.trinusphere.beebite.domain.fiscal.entity.StoreFiscalConfig;
import com.trinusphere.beebite.domain.fiscal.repository.FiscalDocumentRepository;
import com.trinusphere.beebite.domain.fiscal.repository.StoreFiscalConfigRepository;
import com.trinusphere.beebite.domain.fiscal.exception.FiscalEmissionException;
import com.trinusphere.beebite.domain.order.entity.Order;
import com.trinusphere.beebite.domain.order.exception.OrderNotFoundException;
import com.trinusphere.beebite.domain.order.repository.OrderRepository;
import com.trinusphere.beebite.domain.shared.StoreGuard;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class EmitOrderNfeUseCase {

    private final OrderRepository repo;
    private final StoreFiscalConfigRepository fiscalConfigRepository;
    private final FiscalDocumentRepository fiscalDocumentRepository;
    private final FiscalEmitterPort fiscalEmitterPort;

    public EmitOrderNfeUseCase(OrderRepository repo) {
        this(repo, null, null, null);
    }

    @Inject
    public EmitOrderNfeUseCase(
            OrderRepository repo,
            StoreFiscalConfigRepository fiscalConfigRepository,
            FiscalDocumentRepository fiscalDocumentRepository,
            FiscalEmitterPort fiscalEmitterPort) {
        this.repo = repo;
        this.fiscalConfigRepository = fiscalConfigRepository;
        this.fiscalDocumentRepository = fiscalDocumentRepository;
        this.fiscalEmitterPort = fiscalEmitterPort;
    }

    public NfeResponse execute(UUID storeId, UUID id) {
        return execute(storeId, id, null);
    }

    public NfeResponse execute(UUID storeId, UUID id, String customerCpf) {
        Order order = StoreGuard.enforce(
                repo.findById(id).orElseThrow(() -> new OrderNotFoundException(id.toString())),
                storeId
        );

        // Idempotência: se já existe NFC-e autorizada para este pedido, retorna o documento salvo
        if (fiscalDocumentRepository != null) {
            Optional<FiscalDocument> existing = fiscalDocumentRepository.findLatestByOrderId(id);
            if (existing.isPresent() && existing.get().isAuthorized()) {
                return toResponse(existing.get());
            }
        }

        if (fiscalConfigRepository == null || fiscalEmitterPort == null) {
            throw new FiscalEmissionException("Serviço fiscal NFC-e não inicializado.");
        }

        StoreFiscalConfig config = fiscalConfigRepository.findByStoreId(storeId)
                .orElseThrow(() -> new FiscalEmissionException(
                        "Configuração fiscal da loja não encontrada. Acesse Configurações da Loja → Fiscal (NFC-e) para configurar a Focus NFe."));

        if (!config.isReadyForNfce()) {
            throw new FiscalEmissionException(
                    "Configuração fiscal incompleta. Preencha Token Focus NFe, CNPJ, Razão Social, Inscrição Estadual e Endereço completo em Configurações da Loja → Fiscal (NFC-e).");
        }

        String ref = "beebite-" + id.toString().substring(0, 8) + "-" + System.currentTimeMillis();
        String cleanCpf = customerCpf != null ? customerCpf.replaceAll("\\D", "") : null;

        FiscalDocument doc = new FiscalDocument(
                storeId, id, config.getProvider(), ref, "65", config.getEnvironment(), cleanCpf);

        FiscalEmitterPort.FiscalEmissionResult result = fiscalEmitterPort.emitNfce(
                config, order, ref, cleanCpf, Map.of());

        doc.applyGatewayResult(
                result.status(),
                result.sefazStatusCode(),
                result.sefazMessage(),
                result.serie(),
                result.number(),
                result.accessKey(),
                result.protocol(),
                result.danfeUrl(),
                result.xmlUrl(),
                result.qrcodeUrl()
        );

        FiscalDocument savedDoc = fiscalDocumentRepository != null ? fiscalDocumentRepository.save(doc) : doc;

        if (savedDoc.isAuthorized()) {
            order.markAsNfeEmitted();
            repo.save(order);
        } else if ("REJEITADA".equalsIgnoreCase(savedDoc.getStatus())) {
            String detail = savedDoc.getSefazMessage() != null ? savedDoc.getSefazMessage() : "Rejeitada pela SEFAZ-MA.";
            throw new FiscalEmissionException("NFC-e rejeitada pela SEFAZ: " + detail);
        }

        return toResponse(savedDoc);
    }

    public Optional<NfeResponse> getLatestForOrder(UUID storeId, UUID orderId) {
        StoreGuard.enforce(
                repo.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId.toString())),
                storeId
        );
        if (fiscalDocumentRepository == null) {
            return Optional.empty();
        }
        return fiscalDocumentRepository.findLatestByOrderId(orderId).map(this::toResponse);
    }

    private NfeResponse toResponse(FiscalDocument doc) {
        String numStr = doc.getNumber() != null ? String.format("%09d", doc.getNumber()) : null;
        String emittedAt = (doc.getIssuedAt() != null ? doc.getIssuedAt() : LocalDateTime.now())
                .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        return new NfeResponse(
                doc.getOrderId().toString(),
                numStr,
                doc.getAccessKey(),
                emittedAt,
                doc.getStatus(),
                doc.getProtocol(),
                doc.getDanfeUrl(),
                doc.getXmlUrl(),
                doc.getQrcodeUrl(),
                doc.getSefazMessage(),
                doc.getEnvironment(),
                doc.getModel()
        );
    }
}
