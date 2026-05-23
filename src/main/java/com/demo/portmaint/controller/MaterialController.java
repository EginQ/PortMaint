package com.demo.portmaint.controller;

import com.demo.portmaint.dto.MaterialItemResponse;
import com.demo.portmaint.dto.MaterialUsageItemResponse;
import com.demo.portmaint.dto.PurchasePlanCreateRequest;
import com.demo.portmaint.dto.PurchasePlanItemResponse;
import com.demo.portmaint.service.MaterialService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MaterialController {

    private final MaterialService materialService;

    public MaterialController(MaterialService materialService) {
        this.materialService = materialService;
    }

    @GetMapping("/materials")
    public List<MaterialItemResponse> listMaterials(@RequestParam(required = false) String keyword) {
        return materialService.listMaterials(keyword);
    }

    @GetMapping("/material-usage")
    public List<MaterialUsageItemResponse> listUsage(@RequestParam(required = false) String keyword) {
        return materialService.listUsage(keyword);
    }

    @GetMapping("/purchase-plans")
    public List<PurchasePlanItemResponse> listPurchasePlans(@RequestParam(required = false) String keyword) {
        return materialService.listPurchasePlans(keyword);
    }

    @PostMapping("/purchase-plans")
    public ResponseEntity<?> createPurchasePlan(@RequestBody PurchasePlanCreateRequest request,
                                                Authentication authentication) {
        try {
            return ResponseEntity.ok(materialService.createPurchasePlan(request, authentication));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", ex.getMessage()));
        }
    }
}
