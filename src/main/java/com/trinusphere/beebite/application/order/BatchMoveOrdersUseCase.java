package com.trinusphere.beebite.application.order;

import com.trinusphere.beebite.application.order.port.BiteflowEventPublisher;
import com.trinusphere.beebite.application.kds.CancelProductionTasksByOrderUseCase;
import com.trinusphere.beebite.application.kds.DispatchOrderToKdsUseCase;
import com.trinusphere.beebite.application.order.dto.MoveOrderRequest;
import com.trinusphere.beebite.application.shared.port.TransactionExecutor;
import com.trinusphere.beebite.domain.kds.entity.KdsSettings;
import com.trinusphere.beebite.domain.kds.repository.KdsSettingsRepository;
import com.trinusphere.beebite.domain.kds.valueobject.DispatchMode;
import com.trinusphere.beebite.domain.order.entity.Order;
import com.trinusphere.beebite.domain.order.exception.BatchOrderNotFoundException;
import com.trinusphere.beebite.domain.order.repository.OrderRepository;
import com.trinusphere.beebite.domain.order.service.OrderDomainService;
import com.trinusphere.beebite.domain.order.valueobject.OrderStatus;
import com.trinusphere.beebite.domain.payment.repository.PaymentRepository;
import com.trinusphere.beebite.domain.shared.StoreGuard;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import java.util.*;

@ApplicationScoped
public class BatchMoveOrdersUseCase {
    private final OrderRepository repo;
    private final OrderDomainService service;
    private final OrderFinalizationPublisher publisher;
    private final TransactionExecutor tx;
    private final CancelProductionTasksByOrderUseCase cancelProductionTasksByOrderUseCase;
    private final DispatchOrderToKdsUseCase dispatchOrderToKdsUseCase;
    private final KdsSettingsRepository kdsSettingsRepository;
    private final PaymentRepository paymentRepository;
    private final BiteflowEventPublisher eventPublisher;

    @Inject
    public BatchMoveOrdersUseCase(OrderRepository repo, OrderDomainService service,
            OrderFinalizationPublisher publisher, TransactionExecutor tx,
            CancelProductionTasksByOrderUseCase cancelProductionTasksByOrderUseCase,
            DispatchOrderToKdsUseCase dispatchOrderToKdsUseCase,
            KdsSettingsRepository kdsSettingsRepository,
            PaymentRepository paymentRepository,
            BiteflowEventPublisher eventPublisher) {
        this.repo = repo;
        this.service = service;
        this.publisher = publisher;
        this.tx = tx;
        this.cancelProductionTasksByOrderUseCase = cancelProductionTasksByOrderUseCase;
        this.dispatchOrderToKdsUseCase = dispatchOrderToKdsUseCase;
        this.kdsSettingsRepository = kdsSettingsRepository;
        this.paymentRepository = paymentRepository;
        this.eventPublisher = eventPublisher;
    }

    public void execute(UUID storeId, List<String> orderIds, MoveOrderRequest request) {
        if (orderIds == null || orderIds.isEmpty())
            return;
        List<Order> savedOrders = tx.execute(() -> {
            var ids = orderIds.stream().map(UUID::fromString).toList();
            var orders = repo.findAllById(ids);
            if (orders.size() != ids.size())
                throw new BatchOrderNotFoundException();
            var target = OrderStatus.valueOf(request.targetStatus());
            List<Order> list = new ArrayList<>();
            for (var order : orders) {
                StoreGuard.enforce(order, storeId);
                OrderStatus previousStatus = order.getStatus();
                service.moveToColumn(order, target);
                var saved = repo.save(order);
                publisher.publishIfFinalized(saved);

                if (saved.getStatus() == OrderStatus.PREPARO && dispatchOrderToKdsUseCase != null) {
                    KdsSettings settings = kdsSettingsRepository != null
                            ? kdsSettingsRepository.findByStoreId(storeId).orElseGet(() -> KdsSettings.createDefault(storeId))
                            : KdsSettings.createDefault(storeId);
                    if (settings.getDispatchMode() == DispatchMode.AUTO) {
                        dispatchOrderToKdsUseCase.execute(storeId, saved.getId());
                    }
                } else if (saved.getStatus() == OrderStatus.EM_ROTA
                        || saved.getStatus() == OrderStatus.ENTREGUE
                        || saved.getStatus() == OrderStatus.FINALIZADO
                        || saved.getStatus() == OrderStatus.CANCELADO
                        || (previousStatus == OrderStatus.PREPARO && saved.getStatus() == OrderStatus.ANALISE)) {
                    if (cancelProductionTasksByOrderUseCase != null) {
                        cancelProductionTasksByOrderUseCase.execute(storeId, saved.getId());
                    }
                    if (saved.getStatus() == OrderStatus.CANCELADO && paymentRepository != null) {
                        paymentRepository.findByOrderId(saved.getId()).forEach(p -> {
                            p.cancel();
                            paymentRepository.save(p);
                        });
                    }
                }
                list.add(saved);
            }
            return list;
        });

        if (eventPublisher != null && savedOrders != null) {
            for (Order o : savedOrders) {
                eventPublisher.publishStatusChanged(o);
            }
        }
    }
}
