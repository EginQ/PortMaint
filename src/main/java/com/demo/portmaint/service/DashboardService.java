package com.demo.portmaint.service;

import com.demo.portmaint.dto.DashboardSummaryResponse;
import com.demo.portmaint.dto.DefectItemResponse;
import com.demo.portmaint.dto.MaintenancePlanItemResponse;
import com.demo.portmaint.model.Defect;
import com.demo.portmaint.model.MaintenancePlan;
import com.demo.portmaint.repository.DefectRepository;
import com.demo.portmaint.repository.MaintenancePlanRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class DashboardService {

    private final MaintenancePlanRepository maintenancePlanRepository;
    private final DefectRepository defectRepository;

    public DashboardService(MaintenancePlanRepository maintenancePlanRepository,
                            DefectRepository defectRepository) {
        this.maintenancePlanRepository = maintenancePlanRepository;
        this.defectRepository = defectRepository;
    }

    public DashboardSummaryResponse getSummary() {
        List<MaintenancePlan> plans = maintenancePlanRepository.findAll();
        List<Defect> defects = defectRepository.findAll();
        LocalDate today = LocalDate.now();
        LocalDateTime monthStart = today.withDayOfMonth(1).atStartOfDay();

        long pendingPlanCount = plans.stream()
                .filter(plan -> "待审核".equals(normalizePlanStatus(plan.getPlanStatus())))
                .count();
        long pendingDefectCount = defects.stream()
                .filter(defect -> "待审核".equals(normalizeDefectStatus(defect.getStatus())))
                .count();
        long approvedThisMonthCount = plans.stream()
                .filter(plan -> "通过".equals(normalizeReviewResult(plan.getReviewResult())))
                .filter(plan -> plan.getReviewTime() != null && !plan.getReviewTime().isBefore(monthStart))
                .count()
                + defects.stream()
                .filter(defect -> "通过".equals(normalizeReviewResult(defect.getReviewResult())))
                .filter(defect -> defect.getReviewTime() != null && !defect.getReviewTime().isBefore(monthStart))
                .count();
        long rejectedThisMonthCount = plans.stream()
                .filter(plan -> "驳回".equals(normalizeReviewResult(plan.getReviewResult())))
                .filter(plan -> plan.getReviewTime() != null && !plan.getReviewTime().isBefore(monthStart))
                .count()
                + defects.stream()
                .filter(defect -> "驳回".equals(normalizeReviewResult(defect.getReviewResult())))
                .filter(defect -> defect.getReviewTime() != null && !defect.getReviewTime().isBefore(monthStart))
                .count();
        long overduePlanCount = plans.stream()
                .filter(plan -> plan.getEndTime() != null && plan.getEndTime().isBefore(today))
                .filter(plan -> !"已完成".equals(normalizePlanStatus(plan.getPlanStatus())))
                .count();
        long openDefectCount = defects.stream()
                .filter(defect -> {
                    String status = normalizeDefectStatus(defect.getStatus());
                    return !"已完成".equals(status) && !"驳回".equals(status);
                })
                .count();

        List<MaintenancePlanItemResponse> pendingPlans = plans.stream()
                .filter(plan -> "待审核".equals(normalizePlanStatus(plan.getPlanStatus())))
                .sorted(Comparator.comparing(MaintenancePlan::getStartTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(8)
                .map(this::toPlanResponse)
                .toList();

        List<DefectItemResponse> pendingDefects = defects.stream()
                .filter(defect -> "待审核".equals(normalizeDefectStatus(defect.getStatus())))
                .sorted(Comparator.comparing(Defect::getReportTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(8)
                .map(this::toDefectResponse)
                .toList();

        return new DashboardSummaryResponse(
                pendingPlanCount,
                pendingDefectCount,
                approvedThisMonthCount,
                rejectedThisMonthCount,
                overduePlanCount,
                openDefectCount,
                pendingPlans,
                pendingDefects
        );
    }

    private MaintenancePlanItemResponse toPlanResponse(MaintenancePlan plan) {
        return new MaintenancePlanItemResponse(
                plan.getId(),
                plan.getPlanNo(),
                plan.getEquipment() == null ? null : plan.getEquipment().getId(),
                plan.getEquipment() == null ? null : plan.getEquipment().getName(),
                normalizePlanType(plan.getPlanType()),
                plan.getTitle(),
                plan.getContent(),
                plan.getStartTime(),
                plan.getEndTime(),
                normalizePlanStatus(plan.getPlanStatus()),
                plan.getEquipment() == null ? null : plan.getEquipment().getMaintainCycleWeeks(),
                plan.getCreator() == null ? null : plan.getCreator().getId(),
                plan.getReviewUser() == null ? null : plan.getReviewUser().getId(),
                normalizeReviewResult(plan.getReviewResult())
        );
    }

    private DefectItemResponse toDefectResponse(Defect defect) {
        return new DefectItemResponse(
                defect.getId(),
                defect.getEquipment() == null ? null : defect.getEquipment().getId(),
                defect.getEquipment() == null ? null : defect.getEquipment().getName(),
                defect.getInspection() == null ? null : defect.getInspection().getId(),
                defect.getDefectDesc(),
                normalizeSeverity(defect.getSeverity()),
                defect.getImageUrl(),
                normalizeDefectStatus(defect.getStatus()),
                defect.getPatrolUser() == null ? null : defect.getPatrolUser().getId(),
                defect.getReviewUser() == null ? null : defect.getReviewUser().getId(),
                normalizeReviewResult(defect.getReviewResult()),
                defect.getRepairUser() == null ? null : defect.getRepairUser().getId(),
                defect.getReportTime(),
                defect.getFinishTime()
        );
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

    private String normalizeDefectStatus(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase()) {
            case "PENDING_REVIEW", "待审核" -> "待审核";
            case "REPAIRING", "维修中" -> "维修中";
            case "COMPLETED", "已完成" -> "已完成";
            case "REJECTED", "驳回", "已驳回" -> "驳回";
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
