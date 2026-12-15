package com.trinusphere.beebite.application.order;

import com.trinusphere.beebite.application.kds.DispatchOrderToKdsUseCase;
import com.trinusphere.beebite.application.order.dto.*;
import com.trinusphere.beebite.domain.cash.exception.NoOpenSessionException;
import com.trinusphere.beebite.domain.cash.repository.CashSessionRepository;
import com.trinusphere.beebite.domain.cash.valueobject.CashSessionStatus;
import com.trinusphere.beebite.domain.kds.entity.KdsSettings;
import com.trinusphere.beebite.domain.kds.repository.KdsSettingsRepository;
import com.trinusphere.beebite.domain.kds.valueobject.DispatchMode;
import com.trinusphere.beebite.domain.catalog.entity.Ingredient;
import com.trinusphere.beebite.domain.catalog.entity.ModifierGroup;
import com.trinusphere.beebite.domain.catalog.entity.ModifierOption;
import com.trinusphere.beebite.domain.catalog.entity.Product;
import com.trinusphere.beebite.domain.catalog.exception.ProductNotFoundException;
import com.trinusphere.beebite.domain.catalog.repository.IngredientRepository;
import com.trinusphere.beebite.domain.catalog.repository.ModifierGroupRepository;
import com.trinusphere.beebite.domain.catalog.repository.ProductRepository;
import com.trinusphere.beebite.domain.order.entity.*;
import com.trinusphere.beebite.domain.order.exception.InvalidPaymentMethodException;
import com.trinusphere.beebite.domain.order.repository.OrderRepository;
import com.trinusphere.beebite.domain.order.valueobject.*;
import com.trinusphere.beebite.domain.store.entity.Store;
import com.trinusphere.beebite.domain.store.repository.StoreRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@ApplicationScoped
public class CreateOrderUseCase {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ModifierGroupRepository modifierGroupRepository;
    private final IngredientRepository ingredientRepository;
    private final CashSessionRepository cashSessionRepository;
    private final DispatchOrderToKdsUseCase dispatchOrderToKdsUseCase;
    private final KdsSettingsRepository kdsSettingsRepository;
    private final StoreRepository storeRepository;

    public CreateOrderUseCase(OrderRepository orderRepository, ProductRepository productRepository,
            ModifierGroupRepository modifierGroupRepository, IngredientRepository ingredientRepository) {
        this(orderRepository, productRepository, modifierGroupRepository, ingredientRepository, null, null, null, null);
    }

    public CreateOrderUseCase(OrderRepository orderRepository, ProductRepository productRepository,
            ModifierGroupRepository modifierGroupRepository, IngredientRepository ingredientRepository,
            CashSessionRepository cashSessionRepository) {
        this(orderRepository, productRepository, modifierGroupRepository, ingredientRepository, cashSessionRepository,
                null, null, null);
    }

