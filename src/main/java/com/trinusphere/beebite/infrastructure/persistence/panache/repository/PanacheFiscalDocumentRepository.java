package com.trinusphere.beebite.infrastructure.persistence.panache.repository;

import com.trinusphere.beebite.domain.fiscal.entity.FiscalDocument;
import com.trinusphere.beebite.domain.fiscal.repository.FiscalDocumentRepository;
import com.trinusphere.beebite.infrastructure.persistence.panache.entity.FiscalDocumentEntity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class PanacheFiscalDocumentRepository implements FiscalDocumentRepository {

    @Inject
    EntityManager em;

    @Override
    public Optional<FiscalDocument> findLatestByOrderId(UUID orderId) {
        return FiscalDocumentEntity.<FiscalDocumentEntity>find("orderId = ?1 order by issuedAt desc", orderId)
                .firstResultOptional()
                .map(this::toDomain);
    }

    @Override
    @Transactional
    public FiscalDocument save(FiscalDocument doc) {
        FiscalDocumentEntity e = doc.getId() != null
                ? em.find(FiscalDocumentEntity.class, doc.getId())
                : null;
        if (e == null) {
            e = new FiscalDocumentEntity();
            e.storeId = doc.getStoreId();
            e.orderId = doc.getOrderId();
            e.provider = doc.getProvider();
            e.referenceCode = doc.getReferenceCode();
            e.model = doc.getModel();
            e.environment = doc.getEnvironment();
            e.customerCpf = doc.getCustomerCpf();
            e.issuedAt = doc.getIssuedAt() != null ? doc.getIssuedAt() : LocalDateTime.now();
        }
        e.serie = doc.getSerie();
        e.number = doc.getNumber();
        e.accessKey = doc.getAccessKey();
        e.protocol = doc.getProtocol();
        e.status = doc.getStatus();
        e.sefazStatusCode = doc.getSefazStatusCode();
        e.sefazMessage = doc.getSefazMessage();
        e.danfeUrl = doc.getDanfeUrl();
        e.xmlUrl = doc.getXmlUrl();
        e.qrcodeUrl = doc.getQrcodeUrl();
        e.updatedAt = LocalDateTime.now();

        if (e.id == null) {
            em.persist(e);
        } else {
            e = em.merge(e);
        }
        em.flush();
        return toDomain(e);
    }

    private FiscalDocument toDomain(FiscalDocumentEntity e) {
        return FiscalDocument.reconstitute(
                e.id, e.storeId, e.orderId, e.provider, e.referenceCode,
                e.model, e.environment, e.serie, e.number,
                e.accessKey, e.protocol, e.status, e.sefazStatusCode,
                e.sefazMessage, e.danfeUrl, e.xmlUrl, e.qrcodeUrl,
                e.customerCpf, e.issuedAt, e.updatedAt
        );
    }
}
