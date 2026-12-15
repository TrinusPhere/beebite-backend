package com.trinusphere.beebite.application.order;

import com.trinusphere.beebite.domain.order.entity.Order;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Calcula a janela de funcionamento atual da loja (a partir de {@code store.openingHours})
 * e gera o próximo número sequencial de pedido formatado em 4 dígitos ({@code 0001}, {@code 0002}, ...),
 * mantendo a contagem contínua durante turnos que viram a meia-noite e reiniciando somente
 * na próxima abertura configurada da loja.
 */
public final class OperatingWindowDisplayIdResolver {

    private OperatingWindowDisplayIdResolver() {
    }

    public static LocalDateTime resolveWindowStart(String openingHoursJson, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        if (openingHoursJson == null || openingHoursJson.isBlank()) {
            return today.atStartOfDay();
        }

        Optional<LocalTime> todayStart = extractStartTime(openingHoursJson, today.getDayOfWeek());
        if (todayStart.isPresent() && !now.toLocalTime().isBefore(todayStart.get())) {
            return today.atTime(todayStart.get());
        }

        // Ainda não chegou o horário de abertura de hoje (ex.: madrugada após meia-noite):
        // permanece na janela da última abertura ativa anterior (ex.: ontem às 18:00).
        for (int daysBack = 1; daysBack <= 7; daysBack++) {
            LocalDate pastDate = today.minusDays(daysBack);
            Optional<LocalTime> pastStart = extractStartTime(openingHoursJson, pastDate.getDayOfWeek());
            if (pastStart.isPresent()) {
                return pastDate.atTime(pastStart.get());
            }
        }

        return today.atStartOfDay();
    }

    public static String nextDisplayId(List<Order> ordersInWindow) {
        long max = 0L;
        if (ordersInWindow != null) {
            for (Order existing : ordersInWindow) {
                if (existing == null || existing.getDisplayId() == null) {
                    continue;
                }
                String raw = existing.getDisplayId().trim();
                if (raw.matches("\\d+")) {
                    try {
                        long val = Long.parseLong(raw);
                        if (val > max) {
                            max = val;
                        }
                    } catch (NumberFormatException ignored) {
                        // Ignora IDs externos fora do padrão numérico
                    }
                }
            }
        }
        return String.format("%04d", max + 1L);
    }

    public static LocalDateTime resolveKanbanSince(String openingHoursJson, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        if (openingHoursJson == null || openingHoursJson.isBlank()) {
            return today.atStartOfDay();
        }

        // 1. Verifica se estamos dentro do expediente de hoje (ou se o expediente de hoje já encerrou)
        Optional<ShiftHours> todayShift = extractShiftHours(openingHoursJson, today.getDayOfWeek());
        if (todayShift.isPresent()) {
            LocalDateTime start = today.atTime(todayShift.get().start());
            LocalDateTime end = computeShiftEnd(today, todayShift.get());
            if (!now.isBefore(start)) {
                return now.isAfter(end) ? end : start;
            }
        }

        // 2. Ainda não abriu hoje (ex.: madrugada ou manhã antes das 18h): verifica o último expediente anterior
        for (int daysBack = 1; daysBack <= 7; daysBack++) {
            LocalDate pastDate = today.minusDays(daysBack);
            Optional<ShiftHours> pastShift = extractShiftHours(openingHoursJson, pastDate.getDayOfWeek());
            if (pastShift.isPresent()) {
                LocalDateTime start = pastDate.atTime(pastShift.get().start());
                LocalDateTime end = computeShiftEnd(pastDate, pastShift.get());
                // Enquanto o expediente anterior ainda estiver em andamento (ex.: 01:30 em turno 18h-02h),
                // mantém os pedidos daquele turno no Kanban; após encerrar (ex.: > 02:00), limpa os anteriores.
                return now.isAfter(end) ? end : start;
            }
        }

        return today.atStartOfDay();
    }

    private static LocalDateTime computeShiftEnd(LocalDate shiftDate, ShiftHours shift) {
        if (shift.end().isAfter(shift.start())) {
            return shiftDate.atTime(shift.end());
        }
        return shiftDate.plusDays(1).atTime(shift.end());
    }

    record ShiftHours(LocalTime start, LocalTime end) {
    }

    static Optional<ShiftHours> extractShiftHours(String json, DayOfWeek dayOfWeek) {
        Pattern dayPattern = Pattern.compile("\"" + dayOfWeek.name() + "\"\\s*:\\s*\\{([^}]*)\\}");
        Matcher dayMatcher = dayPattern.matcher(json);
        if (!dayMatcher.find()) {
            return Optional.empty();
        }
        String dayBlock = dayMatcher.group(1);

        Pattern activePattern = Pattern.compile("\"active\"\\s*:\\s*(true|false)");
        Matcher activeMatcher = activePattern.matcher(dayBlock);
        if (activeMatcher.find() && "false".equalsIgnoreCase(activeMatcher.group(1))) {
            return Optional.empty();
        }

        Pattern startPattern = Pattern.compile("\"start\"\\s*:\\s*\"(\\d{2}:\\d{2})\"");
        Matcher startMatcher = startPattern.matcher(dayBlock);
        if (!startMatcher.find()) {
            return Optional.empty();
        }

        Pattern endPattern = Pattern.compile("\"end\"\\s*:\\s*\"(\\d{2}:\\d{2})\"");
        Matcher endMatcher = endPattern.matcher(dayBlock);

        try {
            LocalTime start = LocalTime.parse(startMatcher.group(1));
            LocalTime end = endMatcher.find() ? LocalTime.parse(endMatcher.group(1)) : LocalTime.of(23, 59);
            return Optional.of(new ShiftHours(start, end));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    static Optional<LocalTime> extractStartTime(String json, DayOfWeek dayOfWeek) {
        return extractShiftHours(json, dayOfWeek).map(ShiftHours::start);
    }
}
