package com.trinusphere.beebite.domain.fiscal.repository;

import com.trinusphere.beebite.domain.fiscal.entity.FiscalDocument;

import java.util.Optional;
import java.util.UUID;

public interface FiscalDocumentRepository {

    Optional<FiscalDocument> findLatestByOrderId(UUID orderId);

    FiscalDocument save(FiscalDocument document);
}
