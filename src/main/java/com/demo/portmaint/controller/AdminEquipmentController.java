package com.demo.portmaint.controller;

import com.demo.portmaint.dto.EquipmentItemResponse;
import com.demo.portmaint.dto.EquipmentTimelineResponse;
import com.demo.portmaint.service.AdminEquipmentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/equipment")
public class AdminEquipmentController {

    private final AdminEquipmentService adminEquipmentService;

    public AdminEquipmentController(AdminEquipmentService adminEquipmentService) {
        this.adminEquipmentService = adminEquipmentService;
    }

    @GetMapping
    public List<EquipmentItemResponse> listEquipment() {
        return adminEquipmentService.listEquipment();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getEquipment(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(adminEquipmentService.getEquipment(id));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", ex.getMessage()));
        }
    }

    @GetMapping("/{id}/timeline")
    public ResponseEntity<?> getEquipmentTimeline(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(adminEquipmentService.getEquipmentTimeline(id));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", ex.getMessage()));
        }
    }
}
