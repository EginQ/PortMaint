package com.demo.portmaint.controller;

import com.demo.portmaint.dto.DefectItemResponse;
import com.demo.portmaint.dto.DefectReviewRequest;
import com.demo.portmaint.dto.MaintenancePlanItemResponse;
import com.demo.portmaint.dto.PlanReviewRequest;
import com.demo.portmaint.dto.PurchasePlanItemResponse;
import com.demo.portmaint.service.AuditService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping("/defects/audits")
    public List<DefectItemResponse> listDefectAudits(@RequestParam(required = false) String reviewResult) {
        return auditService.listDefectAudits(reviewResult);
    }

    @PostMapping("/defects/{id}/review")
    public ResponseEntity<?> reviewDefect(@PathVariable Long id,
                                          @RequestBody DefectReviewRequest request,
                                          Authentication authentication) {
        try {
            return ResponseEntity.ok(auditService.reviewDefect(id, request, authentication));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/maintenance-plans/audits")
    public List<MaintenancePlanItemResponse> listPlanAudits(@RequestParam(required = false) String planStatus) {
        return auditService.listPlanAudits(planStatus);
    }

    @PostMapping("/maintenance-plans/{id}/review")
    public ResponseEntity<?> reviewPlan(@PathVariable Long id,
                                        @RequestBody PlanReviewRequest request,
                                        Authentication authentication) {
        try {
            return ResponseEntity.ok(auditService.reviewPlan(id, request, authentication));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/purchase-plans/audits")
    public List<PurchasePlanItemResponse> listPurchasePlanAudits(@RequestParam(required = false) String planStatus) {
        return auditService.listPurchasePlanAudits(planStatus);
    }

    @PostMapping("/purchase-plans/{id}/review")
    public ResponseEntity<?> reviewPurchasePlan(@PathVariable Long id,
                                                @RequestBody PlanReviewRequest request,
                                                Authentication authentication) {
        try {
            return ResponseEntity.ok(auditService.reviewPurchasePlan(id, request, authentication));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", ex.getMessage()));
        }
    }
}
