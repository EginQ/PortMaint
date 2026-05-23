package com.demo.portmaint.controller;

import com.demo.portmaint.dto.DefectStatsResponse;
import com.demo.portmaint.dto.MaterialStatsResponse;
import com.demo.portmaint.dto.MaintenanceStatsResponse;
import com.demo.portmaint.service.MaterialStatsService;
import com.demo.portmaint.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;
    private final MaterialStatsService materialStatsService;

    public StatsController(
            StatsService statsService,
            MaterialStatsService materialStatsService
    ) {
        this.statsService = statsService;
        this.materialStatsService = materialStatsService;
    }

    @GetMapping("/maintenance")
    public MaintenanceStatsResponse maintenance() {
        return statsService.getMaintenanceStats();
    }

    @GetMapping("/defect")
    public DefectStatsResponse defect() {
        return statsService.getDefectStats();
    }

    @GetMapping("/material")
    public MaterialStatsResponse material() {
        return materialStatsService.getMaterialStats();
    }
}
