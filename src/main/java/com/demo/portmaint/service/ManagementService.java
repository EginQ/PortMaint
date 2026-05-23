package com.demo.portmaint.service;

import com.demo.portmaint.dto.DefectItemResponse;
import com.demo.portmaint.dto.InspectionItemResponse;
import com.demo.portmaint.dto.MaintenancePlanItemResponse;
import com.demo.portmaint.dto.MaintenanceRecordItemResponse;
import com.demo.portmaint.dto.PurchasePlanItemDetailResponse;
import com.demo.portmaint.dto.PurchasePlanItemResponse;
import com.demo.portmaint.dto.RoleItemResponse;
import com.demo.portmaint.dto.UserItemResponse;
import com.demo.portmaint.dto.UserUpdateRequest;
import com.demo.portmaint.model.Defect;
import com.demo.portmaint.model.Inspection;
import com.demo.portmaint.model.MaintenancePlan;
import com.demo.portmaint.model.MaintenanceRecord;
import com.demo.portmaint.model.PurchasePlan;
import com.demo.portmaint.model.PurchasePlanItem;
import com.demo.portmaint.model.Role;
import com.demo.portmaint.model.UserAccount;
import com.demo.portmaint.repository.DefectRepository;
import com.demo.portmaint.repository.InspectionRepository;
import com.demo.portmaint.repository.MaintenancePlanRepository;
import com.demo.portmaint.repository.MaintenanceRecordRepository;
import com.demo.portmaint.repository.PurchasePlanItemRepository;
import com.demo.portmaint.repository.PurchasePlanRepository;
import com.demo.portmaint.repository.RoleRepository;
import com.demo.portmaint.repository.UserAccountRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

@Service
public class ManagementService {

    private final MaintenancePlanRepository maintenancePlanRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final InspectionRepository inspectionRepository;
    private final DefectRepository defectRepository;
    private final PurchasePlanRepository purchasePlanRepository;
    private final PurchasePlanItemRepository purchasePlanItemRepository;
    private final UserAccountRepository userAccountRepository;
    private final RoleRepository roleRepository;

    public ManagementService(MaintenancePlanRepository maintenancePlanRepository,
                             MaintenanceRecordRepository maintenanceRecordRepository,
                             InspectionRepository inspectionRepository,
                             DefectRepository defectRepository,
                             PurchasePlanRepository purchasePlanRepository,
                             PurchasePlanItemRepository purchasePlanItemRepository,
                             UserAccountRepository userAccountRepository,
                             RoleRepository roleRepository) {
        this.maintenancePlanRepository = maintenancePlanRepository;
        this.maintenanceRecordRepository = maintenanceRecordRepository;
        this.inspectionRepository = inspectionRepository;
        this.defectRepository = defectRepository;
        this.purchasePlanRepository = purchasePlanRepository;
        this.purchasePlanItemRepository = purchasePlanItemRepository;
        this.userAccountRepository = userAccountRepository;
        this.roleRepository = roleRepository;
    }

    public List<MaintenancePlanItemResponse> listPlans() {
        return maintenancePlanRepository.findAll().stream()
                .sorted(Comparator.comparing(MaintenancePlan::getStartTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toPlanResponse)
                .toList();
    }

    public List<MaintenanceRecordItemResponse> listRecords() {
        return maintenanceRecordRepository.findAll().stream()
                .sorted(Comparator.comparing(MaintenanceRecord::getMaintenanceTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toRecordResponse)
                .toList();
    }

    public List<InspectionItemResponse> listInspections() {
        return inspectionRepository.findAll().stream()
                .sorted(Comparator.comparing(Inspection::getInspectionTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toInspectionResponse)
                .toList();
    }

    public List<DefectItemResponse> listDefects() {
        return defectRepository.findAll().stream()
                .sorted(Comparator.comparing(Defect::getReportTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toDefectResponse)
                .toList();
    }

    public List<PurchasePlanItemResponse> listPurchasePlans() {
        return purchasePlanRepository.findAll().stream()
                .sorted(Comparator.comparing(PurchasePlan::getCreateTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toPurchasePlanResponse)
                .toList();
    }

    public List<UserItemResponse> listUsers() {
        return userAccountRepository.findAll().stream()
                .sorted(Comparator.comparing(UserAccount::getId).reversed())
                .map(this::toUserResponse)
                .toList();
    }

    public List<RoleItemResponse> listRoles() {
        return roleRepository.findAll().stream()
                .sorted(Comparator.comparing(Role::getId))
                .map(role -> new RoleItemResponse(role.getId(), role.getRoleName(), role.getRoleDesc()))
                .toList();
    }

    public UserItemResponse updateUser(Long id, UserUpdateRequest request) {
        UserAccount user = userAccountRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("user not found"));

        if (request.roleId() != null) {
            Role role = roleRepository.findById(request.roleId())
                    .orElseThrow(() -> new IllegalArgumentException("role not found"));
            user.setRole(role);
        }

        if (request.status() != null && !request.status().isBlank()) {
            user.setStatus(request.status().trim());
        }

        UserAccount saved = userAccountRepository.save(user);
        return toUserResponse(saved);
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

    private UserItemResponse toUserResponse(UserAccount user) {
        return new UserItemResponse(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getPhone(),
                user.getRole() == null ? null : user.getRole().getId(),
                user.getRole() == null ? null : user.getRole().getRoleName(),
                user.getStatus(),
                user.getCreateTime()
        );
    }

    private PurchasePlanItemResponse toPurchasePlanResponse(PurchasePlan plan) {
        List<PurchasePlanItemDetailResponse> items = purchasePlanItemRepository.findByPurchasePlanId(plan.getId()).stream()
                .sorted(Comparator.comparing(PurchasePlanItem::getId))
                .map(this::toPurchasePlanItemDetailResponse)
                .toList();

        String itemSummary = items.stream()
                .limit(3)
                .map(PurchasePlanItemDetailResponse::itemName)
                .filter(name -> name != null && !name.isBlank())
                .reduce((left, right) -> left + "、" + right)
                .orElse("");

        if (items.size() > 3 && !itemSummary.isBlank()) {
            itemSummary = itemSummary + "等";
        }

        return new PurchasePlanItemResponse(
                plan.getId(),
                plan.getPlanNo(),
                plan.getEquipment() == null ? null : plan.getEquipment().getId(),
                plan.getEquipment() == null ? null : plan.getEquipment().getName(),
                plan.getTitle(),
                plan.getPlanStatus(),
                plan.getCreator() == null ? null : plan.getCreator().getId(),
                plan.getCreator() == null ? null : plan.getCreator().getRealName(),
                plan.getReviewUser() == null ? null : plan.getReviewUser().getId(),
                plan.getReviewUser() == null ? null : plan.getReviewUser().getRealName(),
                plan.getReviewResult(),
                plan.getReviewTime(),
                plan.getCreateTime(),
                items.size(),
                itemSummary,
                items
        );
    }

    private PurchasePlanItemDetailResponse toPurchasePlanItemDetailResponse(PurchasePlanItem item) {
        BigDecimal quantity = item.getQuantity() == null ? BigDecimal.ZERO : item.getQuantity();
        BigDecimal price = item.getPrice() == null ? BigDecimal.ZERO : item.getPrice();
        BigDecimal total = item.getTotal() == null ? quantity.multiply(price) : item.getTotal();

        return new PurchasePlanItemDetailResponse(
                item.getId(),
                item.getItemName(),
                quantity,
                price,
                total
        );
    }
}
