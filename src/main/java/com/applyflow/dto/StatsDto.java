package com.applyflow.dto;

import java.util.List;
import java.util.Map;

public record StatsDto(
        long total,
        Map<String, Long> byStatus,       // e.g. {"APPLIED": 5, "INTERVIEW": 2, ...}
        List<MonthCount> byMonth          // last 6 months, oldest first
) {
    public record MonthCount(String month, long count) {}
}