    @Inject
    public CreateOrderUseCase(OrderRepository orderRepository, ProductRepository productRepository,
            ModifierGroupRepository modifierGroupRepository, IngredientRepository ingredientRepository,
            CashSessionRepository cashSessionRepository, DispatchOrderToKdsUseCase dispatchOrderToKdsUseCase,
            KdsSettingsRepository kdsSettingsRepository, StoreRepository storeRepository) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.modifierGroupRepository = modifierGroupRepository;
        this.ingredientRepository = ingredientRepository;
        this.cashSessionRepository = cashSessionRepository;
        this.dispatchOrderToKdsUseCase = dispatchOrderToKdsUseCase;
        this.kdsSettingsRepository = kdsSettingsRepository;
        this.storeRepository = storeRepository;
    }

    public OrderResponse create(UUID storeId, CreateOrderRequest request) {
        if (cashSessionRepository != null) {
            boolean hasOpenSession = !cashSessionRepository
                    .findByStoreIdAndStatus(storeId, CashSessionStatus.OPEN)
                    .isEmpty();
            if (!hasOpenSession) {
                throw new NoOpenSessionException(
                        "Caixa fechado. Abra uma sessão de caixa antes de registrar novos pedidos.");
            }
        }
        boolean hasPaymentInfo = hasValidPaymentInfo(request.paymentMethod());
        PaymentMethod resolvedPayment = hasPaymentInfo
                ? parsePaymentMethod(request.paymentMethod())
                : PaymentMethod.DINHEIRO;
        Order order = new Order(storeId, OrderType.valueOf(request.type()), resolvedPayment);
        order.defineContext(request.operation(), request.channel(), request.serviceType(), request.source());
        if (hasPaymentInfo) {
            order.changeStatus(OrderStatus.PREPARO);
        }

        order.setDisplayId(resolveNextDisplayId(storeId));

        if (request.customer() != null) {
            if (request.customer().id() != null && !request.customer().id().isBlank()) {
                order.linkCustomer(UUID.fromString(request.customer().id()));
            }
            order.updateCustomerInfo(request.customer().name(), request.customer().address());
            order.updateCustomerContact(request.customer().phone(), request.customer().complement(),
                    request.customer().reference());
        }
        order.defineCashChangeFor(request.cashChangeFor());
        order.updateNotes(request.notes());

        if (request.deliveryCost() != null) {
            order.changeDeliveryCost(request.deliveryCost());
        }

        List<UUID> productIds = new ArrayList<>();
        List<UUID> groupIds = new ArrayList<>();
        List<UUID> ingredientIds = new ArrayList<>();

        for (CreateOrderItemDto itemDto : request.items()) {
            productIds.add(UUID.fromString(itemDto.productId()));
            if (itemDto.modifiers() != null) {
                for (var modDto : itemDto.modifiers()) {
                    groupIds.add(UUID.fromString(modDto.groupId()));
                }
            }
            if (itemDto.removalIds() != null) {
                for (String removalId : itemDto.removalIds()) {
                    ingredientIds.add(UUID.fromString(removalId));
                }
            }
        }

        Map<UUID, Product> productCache = productRepository.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getId, p -> p));
        Map<UUID, ModifierGroup> groupCache = modifierGroupRepository.findAllById(groupIds).stream()
                .collect(Collectors.toMap(ModifierGroup::getId, g -> g));
        Map<UUID, Ingredient> ingredientCache = ingredientRepository.findAllById(ingredientIds).stream()
                .collect(Collectors.toMap(Ingredient::getId, i -> i));

        for (CreateOrderItemDto itemDto : request.items()) {
            UUID productId = UUID.fromString(itemDto.productId());
            Product product = productCache.get(productId);
            if (product == null)
                throw new ProductNotFoundException(itemDto.productId());

            OrderItem item = new OrderItem(productId, product.getName(), itemDto.quantity(), product.getPrice(),
                    itemDto.observation());

            if (itemDto.modifiers() != null) {
                for (var modDto : itemDto.modifiers()) {
                    UUID groupId = UUID.fromString(modDto.groupId());
                    UUID optionId = UUID.fromString(modDto.optionId());
                    ModifierGroup group = groupCache.get(groupId);
                    String groupName = group != null ? group.getName() : "Desconhecido";
                    String optionName = "Desconhecido";
                    BigDecimal optionPrice = BigDecimal.ZERO;
                    if (group != null && group.getOptions() != null) {
                        for (ModifierOption opt : group.getOptions()) {
                            if (opt.getId().equals(optionId)) {
                                optionName = opt.getName();
                                optionPrice = opt.getPrice();
                                break;
                            }
                        }
                    }
                    item.addModifier(new OrderItemModifier(groupId, groupName, optionId, optionName, optionPrice));
                }
            }

            if (itemDto.removalIds() != null) {
                for (String removalId : itemDto.removalIds()) {
                    UUID ingredientId = UUID.fromString(removalId);
                    Ingredient ing = ingredientCache.get(ingredientId);
                    String ingredientName = ing != null ? ing.getName() : "Desconhecido";
                    item.addRemoval(new OrderItemRemoval(ingredientId, ingredientName));
                }
            }

            order.addItem(item);
        }

        order.recalculateTotals();
        if (!hasPaymentInfo) {
            String baseNotes = order.getNotes() != null && !order.getNotes().isBlank()
                    ? order.getNotes().trim() + " | "
                    : "";
            order.updateNotes(baseNotes + "[Pagamento pendente de confirmação]");
        }
        Order saved = orderRepository.save(order);

        if (saved.getStatus() == OrderStatus.PREPARO && dispatchOrderToKdsUseCase != null) {
            KdsSettings settings = kdsSettingsRepository != null
                    ? kdsSettingsRepository.findByStoreId(storeId).orElseGet(() -> KdsSettings.createDefault(storeId))
                    : KdsSettings.createDefault(storeId);
            if (settings.getDispatchMode() == DispatchMode.AUTO) {
                dispatchOrderToKdsUseCase.execute(storeId, saved.getId());
            }
        }

        return OrderDtoMapper.toResponse(saved);
    }

    private String resolveNextDisplayId(UUID storeId) {
        if (storeRepository != null) {
            LocalDateTime now = LocalDateTime.now();
            String openingHours = storeRepository.findById(storeId)
                    .map(Store::getOpeningHours)
                    .orElse(null);
            LocalDateTime windowStart = OperatingWindowDisplayIdResolver.resolveWindowStart(openingHours, now);
            List<Order> ordersInWindow = orderRepository.findByStoreIdAndDateRange(
                    storeId, windowStart, now.plusMinutes(1));
            return OperatingWindowDisplayIdResolver.nextDisplayId(ordersInWindow);
        }
        long displayIdNum = orderRepository.getNextDisplayIdSequence();
        return String.format("%04d", displayIdNum);
    }

    static boolean hasValidPaymentInfo(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String normalized = value.trim().toUpperCase();
        return !normalized.equals("PENDENTE") && !normalized.equals("NAO_INFORMADO");
    }

    static PaymentMethod parsePaymentMethod(String value) {
        if (value == null)
            throw new InvalidPaymentMethodException("null");
        try {
            return switch (value.toUpperCase()) {
            case "CREDIT_CARD", "CREDITO" -> PaymentMethod.CREDITO;
            case "DEBIT_CARD", "DEBITO" -> PaymentMethod.DEBITO;
            case "CASH", "DINHEIRO" -> PaymentMethod.DINHEIRO;
            default -> PaymentMethod.valueOf(value.toUpperCase());
            };
        } catch (IllegalArgumentException ex) {
            throw new InvalidPaymentMethodException(value);
        }
    }

}
