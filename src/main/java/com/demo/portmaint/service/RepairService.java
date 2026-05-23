package com.demo.portmaint.service;

import com.demo.portmaint.dto.DefectItemResponse;
import com.demo.portmaint.dto.EquipmentItemResponse;
import com.demo.portmaint.dto.MaterialConsumeRequest;
import com.demo.portmaint.dto.MaintenancePlanItemResponse;
import com.demo.portmaint.dto.MaintenanceRecordCreateRequest;
import com.demo.portmaint.dto.MaintenanceRecordItemResponse;
import com.demo.portmaint.dto.RepairDashboardResponse;
import com.demo.portmaint.model.Defect;
import com.demo.portmaint.model.Equipment;
import com.demo.portmaint.model.Material;
import com.demo.portmaint.model.MaterialUsage;
import com.demo.portmaint.model.MaintenancePlan;
import com.demo.portmaint.model.MaintenanceRecord;
import com.demo.portmaint.model.UserAccount;
import com.demo.portmaint.repository.DefectRepository;
import com.demo.portmaint.repository.EquipmentRepository;
import com.demo.portmaint.repository.MaterialRepository;
import com.demo.portmaint.repository.MaterialUsageRepository;
import com.demo.portmaint.repository.MaintenancePlanRepository;
import com.demo.portmaint.repository.MaintenanceRecordRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class RepairService {

    private static final int DUE_SOON_DAYS = 7;

    private final CurrentUserService currentUserService;
    private final EquipmentRepository equipmentRepository;
    private final EquipmentService equipmentService;
    private final DefectRepository defectRepository;
    private final MaintenancePlanRepository maintenancePlanRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final MaterialRepository materialRepository;
    private final MaterialUsageRepository materialUsageRepository;

    public RepairService(CurrentUserService currentUserService,
                         EquipmentRepository equipmentRepository,
                         EquipmentService equipmentService,
                         DefectRepository defectRepository,
                         MaintenancePlanRepository maintenancePlanRepository,
                         MaintenanceRecordRepository maintenanceRecordRepository,
                         MaterialRepository materialRepository,
                         MaterialUsageRepository materialUsageRepository) {
        this.currentUserService = currentUserService;
        this.equipmentRepository = equipmentRepository;
        this.equipmentService = equipmentService;
        this.defectRepository = defectRepository;
        this.maintenancePlanRepository = maintenancePlanRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.materialRepository = materialRepository;
        this.materialUsageRepository = materialUsageRepository;
    }

    public RepairDashboardResponse getDashboard() {
        List<DefectItemResponse> defectTasks = defectRepository.findApprovedOpenDefects("通过", "已完成").stream()
                .sorted(Comparator.comparing(Defect::getReportTime).reversed())
                .limit(20)
                .map(this::toDefectResponse)
                .toList();

        List<MaintenancePlanItemResponse> planTasks = maintenancePlanRepository
                .findTop20ByPlanStatusIgnoreCaseOrderByStartTimeDesc("已审核").stream()
                .sorted(Comparator.comparing(MaintenancePlan::getStartTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toPlanResponse)
                .toList();

        List<MaintenanceRecordItemResponse> recentRecords = maintenanceRecordRepository.findTop10ByOrderByMaintenanceTimeDesc().stream()
                .sorted(Comparator.comparing(MaintenanceRecord::getMaintenanceTime).reversed())
                .map(this::toRecordResponse)
                .toList();

        List<EquipmentItemResponse> equipmentList = equipmentService.listEquipment();
        LocalDate today = LocalDate.now();

        List<EquipmentItemResponse> overdueMaintainList = equipmentList.stream()
                .filter(item -> item.nextMaintainDate() != null && item.nextMaintainDate().isBefore(today))
                .sorted(Comparator.comparing(EquipmentItemResponse::nextMaintainDate))
                .toList();

        List<EquipmentItemResponse> dueSoonMaintainList = equipmentList.stream()
                .filter(item -> item.nextMaintainDate() != null)
                .filter(item -> !item.nextMaintainDate().isBefore(today))
                .filter(item -> !item.nextMaintainDate().isAfter(today.plusDays(DUE_SOON_DAYS)))
                .sorted(Comparator.comparing(EquipmentItemResponse::nextMaintainDate))
                .toList();

        return new RepairDashboardResponse(
                defectRepository.countApprovedOpenDefects("通过", "已完成"),
                maintenancePlanRepository.countByPlanStatusIgnoreCase("已审核"),
                defectTasks,
                planTasks,
                recentRecords,
                equipmentList,
                overdueMaintainList,
                dueSoonMaintainList
        );
    }

    public MaintenanceRecordItemResponse submitRecord(MaintenanceRecordCreateRequest request,
                                                      Authentication authentication) {
        if (request.equipId() == null) {
            throw new IllegalArgumentException("equipId is required");
        }
        if (request.planId() == null && request.defectId() == null) {
            throw new IllegalArgumentException("planId or defectId is required");
        }
        if (request.recordType() == null || request.recordType().isBlank()) {
            throw new IllegalArgumentException("recordType is required");
        }
        if (request.maintenanceDesc() == null || request.maintenanceDesc().isBlank()) {
            throw new IllegalArgumentException("maintenanceDesc is required");
        }
        if (request.materials() == null || request.materials().isEmpty()) {
            throw new IllegalArgumentException("materials are required for each maintenance record");
        }

        Equipment equipment = equipmentRepository.findWithTypeById(request.equipId())
                .orElseThrow(() -> new IllegalArgumentException("equipment not found"));
        UserAccount currentUser = currentUserService.requireCurrentUser(authentication);
        MaintenancePlan plan = null;
        Defect defect = null;

        if (request.planId() != null) {
            plan = maintenancePlanRepository.findById(request.planId())
                    .orElseThrow(() -> new IllegalArgumentException("plan not found"));
        }

        if (request.defectId() != null) {
            defect = defectRepository.findById(request.defectId())
                    .orElseThrow(() -> new IllegalArgumentException("defect not found"));
        }

        MaintenanceRecord record = MaintenanceRecord.builder()
                .plan(plan)
                .defect(defect)
                .equipment(equipment)
                .recordType(normalizeRecordType(request.recordType()))
                .maintenanceTime(LocalDateTime.now())
                .maintenanceUser(currentUser)
                .maintenanceDesc(request.maintenanceDesc().trim())
                .result(normalizeRecordResult(request.result()))
                .createTime(LocalDateTime.now())
                .build();

        MaintenanceRecord saved = maintenanceRecordRepository.save(record);
        saveMaterialUsage(saved, equipment, request.materials());
        updateDefectProgress(defect, currentUser, saved.getResult());
        updateMaintenanceSchedule(equipment, saved.getRecordType(), saved.getResult(), saved.getMaintenanceTime());
        return toRecordResponse(saved);
    }

    private void saveMaterialUsage(MaintenanceRecord record,
                                   Equipment equipment,
                                   List<MaterialConsumeRequest> requests) {
        List<MaterialUsage> usages = requests.stream()
                .map(request -> toMaterialUsage(record, equipment, request))
                .toList();
        materialUsageRepository.saveAll(usages);
    }

    private MaterialUsage toMaterialUsage(MaintenanceRecord record,
                                          Equipment equipment,
                                          MaterialConsumeRequest request) {
        if (request.materialId() == null) {
            throw new IllegalArgumentException("materialId is required");
        }
        if (request.quantity() == null || request.quantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("material quantity must be greater than 0");
        }

        Material material = materialRepository.findById(request.materialId())
                .orElseThrow(() -> new IllegalArgumentException("material not found"));

        BigDecimal currentStock = material.getStock() == null ? BigDecimal.ZERO : material.getStock();
        if (currentStock.compareTo(request.quantity()) < 0) {
            throw new IllegalArgumentException("material stock is insufficient");
        }

        BigDecimal price = material.getPrice() == null ? BigDecimal.ZERO : material.getPrice();
        BigDecimal total = request.quantity().multiply(price);
        material.setStock(currentStock.subtract(request.quantity()));
        materialRepository.save(material);

        return MaterialUsage.builder()
                .record(record)
                .equipment(equipment)
                .material(material)
                .quantity(request.quantity())
                .price(price)
                .total(total)
                .usageType(resolveUsageType(record.getRecordType()))
                .createTime(LocalDateTime.now())
                .build();
    }

    private void updateMaintenanceSchedule(Equipment equipment,
                                           String recordType,
                                           String result,
                                           LocalDateTime maintenanceTime) {
        if (equipment == null || !"保养".equals(recordType) || !"已完成".equals(result)) {
            return;
        }

        LocalDate maintainDate = maintenanceTime.toLocalDate();
        equipment.setLastMaintainDate(maintainDate);

        Integer cycleWeeks = equipment.getMaintainCycleWeeks();
        if (cycleWeeks != null && cycleWeeks > 0) {
            equipment.setNextMaintainDate(maintainDate.plusWeeks(cycleWeeks));
        }

        equipmentRepository.save(equipment);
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

    private MaintenancePlanItemResponse toPlanResponse(MaintenancePlan plan) {
        return new MaintenancePlanItemResponse(
                plan.getId(),
                plan.getPlanNo(),
                plan.getEquipment() == null ? null : plan.getEquipment().getId(),
                plan.getEquipment() == null ? null : plan.getEquipment().getName(),
                mapPlanType(plan.getPlanType()),
                plan.getTitle(),
                plan.getContent(),
                plan.getStartTime(),
                plan.getEndTime(),
                mapPlanStatus(plan.getPlanStatus()),
                plan.getEquipment() == null ? null : plan.getEquipment().getMaintainCycleWeeks(),
                plan.getCreator() == null ? null : plan.getCreator().getId(),
                plan.getReviewUser() == null ? null : plan.getReviewUser().getId(),
                mapReviewResult(plan.getReviewResult())
        );
    }

    private MaintenanceRecordItemResponse toRecordResponse(MaintenanceRecord record) {
        return new MaintenanceRecordItemResponse(
                record.getId(),
                record.getPlan() == null ? null : record.getPlan().getId(),
                record.getDefect() == null ? null : record.getDefect().getId(),
                record.getEquipment() == null ? null : record.getEquipment().getId(),
                record.getEquipment() == null ? null : record.getEquipment().getName(),
                record.getRecordType(),
                record.getMaintenanceTime(),
                record.getMaintenanceUser() == null ? null : record.getMaintenanceUser().getId(),
                record.getMaintenanceDesc(),
                record.getResult()
        );
    }

    private void updateDefectProgress(Defect defect, UserAccount currentUser, String result) {
        if (defect == null) {
            return;
        }

        defect.setRepairUser(currentUser);
        if ("已完成".equals(result)) {
            defect.setStatus("已完成");
            defect.setFinishTime(LocalDateTime.now());
        } else {
            defect.setStatus("维修中");
        }
        defectRepository.save(defect);
    }

    private String normalizeRecordType(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase()) {
            case "ROUTINE", "保养" -> "保养";
            case "REPAIR", "维修" -> "维修";
            default -> value.trim();
        };
    }

    private String normalizeRecordResult(String value) {
        if (value == null || value.isBlank()) {
            return "已完成";
        }
        return switch (value.trim().toUpperCase()) {
            case "COMPLETED", "已完成" -> "已完成";
            case "FOLLOW_UP_REQUIRED", "需跟进" -> "需跟进";
            default -> value.trim();
        };
    }

    private String resolveUsageType(String recordType) {
        if ("保养".equals(recordType)) {
            return "保养消耗";
        }
        return "维修消耗";
    }

    private String mapPlanStatus(String value) {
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

    private String mapPlanType(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase()) {
            case "ROUTINE", "保养" -> "保养";
            case "REPAIR", "维修" -> "维修";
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
}
