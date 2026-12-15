package com.trinusphere.beebite.application.order;

import com.trinusphere.beebite.domain.order.entity.Order;
import com.trinusphere.beebite.domain.order.valueobject.OrderType;
import com.trinusphere.beebite.domain.order.valueobject.PaymentMethod;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OperatingWindowDisplayIdResolverTest {

    private static final String HOURS_18_TO_02 = """
            {
              "autoSchedule": true,
              "schedule": {
                "MONDAY": {"start": "18:00", "end": "02:00", "active": true},
                "TUESDAY": {"start": "18:00", "end": "02:00", "active": true},
                "WEDNESDAY": {"start": "18:00", "end": "02:00", "active": true},
                "THURSDAY": {"start": "18:00", "end": "02:00", "active": true},
                "FRIDAY": {"start": "18:00", "end": "02:00", "active": true},
                "SATURDAY": {"start": "18:00", "end": "02:00", "active": true},
                "SUNDAY": {"start": "18:00", "end": "02:00", "active": true}
              }
            }
            """;

    @Test
    void deveIniciarJanelaNoHorarioDeAberturaDoDia() {
        LocalDateTime monday19h = LocalDateTime.of(2026, 12, 14, 19, 30);
        LocalDateTime windowStart = OperatingWindowDisplayIdResolver.resolveWindowStart(HOURS_18_TO_02, monday19h);
        assertEquals(LocalDateTime.of(2026, 12, 14, 18, 0), windowStart);
    }

    @Test
    void naoDeveReiniciarNaMeiaNoiteDuranteTurnoNoturno() {
        LocalDateTime tuesday01h30 = LocalDateTime.of(2026, 12, 15, 1, 30);
        LocalDateTime windowStart = OperatingWindowDisplayIdResolver.resolveWindowStart(HOURS_18_TO_02, tuesday01h30);
        assertEquals(LocalDateTime.of(2026, 12, 14, 18, 0), windowStart);
    }

    @Test
    void deveReiniciarNaAberturaDoDiaSeguinte() {
        LocalDateTime tuesday18h = LocalDateTime.of(2026, 12, 15, 18, 0);
        LocalDateTime windowStart = OperatingWindowDisplayIdResolver.resolveWindowStart(HOURS_18_TO_02, tuesday18h);
        assertEquals(LocalDateTime.of(2026, 12, 15, 18, 0), windowStart);
        assertEquals("0001", OperatingWindowDisplayIdResolver.nextDisplayId(List.of()));
    }

    @Test
    void deveIncrementarNumeracaoComQuatroDigitos() {
        Order o1 = new Order(UUID.randomUUID(), OrderType.BALCAO, PaymentMethod.PIX);
        o1.setDisplayId("0001");
        Order o2 = new Order(UUID.randomUUID(), OrderType.DELIVERY, PaymentMethod.CREDITO);
        o2.setDisplayId("0002");

        assertEquals("0003", OperatingWindowDisplayIdResolver.nextDisplayId(List.of(o1, o2)));
    }

    @Test
    void kanbanDeveManterPedidosDuranteTurnoNoturnoERemoverAposEncerramento() {
        // Durante o expediente (19:30): mantém pedidos desde 18:00
        LocalDateTime mon1930 = LocalDateTime.of(2026, 12, 14, 19, 30);
        assertEquals(LocalDateTime.of(2026, 12, 14, 18, 0),
                OperatingWindowDisplayIdResolver.resolveKanbanSince(HOURS_18_TO_02, mon1930));

        // Madrugada antes de encerrar (01:30 < 02:00): mantém pedidos desde 18:00 do dia anterior
        LocalDateTime tue0130 = LocalDateTime.of(2026, 12, 15, 1, 30);
        assertEquals(LocalDateTime.of(2026, 12, 14, 18, 0),
                OperatingWindowDisplayIdResolver.resolveKanbanSince(HOURS_18_TO_02, tue0130));

        // Após encerrar o expediente (02:05 > 02:00): avança o corte para 02:00, removendo pedidos do turno encerrado
        LocalDateTime tue0205 = LocalDateTime.of(2026, 12, 15, 2, 5);
        assertEquals(LocalDateTime.of(2026, 12, 15, 2, 0),
                OperatingWindowDisplayIdResolver.resolveKanbanSince(HOURS_18_TO_02, tue0205));
    }
}
