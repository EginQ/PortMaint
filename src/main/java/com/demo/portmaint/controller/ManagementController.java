package com.demo.portmaint.controller;

import com.demo.portmaint.dto.DefectItemResponse;
import com.demo.portmaint.dto.InspectionItemResponse;
import com.demo.portmaint.dto.MaintenancePlanItemResponse;
import com.demo.portmaint.dto.MaintenanceRecordItemResponse;
import com.demo.portmaint.dto.RoleItemResponse;
import com.demo.portmaint.dto.UserItemResponse;
import com.demo.portmaint.dto.UserUpdateRequest;
import com.demo.portmaint.service.ManagementService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ManagementController {

    private final ManagementService managementService;

    public ManagementController(ManagementService managementService) {
        this.managementService = managementService;
    }

    @GetMapping("/maintenance-plans")
    public List<MaintenancePlanItemResponse> listPlans() {
        return managementService.listPlans();
    }

    @GetMapping("/maintenance-records")
    public List<MaintenanceRecordItemResponse> listRecords() {
        return managementService.listRecords();
    }

    @GetMapping("/inspections")
    public List<InspectionItemResponse> listInspections() {
        return managementService.listInspections();
    }

    @GetMapping("/defects")
    public List<DefectItemResponse> listDefects() {
        return managementService.listDefects();
    }

    @GetMapping("/users")
    public List<UserItemResponse> listUsers() {
        return managementService.listUsers();
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<?> updateUser(@PathVariable Long id, @RequestBody UserUpdateRequest request) {
        try {
            return ResponseEntity.ok(managementService.updateUser(id, request));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/roles")
    public List<RoleItemResponse> listRoles() {
        return managementService.listRoles();
    }
}
