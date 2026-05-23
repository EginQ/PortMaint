package com.demo.portmaint.service;

import com.demo.portmaint.dto.MaterialStatsResponse;
import com.demo.portmaint.dto.StatItemResponse;
import com.demo.portmaint.model.MaterialUsage;
import com.demo.portmaint.repository.MaterialUsageRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class MaterialStatsService {

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    private final MaterialUsageRepository materialUsageRepository;

    public MaterialStatsService(MaterialUsageRepository materialUsageRepository) {
        this.materialUsageRepository = materialUsageRepository;
    }

    public MaterialStatsResponse getMaterialStats() {
        List<MaterialUsage> usages = materialUsageRepository.findAll();

        BigDecimal totalQuantity = usages.stream()
                .map(item -> defaultDecimal(item.getQuantity()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCost = usages.stream()
                .map(this::resolveTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long distinctMaterialCount = usages.stream()
                .map(item -> item.getMaterial() == null ? null : item.getMaterial().getId())
                .filter(Objects::nonNull)
                .distinct()
                .count();

        return new MaterialStatsResponse(
                usages.size(),
                scale(totalQuantity),
                scale(totalCost),
                distinctMaterialCount,
                toUsageTypeStats(usages),
                topMaterials(usages),
                topEquipment(usages),
                monthlyCostStats(usages)
        );
    }

    private List<StatItemResponse> toUsageTypeStats(List<MaterialUsage> usages) {
        return usages.stream()
                .collect(Collectors.groupingBy(
                        item -> defaultLabel(normalizeUsageType(item.getUsageType())),
                        Collectors.counting()))
                .entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .map(entry -> new StatItemResponse(entry.getKey(), entry.getValue()))
                .toList();
    }

    private List<StatItemResponse> topMaterials(List<MaterialUsage> usages) {
        return usages.stream()
                .collect(Collectors.groupingBy(
                        item -> defaultLabel(item.getMaterial() == null ? null : item.getMaterial().getName()),
                        Collectors.reducing(BigDecimal.ZERO, this::resolveTotal, BigDecimal::add)))
                .entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(8)
                .map(entry -> new StatItemResponse(entry.getKey(), entry.getValue().setScale(0, RoundingMode.HALF_UP).longValue()))
                .toList();
    }

    private List<StatItemResponse> topEquipment(List<MaterialUsage> usages) {
        return usages.stream()
                .collect(Collectors.groupingBy(
                        item -> defaultLabel(item.getEquipment() == null ? null : item.getEquipment().getName()),
                        Collectors.reducing(BigDecimal.ZERO, this::resolveTotal, BigDecimal::add)))
                .entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(8)
                .map(entry -> new StatItemResponse(entry.getKey(), entry.getValue().setScale(0, RoundingMode.HALF_UP).longValue()))
                .toList();
    }

    private List<StatItemResponse> monthlyCostStats(List<MaterialUsage> usages) {
        Map<String, BigDecimal> buckets = initRecentMonthBuckets();
        for (MaterialUsage usage : usages) {
            if (usage.getCreateTime() == null) {
                continue;
            }
            String key = YearMonth.from(usage.getCreateTime()).format(MONTH_FORMATTER);
            if (buckets.containsKey(key)) {
                buckets.put(key, buckets.get(key).add(resolveTotal(usage)));
            }
        }
        return buckets.entrySet().stream()
                .map(entry -> new StatItemResponse(entry.getKey(), entry.getValue().setScale(0, RoundingMode.HALF_UP).longValue()))
                .toList();
    }

    private Map<String, BigDecimal> initRecentMonthBuckets() {
        Map<String, BigDecimal> buckets = new LinkedHashMap<>();
        YearMonth current = YearMonth.now().minusMonths(5);
        for (int i = 0; i < 6; i++) {
            buckets.put(current.plusMonths(i).format(MONTH_FORMATTER), BigDecimal.ZERO);
        }
        return buckets;
    }

    private BigDecimal resolveTotal(MaterialUsage usage) {
        if (usage == null) {
            return BigDecimal.ZERO;
        }
        if (usage.getTotal() != null) {
            return usage.getTotal();
        }
        return defaultDecimal(usage.getQuantity()).multiply(defaultDecimal(usage.getPrice()));
    }

    private BigDecimal defaultDecimal(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal scale(BigDecimal value) {
        return defaultDecimal(value).setScale(2, RoundingMode.HALF_UP);
    }

    private String defaultLabel(String value) {
        return value == null || value.isBlank() ? "未分类" : value;
    }

    private String normalizeUsageType(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase(Locale.ROOT)) {
            case "MAINTENANCE", "维修消耗" -> "维修消耗";
            case "ROUTINE", "保养消耗" -> "保养消耗";
            default -> value.trim();
        };
    }
}
