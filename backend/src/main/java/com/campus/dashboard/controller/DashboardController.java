package com.campus.dashboard.controller;

import com.campus.common.R;
import com.campus.dashboard.service.DashboardService;
import com.campus.security.RequirePermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/stats")
    @RequirePermission("dashboard:view")
    public R<Map<String, Object>> stats() {
        return R.ok(dashboardService.stats());
    }
}
