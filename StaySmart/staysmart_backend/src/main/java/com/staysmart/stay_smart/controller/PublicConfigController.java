package com.staysmart.stay_smart.controller;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
public class PublicConfigController {

    private final String maintenancePageStatus;

    public PublicConfigController(
            @Value("${maintenance-page.status:ON}") String maintenancePageStatus) {
        this.maintenancePageStatus = maintenancePageStatus;
    }

    @GetMapping("/maintenance-status")
    public ResponseEntity<Map<String, Object>> maintenanceStatus() {
        boolean enabled = "ON".equalsIgnoreCase(maintenancePageStatus.trim());
        return ResponseEntity.ok(Map.of(
                "maintenancePageStatus", enabled ? "ON" : "OFF",
                "enabled", enabled
        ));
    }
}
