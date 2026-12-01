package com.smartseat.controller;

import com.smartseat.dto.allocation.AllocationAssignmentDto;
import com.smartseat.dto.dashboard.StudentDashboardResponse;
import com.smartseat.dto.exam.ExamResponse;
import com.smartseat.dto.student.StudentResponse;
import com.smartseat.security.UserPrincipal;
import com.smartseat.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/student")
@RequiredArgsConstructor
@Tag(name = "Student Dashboard", description = "Self-service endpoints for the authenticated student")
public class StudentDashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/dashboard")
    @Operation(summary = "Get logged-in student's profile, exams, published allocations, and hall tickets")
    public ResponseEntity<StudentDashboardResponse> getDashboard(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(dashboardService.getStudentDashboard(principal));
    }

    @GetMapping("/profile")
    @Operation(summary = "Get logged-in student's profile")
    public ResponseEntity<StudentResponse> getProfile(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(dashboardService.getStudentDashboard(principal).getProfile());
    }

    @GetMapping("/exams")
    @Operation(summary = "Get logged-in student's upcoming exams")
    public ResponseEntity<List<ExamResponse>> getExams(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(dashboardService.getStudentDashboard(principal).getUpcomingExams());
    }

    @GetMapping("/allocations")
    @Operation(summary = "Get logged-in student's published seat allocations")
    public ResponseEntity<List<AllocationAssignmentDto>> getAllocations(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(dashboardService.getStudentDashboard(principal).getPublishedAllocations());
    }

    @GetMapping("/hall-ticket/{examId}")
    @Operation(summary = "Get logged-in student's hall ticket details for a published exam")
    public ResponseEntity<StudentDashboardResponse.HallTicketDto> getHallTicket(
        @PathVariable String examId,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(dashboardService.getHallTicket(principal, examId));
    }
}
