package com.demo.portmaint.service;

import com.demo.portmaint.dto.DefectItemResponse;
import com.demo.portmaint.dto.DefectReviewRequest;
import com.demo.portmaint.dto.MaintenancePlanItemResponse;
import com.demo.portmaint.dto.PlanReviewRequest;
import com.demo.portmaint.dto.PurchasePlanItemDetailResponse;
import com.demo.portmaint.dto.PurchasePlanItemResponse;
import com.demo.portmaint.model.ApprovalRecord;
import com.demo.portmaint.model.Defect;
import com.demo.portmaint.model.Material;
import com.demo.portmaint.model.MaintenancePlan;
import com.demo.portmaint.model.PurchasePlan;
import com.demo.portmaint.model.PurchasePlanItem;
import com.demo.portmaint.model.UserAccount;
import com.demo.portmaint.repository.ApprovalRecordRepository;
import com.demo.portmaint.repository.DefectRepository;
import com.demo.portmaint.repository.MaterialRepository;
import com.demo.portmaint.repository.MaintenancePlanRepository;
import com.demo.portmaint.repository.PurchasePlanItemRepository;
import com.demo.portmaint.repository.PurchasePlanRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class AuditService {

    private final CurrentUserService currentUserService;
    private final DefectRepository defectRepository;
    private final MaintenancePlanRepository maintenancePlanRepository;
    private final PurchasePlanRepository purchasePlanRepository;
    private final PurchasePlanItemRepository purchasePlanItemRepository;
    private final MaterialRepository materialRepository;
    private final ApprovalRecordRepository approvalRecordRepository;

    public AuditService(CurrentUserService currentUserService,
                        DefectRepository defectRepository,
                        MaintenancePlanRepository maintenancePlanRepository,
                        PurchasePlanRepository purchasePlanRepository,
                        PurchasePlanItemRepository purchasePlanItemRepository,
                        MaterialRepository materialRepository,
                        ApprovalRecordRepository approvalRecordRepository) {
        this.currentUserService = currentUserService;
        this.defectRepository = defectRepository;
        this.maintenancePlanRepository = maintenancePlanRepository;
        this.purchasePlanRepository = purchasePlanRepository;
        this.purchasePlanItemRepository = purchasePlanItemRepository;
        this.materialRepository = materialRepository;
        this.approvalRecordRepository = approvalRecordRepository;
    }

    public List<DefectItemResponse> listDefectAudits(String reviewResult) {
        return defectRepository.findAll().stream()
                .sorted(Comparator.comparing(Defect::getReportTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .filter(defect -> matchesReviewResult(defect.getReviewResult(), reviewResult))
                .map(this::toDefectResponse)
                .toList();
    }

    public DefectItemResponse reviewDefect(Long id, DefectReviewRequest request, Authentication authentication) {
        Defect defect = defectRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("defect not found"));
        UserAccount reviewer = currentUserService.requireCurrentUser(authentication);

        String reviewResult = normalizeReviewResult(request.reviewResult());
        String status = normalizeDefectStatus(request.status(), reviewResult);

        defect.setReviewUser(reviewer);
        defect.setReviewResult(reviewResult);
        defect.setReviewTime(LocalDateTime.now());
        defect.setStatus(status);
        if ("维修中".equals(status) && defect.getRepairUser() == null) {
            defect.setRepairUser(reviewer);
        }

        Defect saved = defectRepository.save(defect);
        saveApprovalRecord("DEFECT", saved.getId(), reviewer, reviewResult, firstNonBlank(request.reviewComment(), request.reviewRemark()));
        return toDefectResponse(saved);
    }

    public List<MaintenancePlanItemResponse> listPlanAudits(String planStatus) {
        return maintenancePlanRepository.findAll().stream()
                .sorted(Comparator.comparing(MaintenancePlan::getStartTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .filter(plan -> matchesPlanStatus(plan.getPlanStatus(), planStatus))
                .map(this::toPlanResponse)
                .toList();
    }

    public MaintenancePlanItemResponse reviewPlan(Long id, PlanReviewRequest request, Authentication authentication) {
        MaintenancePlan plan = maintenancePlanRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("plan not found"));
        UserAccount reviewer = currentUserService.requireCurrentUser(authentication);

        String reviewResult = normalizeReviewResult(request.reviewResult());
        String planStatus = normalizeMaintenancePlanStatus(request.planStatus(), reviewResult);

        plan.setReviewUser(reviewer);
        plan.setReviewResult(reviewResult);
        plan.setReviewTime(LocalDateTime.now());
        plan.setPlanStatus(planStatus);

        MaintenancePlan saved = maintenancePlanRepository.save(plan);
        saveApprovalRecord("MAINTENANCE_PLAN", saved.getId(), reviewer, reviewResult, firstNonBlank(request.reviewComment(), request.reviewRemark()));
        return toPlanResponse(saved);
    }

    public List<PurchasePlanItemResponse> listPurchasePlanAudits(String planStatus) {
        return purchasePlanRepository.findAll().stream()
                .sorted(Comparator.comparing(PurchasePlan::getCreateTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .filter(plan -> matchesPurchasePlanStatus(plan.getPlanStatus(), planStatus))
                .map(this::toPurchasePlanResponse)
                .toList();
    }

    public PurchasePlanItemResponse reviewPurchasePlan(Long id,
                                                       PlanReviewRequest request,
                                                       Authentication authentication) {
        PurchasePlan plan = purchasePlanRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("purchase plan not found"));
        UserAccount reviewer = currentUserService.requireCurrentUser(authentication);
        boolean wasApproved = "已通过".equals(normalizePurchasePlanStatus(plan.getPlanStatus(), null));

        String reviewResult = normalizeReviewResult(request.reviewResult());
        String planStatus = normalizePurchasePlanStatus(request.planStatus(), reviewResult);

        plan.setReviewUser(reviewer);
        plan.setReviewResult(reviewResult);
        plan.setReviewTime(LocalDateTime.now());
        plan.setPlanStatus(planStatus);

        PurchasePlan saved = purchasePlanRepository.save(plan);
        if (!wasApproved && "已通过".equals(planStatus)) {
            applyPurchaseStockIn(saved.getId());
        }
        saveApprovalRecord("PURCHASE_PLAN", saved.getId(), reviewer, reviewResult, firstNonBlank(request.reviewComment(), request.reviewRemark()));
        return toPurchasePlanResponse(saved);
    }

    private void applyPurchaseStockIn(Long purchasePlanId) {
        List<PurchasePlanItem> items = purchasePlanItemRepository.findByPurchasePlanId(purchasePlanId);
        for (PurchasePlanItem item : items) {
            Material material = item.getMaterial();
            if (material == null || item.getQuantity() == null) {
                continue;
            }

            BigDecimal currentStock = material.getStock() == null ? BigDecimal.ZERO : material.getStock();
            material.setStock(currentStock.add(item.getQuantity()));
            materialRepository.save(material);
        }
    }

    private boolean matchesReviewResult(String actual, String expected) {
        if (expected == null || expected.isBlank()) {
            return true;
        }
        return normalizeAuditFilter(expected).equals(normalizeAuditFilter(actual));
    }

    private boolean matchesPlanStatus(String actual, String expected) {
        if (expected == null || expected.isBlank()) {
            return true;
        }
        return normalizeMaintenancePlanStatus(actual, null).equals(normalizeMaintenancePlanStatus(expected, null));
    }

    private boolean matchesPurchasePlanStatus(String actual, String expected) {
        if (expected == null || expected.isBlank()) {
            return true;
        }
        return normalizePurchasePlanStatus(actual, null).equals(normalizePurchasePlanStatus(expected, null));
    }

    private String normalizeAuditFilter(String value) {
        if (value == null || value.isBlank()) {
            return "待审核";
        }
        return switch (value.trim().toUpperCase()) {
            case "APPROVED", "通过", "已审批", "已通过" -> "通过";
            case "REJECTED", "驳回", "已驳回" -> "驳回";
            case "PENDING", "PENDING_REVIEW", "待审核", "待审批", "NULL" -> "待审核";
            default -> value.trim();
        };
    }

    private String normalizeReviewResult(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("reviewResult is required");
        }
        return switch (value.trim().toUpperCase()) {
            case "APPROVED", "通过", "已审批", "已通过" -> "通过";
            case "REJECTED", "驳回", "已驳回" -> "驳回";
            default -> throw new IllegalArgumentException("invalid reviewResult");
        };
    }

    private String normalizeDefectStatus(String value, String reviewResult) {
        if (value != null && !value.isBlank()) {
            return switch (value.trim().toUpperCase()) {
                case "PENDING", "PENDING_REVIEW", "待审核" -> "待审核";
                case "REPAIRING", "维修中" -> "维修中";
                case "COMPLETED", "已完成" -> "已完成";
                case "REJECTED", "已驳回" -> "已驳回";
                default -> value.trim();
            };
        }
        return "通过".equals(reviewResult) ? "维修中" : "已驳回";
    }

    private String normalizeMaintenancePlanStatus(String value, String reviewResult) {
        if (value != null && !value.isBlank()) {
            return switch (value.trim().toUpperCase()) {
                case "PENDING", "PENDING_REVIEW", "待审核" -> "待审核";
                case "APPROVED", "已审批", "已通过" -> "已审批";
                case "REJECTED", "已驳回" -> "已驳回";
                case "IN_PROGRESS", "执行中" -> "执行中";
                case "COMPLETED", "已完成" -> "已完成";
                default -> value.trim();
            };
        }
        if (reviewResult == null || reviewResult.isBlank()) {
            return "";
        }
        return "通过".equals(reviewResult) ? "已审批" : "已驳回";
    }

    private String normalizePurchasePlanStatus(String value, String reviewResult) {
        if (value != null && !value.isBlank()) {
            return switch (value.trim().toUpperCase()) {
                case "PENDING", "PENDING_REVIEW", "SUBMITTED", "待审批", "待审核" -> "待审批";
                case "APPROVED", "通过", "已审批", "已通过" -> "已通过";
                case "REJECTED", "驳回", "已驳回" -> "已驳回";
                default -> value.trim();
            };
        }
        if (reviewResult == null || reviewResult.isBlank()) {
            return "";
        }
        return "通过".equals(reviewResult) ? "已通过" : "已驳回";
    }

    private void saveApprovalRecord(String businessType,
                                    Long businessId,
                                    UserAccount approver,
                                    String result,
                                    String comment) {
        approvalRecordRepository.save(ApprovalRecord.builder()
                .businessType(businessType)
                .businessId(businessId)
                .approver(approver)
                .result(result)
                .comment(comment)
                .approveTime(LocalDateTime.now())
                .build());
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first.trim();
        }
        if (second != null && !second.isBlank()) {
            return second.trim();
        }
        return null;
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
                normalizePurchasePlanStatus(plan.getPlanStatus(), null),
                plan.getCreator() == null ? null : plan.getCreator().getId(),
                plan.getCreator() == null ? null : plan.getCreator().getRealName(),
                plan.getReviewUser() == null ? null : plan.getReviewUser().getId(),
                plan.getReviewUser() == null ? null : plan.getReviewUser().getRealName(),
                normalizePurchasePlanStatus(plan.getReviewResult(), null),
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
        return new PurchasePlanItemDetailResponse(item.getId(), item.getItemName(), quantity, price, total);
    }
}
