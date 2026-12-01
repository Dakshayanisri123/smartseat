package com.smartseat.controller;

import com.smartseat.dto.dashboard.TeacherDashboardResponse;
import com.smartseat.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/teacher")
@RequiredArgsConstructor
@Tag(name = "Teacher Dashboard", description = "Examination cell statistics and chart endpoints")
public class TeacherDashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/dashboard")
    @Operation(summary = "Get examination cell dashboard statistics and chart data (Teacher only)")
    public ResponseEntity<TeacherDashboardResponse> getDashboard() {
        return ResponseEntity.ok(dashboardService.getTeacherDashboard());
    }
}
