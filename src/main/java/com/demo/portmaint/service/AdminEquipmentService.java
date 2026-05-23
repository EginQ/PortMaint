package com.demo.portmaint.service;

import com.demo.portmaint.dto.DefectItemResponse;
import com.demo.portmaint.dto.EquipmentItemResponse;
import com.demo.portmaint.dto.EquipmentTimelineResponse;
import com.demo.portmaint.dto.InspectionItemResponse;
import com.demo.portmaint.dto.MaintenancePlanItemResponse;
import com.demo.portmaint.dto.MaintenanceRecordItemResponse;
import com.demo.portmaint.model.Defect;
import com.demo.portmaint.model.Inspection;
import com.demo.portmaint.model.MaintenancePlan;
import com.demo.portmaint.model.MaintenanceRecord;
import com.demo.portmaint.repository.DefectRepository;
import com.demo.portmaint.repository.InspectionRepository;
import com.demo.portmaint.repository.MaintenancePlanRepository;
import com.demo.portmaint.repository.MaintenanceRecordRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class AdminEquipmentService {

    private final EquipmentService equipmentService;
    private final MaintenancePlanRepository maintenancePlanRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final DefectRepository defectRepository;
    private final InspectionRepository inspectionRepository;

    public AdminEquipmentService(EquipmentService equipmentService,
                                 MaintenancePlanRepository maintenancePlanRepository,
                                 MaintenanceRecordRepository maintenanceRecordRepository,
                                 DefectRepository defectRepository,
                                 InspectionRepository inspectionRepository) {
        this.equipmentService = equipmentService;
        this.maintenancePlanRepository = maintenancePlanRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.defectRepository = defectRepository;
        this.inspectionRepository = inspectionRepository;
    }

    public List<EquipmentItemResponse> listEquipment() {
        return equipmentService.listEquipment();
    }

    public EquipmentItemResponse getEquipment(Long id) {
        return equipmentService.getEquipment(id);
    }

    public EquipmentTimelineResponse getEquipmentTimeline(Long id) {
        equipmentService.getEquipment(id);

        List<MaintenancePlanItemResponse> planTasks = maintenancePlanRepository
                .findTop20ByEquipmentIdOrderByStartTimeDesc(id).stream()
                .sorted(Comparator.comparing(MaintenancePlan::getStartTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toPlanResponse)
                .toList();

        List<MaintenanceRecordItemResponse> recentRecords = maintenanceRecordRepository
                .findTop20ByEquipmentIdOrderByMaintenanceTimeDesc(id).stream()
                .sorted(Comparator.comparing(MaintenanceRecord::getMaintenanceTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toRecordResponse)
                .toList();

        List<DefectItemResponse> defectTasks = defectRepository
                .findTop20ByEquipmentIdOrderByReportTimeDesc(id).stream()
                .sorted(Comparator.comparing(Defect::getReportTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toDefectResponse)
                .toList();

        List<InspectionItemResponse> inspections = inspectionRepository
                .findTop20ByEquipmentIdOrderByInspectionTimeDesc(id).stream()
                .sorted(Comparator.comparing(Inspection::getInspectionTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toInspectionResponse)
                .toList();

        return new EquipmentTimelineResponse(planTasks, recentRecords, defectTasks, inspections);
    }

    private MaintenancePlanItemResponse toPlanResponse(MaintenancePlan plan) {
        return new MaintenancePlanItemResponse(
                plan.getId(),
                plan.getPlanNo(),
                plan.getEquipment() == null ? null : plan.getEquipment().getId(),
                plan.getEquipment() == null ? null : plan.getEquipment().getName(),
                plan.getPlanType(),
                plan.getTitle(),
                plan.getContent(),
                plan.getStartTime(),
                plan.getEndTime(),
                plan.getPlanStatus(),
                plan.getEquipment() == null ? null : plan.getEquipment().getMaintainCycleWeeks(),
                plan.getCreator() == null ? null : plan.getCreator().getId(),
                plan.getReviewUser() == null ? null : plan.getReviewUser().getId(),
                plan.getReviewResult()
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

    private DefectItemResponse toDefectResponse(Defect defect) {
        return new DefectItemResponse(
                defect.getId(),
                defect.getEquipment() == null ? null : defect.getEquipment().getId(),
                defect.getEquipment() == null ? null : defect.getEquipment().getName(),
                defect.getInspection() == null ? null : defect.getInspection().getId(),
                defect.getDefectDesc(),
                defect.getSeverity(),
                defect.getImageUrl(),
                defect.getStatus(),
                defect.getPatrolUser() == null ? null : defect.getPatrolUser().getId(),
                defect.getReviewUser() == null ? null : defect.getReviewUser().getId(),
                defect.getReviewResult(),
                defect.getRepairUser() == null ? null : defect.getRepairUser().getId(),
                defect.getReportTime(),
                defect.getFinishTime()
        );
    }

    private InspectionItemResponse toInspectionResponse(Inspection inspection) {
        return new InspectionItemResponse(
                inspection.getId(),
                inspection.getEquipment() == null ? null : inspection.getEquipment().getId(),
                inspection.getEquipment() == null ? null : inspection.getEquipment().getName(),
                inspection.getInspector() == null ? null : inspection.getInspector().getId(),
                inspection.getInspector() == null ? null : inspection.getInspector().getRealName(),
                inspection.getResult(),
                inspection.getRemark(),
                inspection.getInspectionTime()
        );
    }
}
