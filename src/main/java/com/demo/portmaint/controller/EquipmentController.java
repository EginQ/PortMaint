package com.demo.portmaint.controller;

import com.demo.portmaint.dto.EquipmentItemResponse;
import com.demo.portmaint.service.EquipmentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/mini/equipment")
public class EquipmentController {

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @GetMapping
    public List<EquipmentItemResponse> listEquipment() {
        return equipmentService.listEquipment();
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getEquipment(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(equipmentService.getEquipment(id));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("message", ex.getMessage()));
        }
    }
}
