package com.demo.portmaint.service;

import com.demo.portmaint.dto.MaterialItemResponse;
import com.demo.portmaint.dto.MaterialUsageItemResponse;
import com.demo.portmaint.dto.PurchasePlanCreateItemRequest;
import com.demo.portmaint.dto.PurchasePlanCreateRequest;
import com.demo.portmaint.dto.PurchasePlanItemDetailResponse;
import com.demo.portmaint.dto.PurchasePlanItemResponse;
import com.demo.portmaint.model.Equipment;
import com.demo.portmaint.model.Material;
import com.demo.portmaint.model.MaterialUsage;
import com.demo.portmaint.model.PurchasePlan;
import com.demo.portmaint.model.PurchasePlanItem;
import com.demo.portmaint.model.UserAccount;
import com.demo.portmaint.repository.EquipmentRepository;
import com.demo.portmaint.repository.MaterialRepository;
import com.demo.portmaint.repository.MaterialUsageRepository;
import com.demo.portmaint.repository.PurchasePlanItemRepository;
import com.demo.portmaint.repository.PurchasePlanRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class MaterialService {

    private static final DateTimeFormatter PURCHASE_PLAN_NO_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final CurrentUserService currentUserService;
    private final EquipmentRepository equipmentRepository;
    private final MaterialRepository materialRepository;
    private final MaterialUsageRepository materialUsageRepository;
    private final PurchasePlanRepository purchasePlanRepository;
    private final PurchasePlanItemRepository purchasePlanItemRepository;

    public MaterialService(CurrentUserService currentUserService,
                           EquipmentRepository equipmentRepository,
                           MaterialRepository materialRepository,
                           MaterialUsageRepository materialUsageRepository,
                           PurchasePlanRepository purchasePlanRepository,
                           PurchasePlanItemRepository purchasePlanItemRepository) {
        this.currentUserService = currentUserService;
        this.equipmentRepository = equipmentRepository;
        this.materialRepository = materialRepository;
        this.materialUsageRepository = materialUsageRepository;
        this.purchasePlanRepository = purchasePlanRepository;
        this.purchasePlanItemRepository = purchasePlanItemRepository;
    }

    public List<MaterialItemResponse> listMaterials(String keyword) {
        String normalizedKeyword = normalizeKeyword(keyword);
        return materialRepository.findAll().stream()
                .sorted(Comparator.comparing(Material::getId).reversed())
                .filter(item -> matchesKeyword(normalizedKeyword,
                        item.getName(),
                        item.getSpecification(),
                        item.getUnit(),
                        item.getStatus()))
                .map(this::toMaterialResponse)
                .toList();
    }

    public List<MaterialUsageItemResponse> listUsage(String keyword) {
        String normalizedKeyword = normalizeKeyword(keyword);
        return materialUsageRepository.findAll().stream()
                .sorted(Comparator.comparing(MaterialUsage::getCreateTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .filter(item -> matchesKeyword(normalizedKeyword,
                        item.getEquipment() == null ? null : item.getEquipment().getName(),
                        item.getMaterial() == null ? null : item.getMaterial().getName(),
                        item.getMaterial() == null ? null : item.getMaterial().getSpecification(),
                        item.getUsageType()))
                .map(this::toUsageResponse)
                .toList();
    }

    public List<PurchasePlanItemResponse> listPurchasePlans(String keyword) {
        String normalizedKeyword = normalizeKeyword(keyword);
        return purchasePlanRepository.findAll().stream()
                .sorted(Comparator.comparing(PurchasePlan::getCreateTime,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::toPurchasePlanResponse)
                .filter(item -> matchesKeyword(normalizedKeyword,
                        item.planNo(),
                        item.equipmentName(),
                        item.title(),
                        item.planStatus(),
                        item.reviewResult(),
                        item.itemSummary(),
                        item.creatorName(),
                        item.reviewUserName(),
                        joinItemNames(item.items())))
                .toList();
    }

    public PurchasePlanItemResponse createPurchasePlan(PurchasePlanCreateRequest request,
                                                       Authentication authentication) {
        if (request.equipId() == null) {
            throw new IllegalArgumentException("equipId is required");
        }
        if (request.title() == null || request.title().isBlank()) {
            throw new IllegalArgumentException("title is required");
        }
        if (request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException("purchase items are required");
        }

        Equipment equipment = equipmentRepository.findById(request.equipId())
                .orElseThrow(() -> new IllegalArgumentException("equipment not found"));
        UserAccount currentUser = currentUserService.requireCurrentUser(authentication);
        LocalDateTime now = LocalDateTime.now();

        PurchasePlan purchasePlan = purchasePlanRepository.save(PurchasePlan.builder()
                .planNo("CG" + now.format(PURCHASE_PLAN_NO_FORMATTER))
                .equipment(equipment)
                .title(request.title().trim())
                .planStatus("待审批")
                .creator(currentUser)
                .createTime(now)
                .build());

        List<PurchasePlanItem> items = request.items().stream()
                .map(item -> toPurchasePlanItem(item, purchasePlan))
                .toList();
        purchasePlanItemRepository.saveAll(items);

        return toPurchasePlanResponse(purchasePlan);
    }

    private MaterialItemResponse toMaterialResponse(Material material) {
        return new MaterialItemResponse(
                material.getId(),
                material.getName(),
                material.getSpecification(),
                material.getUnit(),
                defaultDecimal(material.getStock()),
                defaultDecimal(material.getPrice()),
                mapMaterialStatus(material.getStatus())
        );
    }

    private MaterialUsageItemResponse toUsageResponse(MaterialUsage usage) {
        BigDecimal quantity = defaultDecimal(usage.getQuantity());
        BigDecimal price = defaultDecimal(usage.getPrice());
        BigDecimal total = usage.getTotal() == null ? quantity.multiply(price) : usage.getTotal();

        return new MaterialUsageItemResponse(
                usage.getId(),
                usage.getRecord() == null ? null : usage.getRecord().getId(),
                usage.getEquipment() == null ? null : usage.getEquipment().getId(),
                usage.getEquipment() == null ? null : usage.getEquipment().getName(),
                usage.getMaterial() == null ? null : usage.getMaterial().getId(),
                usage.getMaterial() == null ? null : usage.getMaterial().getName(),
                usage.getMaterial() == null ? null : usage.getMaterial().getSpecification(),
                quantity,
                price,
                total,
                mapUsageType(usage.getUsageType()),
                usage.getCreateTime()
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
                mapPurchasePlanStatus(plan.getPlanStatus()),
                plan.getCreator() == null ? null : plan.getCreator().getId(),
                plan.getCreator() == null ? null : plan.getCreator().getRealName(),
                plan.getReviewUser() == null ? null : plan.getReviewUser().getId(),
                plan.getReviewUser() == null ? null : plan.getReviewUser().getRealName(),
                mapPurchasePlanStatus(plan.getReviewResult()),
                plan.getReviewTime(),
                plan.getCreateTime(),
                items.size(),
                itemSummary,
                items
        );
    }

    private PurchasePlanItemDetailResponse toPurchasePlanItemDetailResponse(PurchasePlanItem item) {
        BigDecimal quantity = defaultDecimal(item.getQuantity());
        BigDecimal price = defaultDecimal(item.getPrice());
        BigDecimal total = item.getTotal() == null ? quantity.multiply(price) : item.getTotal();
        return new PurchasePlanItemDetailResponse(item.getId(), item.getItemName(), quantity, price, total);
    }

    private PurchasePlanItem toPurchasePlanItem(PurchasePlanCreateItemRequest request, PurchasePlan purchasePlan) {
        if (request.quantity() == null || request.quantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("purchase item quantity must be greater than 0");
        }

        Material material = null;
        if (request.materialId() != null) {
            material = materialRepository.findById(request.materialId())
                    .orElseThrow(() -> new IllegalArgumentException("material not found"));
        }

        String itemName = request.itemName();
        if ((itemName == null || itemName.isBlank()) && material != null) {
            itemName = material.getName();
        }
        if (itemName == null || itemName.isBlank()) {
            throw new IllegalArgumentException("purchase item name is required");
        }

        BigDecimal price = request.price();
        if (price == null && material != null) {
            price = material.getPrice();
        }
        price = defaultDecimal(price);

        return PurchasePlanItem.builder()
                .purchasePlan(purchasePlan)
                .material(material)
                .itemName(itemName.trim())
                .quantity(request.quantity())
                .price(price)
                .total(request.quantity().multiply(price))
                .build();
    }

    private String joinItemNames(List<PurchasePlanItemDetailResponse> items) {
        return items.stream()
                .map(PurchasePlanItemDetailResponse::itemName)
                .filter(name -> name != null && !name.isBlank())
                .reduce((left, right) -> left + " " + right)
                .orElse(null);
    }

    private boolean matchesKeyword(String keyword, String... values) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        for (String value : values) {
            if (value != null && value.toLowerCase(Locale.ROOT).contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        return keyword.trim().toLowerCase(Locale.ROOT);
    }

    private BigDecimal defaultDecimal(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String mapMaterialStatus(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase(Locale.ROOT)) {
            case "ENABLED", "待用", "启用" -> "启用";
            case "DISABLED", "停用" -> "停用";
            default -> value.trim();
        };
    }

    private String mapUsageType(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase(Locale.ROOT)) {
            case "MAINTENANCE", "维修消耗" -> "维修消耗";
            case "ROUTINE", "保养消耗" -> "保养消耗";
            default -> value.trim();
        };
    }

    private String mapPurchasePlanStatus(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase(Locale.ROOT)) {
            case "PENDING", "PENDING_REVIEW", "SUBMITTED", "待审批", "待审核" -> "待审批";
            case "APPROVED", "通过", "已审批", "已通过" -> "已通过";
            case "REJECTED", "驳回", "已驳回" -> "已驳回";
            default -> value.trim();
        };
    }
}
