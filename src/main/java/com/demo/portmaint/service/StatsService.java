package com.demo.portmaint.service;

import com.demo.portmaint.dto.DefectStatsResponse;
import com.demo.portmaint.dto.MaintenanceStatsResponse;
import com.demo.portmaint.dto.StatItemResponse;
import com.demo.portmaint.model.Defect;
import com.demo.portmaint.model.Equipment;
import com.demo.portmaint.model.MaintenancePlan;
import com.demo.portmaint.model.MaintenanceRecord;
import com.demo.portmaint.repository.DefectRepository;
import com.demo.portmaint.repository.EquipmentRepository;
import com.demo.portmaint.repository.MaintenancePlanRepository;
import com.demo.portmaint.repository.MaintenanceRecordRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StatsService {

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    private final MaintenancePlanRepository maintenancePlanRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final DefectRepository defectRepository;
    private final EquipmentRepository equipmentRepository;

    public StatsService(MaintenancePlanRepository maintenancePlanRepository,
                        MaintenanceRecordRepository maintenanceRecordRepository,
                        DefectRepository defectRepository,
                        EquipmentRepository equipmentRepository) {
        this.maintenancePlanRepository = maintenancePlanRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.defectRepository = defectRepository;
        this.equipmentRepository = equipmentRepository;
    }

    public MaintenanceStatsResponse getMaintenanceStats() {
        List<MaintenancePlan> plans = maintenancePlanRepository.findAll();
        List<MaintenanceRecord> records = maintenanceRecordRepository.findAll();
        List<Equipment> equipmentList = equipmentRepository.findAll();
        LocalDate today = LocalDate.now();

        long totalPlanCount = plans.size();
        long approvedPlanCount = plans.stream()
                .filter(plan -> "已审核".equals(normalizePlanStatus(plan.getPlanStatus())))
                .count();
        long completedPlanCount = plans.stream()
                .filter(plan -> "已完成".equals(normalizePlanStatus(plan.getPlanStatus())))
                .count();
        long totalRecordCount = records.size();
        long completedRecordCount = records.stream()
                .filter(record -> "已完成".equals(normalizeRecordResult(record.getResult())))
                .count();
        long overdueEquipmentCount = equipmentList.stream()
                .filter(item -> item.getNextMaintainDate() != null && item.getNextMaintainDate().isBefore(today))
                .count();
        long dueSoonEquipmentCount = equipmentList.stream()
                .filter(item -> item.getNextMaintainDate() != null)
                .filter(item -> !item.getNextMaintainDate().isBefore(today))
                .filter(item -> !item.getNextMaintainDate().isAfter(today.plusDays(7)))
                .count();

        return new MaintenanceStatsResponse(
                totalPlanCount,
                approvedPlanCount,
                completedPlanCount,
                totalRecordCount,
                completedRecordCount,
                overdueEquipmentCount,
                dueSoonEquipmentCount,
                percentage(completedPlanCount, totalPlanCount),
                percentage(completedRecordCount, totalRecordCount),
                toStats(plans, plan -> normalizePlanStatus(plan.getPlanStatus())),
                toStats(plans, plan -> normalizePlanType(plan.getPlanType())),
                topEquipmentStats(records, record -> record.getEquipment() == null ? null : record.getEquipment().getName()),
                buildMaintenanceMonthlyStats(records)
        );
    }

    public DefectStatsResponse getDefectStats() {
        List<Defect> defects = defectRepository.findAll();

        long totalDefectCount = defects.size();
        long pendingReviewCount = defects.stream()
                .filter(defect -> "待审核".equals(normalizeDefectStatus(defect.getStatus())))
                .count();
        long repairingCount = defects.stream()
                .filter(defect -> "维修中".equals(normalizeDefectStatus(defect.getStatus())))
                .count();
        long completedCount = defects.stream()
                .filter(defect -> "已完成".equals(normalizeDefectStatus(defect.getStatus())))
                .count();
        long approvedCount = defects.stream()
                .filter(defect -> "通过".equals(normalizeReviewResult(defect.getReviewResult())))
                .count();
        long rejectedCount = defects.stream()
                .filter(defect -> "驳回".equals(normalizeReviewResult(defect.getReviewResult())))
                .count();
        long highSeverityCount = defects.stream()
                .filter(defect -> "高".equals(normalizeSeverity(defect.getSeverity())))
                .count();

        double averageCloseHours = defects.stream()
                .filter(defect -> defect.getReportTime() != null && defect.getFinishTime() != null)
                .mapToLong(defect -> Duration.between(defect.getReportTime(), defect.getFinishTime()).toHours())
                .average()
                .orElse(0D);

        return new DefectStatsResponse(
                totalDefectCount,
                pendingReviewCount,
                repairingCount,
                completedCount,
                approvedCount,
                rejectedCount,
                highSeverityCount,
                percentage(completedCount, totalDefectCount),
                Math.round(averageCloseHours * 10D) / 10D,
                toStats(defects, defect -> normalizeSeverity(defect.getSeverity())),
                toStats(defects, defect -> normalizeDefectStatus(defect.getStatus())),
                topEquipmentStats(defects, defect -> defect.getEquipment() == null ? null : defect.getEquipment().getName()),
                buildDefectMonthlyStats(defects)
        );
    }

    private List<StatItemResponse> buildMaintenanceMonthlyStats(List<MaintenanceRecord> records) {
        Map<String, Long> buckets = initRecentMonthBuckets();
        for (MaintenanceRecord record : records) {
            if (record.getMaintenanceTime() == null) {
                continue;
            }
            String key = YearMonth.from(record.getMaintenanceTime()).format(MONTH_FORMATTER);
            if (buckets.containsKey(key)) {
                buckets.put(key, buckets.get(key) + 1);
            }
        }
        return buckets.entrySet().stream()
                .map(item -> new StatItemResponse(item.getKey(), item.getValue()))
                .toList();
    }

    private List<StatItemResponse> buildDefectMonthlyStats(List<Defect> defects) {
        Map<String, Long> buckets = initRecentMonthBuckets();
        for (Defect defect : defects) {
            if (defect.getReportTime() == null) {
                continue;
            }
            String key = YearMonth.from(defect.getReportTime()).format(MONTH_FORMATTER);
            if (buckets.containsKey(key)) {
                buckets.put(key, buckets.get(key) + 1);
            }
        }
        return buckets.entrySet().stream()
                .map(item -> new StatItemResponse(item.getKey(), item.getValue()))
                .toList();
    }

    private Map<String, Long> initRecentMonthBuckets() {
        Map<String, Long> buckets = new LinkedHashMap<>();
        YearMonth current = YearMonth.now().minusMonths(5);
        for (int i = 0; i < 6; i++) {
            buckets.put(current.plusMonths(i).format(MONTH_FORMATTER), 0L);
        }
        return buckets;
    }

    private <T> List<StatItemResponse> topEquipmentStats(List<T> list, Function<T, String> nameGetter) {
        return list.stream()
                .collect(Collectors.groupingBy(
                        item -> defaultLabel(nameGetter.apply(item)),
                        Collectors.counting()))
                .entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(8)
                .map(entry -> new StatItemResponse(entry.getKey(), entry.getValue()))
                .toList();
    }

    private <T> List<StatItemResponse> toStats(List<T> list, Function<T, String> keyGetter) {
        return list.stream()
                .collect(Collectors.groupingBy(
                        item -> defaultLabel(keyGetter.apply(item)),
                        Collectors.counting()))
                .entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .map(entry -> new StatItemResponse(entry.getKey(), entry.getValue()))
                .toList();
    }

    private double percentage(long part, long total) {
        if (total <= 0) {
            return 0D;
        }
        return Math.round((part * 10000D) / total) / 100D;
    }

    private String defaultLabel(String value) {
        return value == null || value.isBlank() ? "未归类" : value;
    }

    private String normalizePlanType(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase()) {
            case "ROUTINE", "保养" -> "保养";
            case "REPAIR", "维修" -> "维修";
            default -> value.trim();
        };
    }

    private String normalizePlanStatus(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase()) {
            case "PENDING_REVIEW", "待审核" -> "待审核";
            case "APPROVED", "已审核" -> "已审核";
            case "REJECTED", "已驳回" -> "已驳回";
            case "IN_PROGRESS", "执行中" -> "执行中";
            case "COMPLETED", "已完成" -> "已完成";
            default -> value.trim();
        };
    }

    private String normalizeReviewResult(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase()) {
            case "APPROVED", "通过" -> "通过";
            case "REJECTED", "驳回" -> "驳回";
            default -> value.trim();
        };
    }

    private String normalizeRecordResult(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase()) {
            case "COMPLETED", "已完成" -> "已完成";
            case "FOLLOW_UP_REQUIRED", "需跟进" -> "需跟进";
            default -> value.trim();
        };
    }

    private String normalizeDefectStatus(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase()) {
            case "PENDING_REVIEW", "待审核" -> "待审核";
            case "REPAIRING", "维修中" -> "维修中";
            case "COMPLETED", "已完成" -> "已完成";
            case "REJECTED", "已驳回", "驳回" -> "驳回";
            default -> value.trim();
        };
    }

    private String normalizeSeverity(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase()) {
            case "LOW", "低" -> "低";
            case "MEDIUM", "中" -> "中";
            case "HIGH", "高" -> "高";
            default -> value.trim();
        };
    }
}
