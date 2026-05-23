package com.demo.portmaint.controller;

import com.demo.portmaint.dto.DefectCreateRequest;
import com.demo.portmaint.dto.DefectItemResponse;
import com.demo.portmaint.dto.ImageUploadResponse;
import com.demo.portmaint.dto.InspectionCreateRequest;
import com.demo.portmaint.dto.InspectionItemResponse;
import com.demo.portmaint.dto.PatrolDashboardResponse;
import com.demo.portmaint.service.FileStorageService;
import com.demo.portmaint.service.PatrolService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/mini/patrol")
public class PatrolController {

    private final PatrolService patrolService;
    private final FileStorageService fileStorageService;

    public PatrolController(PatrolService patrolService,
                            FileStorageService fileStorageService) {
        this.patrolService = patrolService;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/dashboard")
    public PatrolDashboardResponse getDashboard() {
        return patrolService.getDashboard();
    }

    @PostMapping("/inspections")
    public ResponseEntity<?> submitInspection(@RequestBody InspectionCreateRequest request,
                                              Authentication authentication) {
        try {
            InspectionItemResponse response = patrolService.submitInspection(request, authentication);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/defects")
    public ResponseEntity<?> submitDefect(@RequestBody DefectCreateRequest request,
                                          Authentication authentication) {
        try {
            DefectItemResponse response = patrolService.submitDefect(request, authentication);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", ex.getMessage()));
        }
    }

    @PostMapping("/defects/upload")
    public ResponseEntity<?> uploadDefectImage(@RequestParam("file") MultipartFile file) {
        try {
            return ResponseEntity.ok(fileStorageService.storeDefectImage(file));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("message", ex.getMessage()));
        }
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleStorageFailure(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("message", ex.getMessage()));
    }
}
