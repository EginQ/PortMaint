package com.demo.portmaint.dto;

import java.time.LocalDate;

public record EquipmentItemResponse(
        Long id,
        String code,
        String name,
        String typeName,
        String model,
        String manufacturer,
        String location,
        String status,
        LocalDate serviceDate,
        LocalDate lastMaintainDate,
        LocalDate nextMaintainDate,
        Integer maintainCycleWeeks
) {
}
