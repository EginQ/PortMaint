package com.demo.portmaint.service;

import com.demo.portmaint.dto.DefectCreateRequest;
import com.demo.portmaint.dto.DefectItemResponse;
import com.demo.portmaint.dto.EquipmentItemResponse;
import com.demo.portmaint.dto.InspectionCreateRequest;
import com.demo.portmaint.dto.InspectionItemResponse;
import com.demo.portmaint.dto.PatrolDashboardResponse;
import com.demo.portmaint.model.Defect;
import com.demo.portmaint.model.Equipment;
import com.demo.portmaint.model.Inspection;
import com.demo.portmaint.model.UserAccount;
import com.demo.portmaint.repository.DefectRepository;
import com.demo.portmaint.repository.EquipmentRepository;
import com.demo.portmaint.repository.InspectionRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class PatrolService {

    private final CurrentUserService currentUserService;
    private final EquipmentRepository equipmentRepository;
    private final EquipmentService equipmentService;
    private final InspectionRepository inspectionRepository;
    private final DefectRepository defectRepository;

    public PatrolService(CurrentUserService currentUserService,
                         EquipmentRepository equipmentRepository,
                         EquipmentService equipmentService,
                         InspectionRepository inspectionRepository,
                         DefectRepository defectRepository) {
        this.currentUserService = currentUserService;
        this.equipmentRepository = equipmentRepository;
        this.equipmentService = equipmentService;
        this.inspectionRepository = inspectionRepository;
        this.defectRepository = defectRepository;
    }

    public PatrolDashboardResponse getDashboard() {
        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = start.plusDays(1);

        long todayInspectionCount = inspectionRepository.countByInspectionTimeBetween(start, end);
        long abnormalCount = inspectionRepository.countByInspectionTimeBetweenAndResultIgnoreCase(start, end, "异常");
        long pendingReviewCount = defectRepository.countByStatusIgnoreCase("待审核");

        List<EquipmentItemResponse> equipmentList = equipmentService.listEquipment();
        List<DefectItemResponse> recentDefects = defectRepository.findTop10ByOrderByReportTimeDesc().stream()
                .sorted(Comparator.comparing(Defect::getReportTime).reversed())
                .map(this::toDefectResponse)
                .toList();

        return new PatrolDashboardResponse(
                todayInspectionCount,
                abnormalCount,
                pendingReviewCount,
                equipmentList,
                recentDefects
        );
    }

    public InspectionItemResponse submitInspection(InspectionCreateRequest request, Authentication authentication) {
        if (request.equipId() == null) {
            throw new IllegalArgumentException("equipId is required");
        }
        if (request.result() == null || request.result().isBlank()) {
            throw new IllegalArgumentException("result is required");
        }

        Equipment equipment = equipmentRepository.findWithTypeById(request.equipId())
                .orElseThrow(() -> new IllegalArgumentException("equipment not found"));
        UserAccount currentUser = currentUserService.requireCurrentUser(authentication);

        Inspection inspection = Inspection.builder()
                .equipment(equipment)
                .inspector(currentUser)
                .inspectionTime(LocalDateTime.now())
                .result(normalizeInspectionResult(request.result()))
                .remark(request.remark())
                .build();

        Inspection saved = inspectionRepository.save(inspection);
        return toInspectionResponse(saved);
    }

    public DefectItemResponse submitDefect(DefectCreateRequest request, Authentication authentication) {
        if (request.equipId() == null) {
            throw new IllegalArgumentException("equipId is required");
        }
        if (request.defectDesc() == null || request.defectDesc().isBlank()) {
            throw new IllegalArgumentException("defectDesc is required");
        }

        Equipment equipment = equipmentRepository.findWithTypeById(request.equipId())
                .orElseThrow(() -> new IllegalArgumentException("equipment not found"));
        UserAccount currentUser = currentUserService.requireCurrentUser(authentication);

        Defect defect = Defect.builder()
                .equipment(equipment)
                .defectDesc(request.defectDesc().trim())
                .severity(normalizeSeverity(request.severity()))
                .imageUrl(normalizeNullable(request.imageUrl()))
                .status("待审核")
                .patrolUser(currentUser)
                .reportTime(LocalDateTime.now())
                .build();

        Defect saved = defectRepository.save(defect);
        return toDefectResponse(saved);
    }

    private InspectionItemResponse toInspectionResponse(Inspection inspection) {
        return new InspectionItemResponse(
                inspection.getId(),
                inspection.getEquipment().getId(),
                inspection.getEquipment().getName(),
                inspection.getInspector().getId(),
                inspection.getInspector().getRealName(),
                inspection.getResult(),
                inspection.getRemark(),
                inspection.getInspectionTime()
        );
    }

    private DefectItemResponse toDefectResponse(Defect defect) {
        return new DefectItemResponse(
                defect.getId(),
                defect.getEquipment() == null ? null : defect.getEquipment().getId(),
                defect.getEquipment() == null ? null : defect.getEquipment().getName(),
                defect.getInspection() == null ? null : defect.getInspection().getId(),
                defect.getDefectDesc(),
                defect.getSeverity(),
                defect.getImageUrl(),
                mapDefectStatus(defect.getStatus()),
                defect.getPatrolUser() == null ? null : defect.getPatrolUser().getId(),
                defect.getReviewUser() == null ? null : defect.getReviewUser().getId(),
                mapReviewResult(defect.getReviewResult()),
                defect.getRepairUser() == null ? null : defect.getRepairUser().getId(),
                defect.getReportTime(),
                defect.getFinishTime()
        );
    }

    private String normalizeOrDefault(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value.trim().toUpperCase();
    }

    private String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String normalizeInspectionResult(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase()) {
            case "NORMAL", "正常" -> "正常";
            case "ABNORMAL", "异常" -> "异常";
            default -> value.trim();
        };
    }

    private String normalizeSeverity(String value) {
        if (value == null || value.isBlank()) {
            return "中";
        }
        return switch (value.trim().toUpperCase()) {
            case "LOW", "低" -> "低";
            case "MEDIUM", "中" -> "中";
            case "HIGH", "高" -> "高";
            default -> value.trim();
        };
    }

    private String mapDefectStatus(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase()) {
            case "PENDING_REVIEW", "待审核" -> "待审核";
            case "REPAIRING", "维修中" -> "维修中";
            case "COMPLETED", "已完成" -> "已完成";
            case "REJECTED", "已驳回" -> "已驳回";
            default -> value.trim();
        };
    }

    private String mapReviewResult(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase()) {
            case "APPROVED", "通过" -> "通过";
            case "REJECTED", "驳回" -> "驳回";
            default -> value.trim();
        };
    }
}
