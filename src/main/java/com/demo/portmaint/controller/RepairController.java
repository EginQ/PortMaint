package com.demo.portmaint.controller;

import com.demo.portmaint.dto.MaintenanceRecordCreateRequest;
import com.demo.portmaint.dto.MaintenanceRecordItemResponse;
import com.demo.portmaint.dto.RepairDashboardResponse;
import com.demo.portmaint.service.RepairService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/mini/repair")
public class RepairController {

    private final RepairService repairService;

    public RepairController(RepairService repairService) {
        this.repairService = repairService;
    }

    @GetMapping("/dashboard")
    public RepairDashboardResponse getDashboard() {
        return repairService.getDashboard();
    }

    @PostMapping("/records")
    public ResponseEntity<?> submitRecord(@RequestBody MaintenanceRecordCreateRequest request,
                                          Authentication authentication) {
        try {
            MaintenanceRecordItemResponse response = repairService.submitRecord(request, authentication);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", ex.getMessage()));
        }
    }
}
