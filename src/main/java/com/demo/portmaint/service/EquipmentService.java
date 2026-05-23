package com.demo.portmaint.service;

import com.demo.portmaint.dto.EquipmentItemResponse;
import com.demo.portmaint.model.Equipment;
import com.demo.portmaint.repository.EquipmentRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class EquipmentService {

    private final EquipmentRepository equipmentRepository;

    public EquipmentService(EquipmentRepository equipmentRepository) {
        this.equipmentRepository = equipmentRepository;
    }

    public List<EquipmentItemResponse> listEquipment() {
        return equipmentRepository.findAll().stream()
                .sorted(Comparator.comparing(Equipment::getId).reversed())
                .map(this::toResponse)
                .toList();
    }

    public EquipmentItemResponse getEquipment(Long id) {
        Equipment equipment = equipmentRepository.findWithTypeById(id)
                .orElseThrow(() -> new IllegalArgumentException("equipment not found"));
        return toResponse(equipment);
    }

    private EquipmentItemResponse toResponse(Equipment equipment) {
        return new EquipmentItemResponse(
                equipment.getId(),
                equipment.getCode(),
                equipment.getName(),
                equipment.getType() == null ? null : equipment.getType().getName(),
                equipment.getModel(),
                equipment.getManufacturer(),
                equipment.getLocation(),
                mapEquipmentStatus(equipment.getStatus()),
                equipment.getServiceDate(),
                equipment.getLastMaintainDate(),
                equipment.getNextMaintainDate(),
                equipment.getMaintainCycleWeeks()
        );
    }

    private String mapEquipmentStatus(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        return switch (value.trim().toUpperCase()) {
            case "RUNNING", "运行中" -> "运行中";
            case "INSPECTING", "检修中" -> "检修中";
            case "FAULT", "故障" -> "故障";
            case "NEED_INSPECTION", "待巡检" -> "待巡检";
            default -> value.trim();
        };
    }
}
