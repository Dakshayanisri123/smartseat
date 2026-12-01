package com.smartseat.controller;

import com.smartseat.dto.allocation.*;
import com.smartseat.entity.Role;
import com.smartseat.security.UserPrincipal;
import com.smartseat.service.AllocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/allocations")
@RequiredArgsConstructor
@Tag(name = "Allocations", description = "Smart seat allocation, validation, publishing, and room seating chart APIs")
public class AllocationController {

    private final AllocationService allocationService;

    @GetMapping
    @Operation(summary = "Get slot-grouped seat allocations (Published only for students)")
    public ResponseEntity<Map<String, SlotAllocationDto>> getAllAllocations(
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        boolean publishedOnly = principal.getRole() == Role.STUDENT;
        return ResponseEntity.ok(allocationService.getAllocationsBySlot(publishedOnly));
    }

    @PostMapping("/generate/{examId}")
    @Operation(summary = "Generate seat allocation for an exam (and its co-scheduled slot) (Teacher only)")
    public ResponseEntity<AllocationReportDto> generateForExam(
        @PathVariable String examId,
        @RequestBody(required = false) AllocationGenerateRequest request
    ) {
        return ResponseEntity.ok(allocationService.generateForExam(examId, request));
    }

    @PostMapping("/generate")
    @Operation(summary = "Generate seat allocation for a slot / exam list (Teacher only)")
    public ResponseEntity<AllocationReportDto> generateForSlot(
        @RequestBody AllocationGenerateRequest request
    ) {
        return ResponseEntity.ok(allocationService.generateForSlot(request));
    }

    @GetMapping("/exam/{examId}")
    @Operation(summary = "Get allocations for a specific exam")
    public ResponseEntity<List<AllocationAssignmentDto>> getAllocationsByExam(
        @PathVariable String examId,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        boolean publishedOnly = principal.getRole() == Role.STUDENT;
        return ResponseEntity.ok(allocationService.getAllocationsForExam(examId, publishedOnly));
    }

    @GetMapping("/student/{rollNumber}")
    @Operation(summary = "Get seat allocations for a student roll number")
    public ResponseEntity<List<AllocationAssignmentDto>> getAllocationsByStudent(
        @PathVariable String rollNumber,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        boolean isStudent = principal.getRole() == Role.STUDENT;
        if (isStudent && (principal.getRollNumber() == null || !principal.getRollNumber().equals(rollNumber))) {
            throw new AccessDeniedException("Students can only view their own seat allocation.");
        }
        return ResponseEntity.ok(allocationService.getAllocationsForStudent(rollNumber, isStudent));
    }

    @GetMapping("/room/{roomId}/exam/{examId}")
    @Operation(summary = "Get room seating chart grid for an exam")
    public ResponseEntity<RoomSeatingChartResponse> getRoomSeatingChart(
        @PathVariable String roomId,
        @PathVariable String examId,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        boolean publishedOnly = principal.getRole() == Role.STUDENT;
        return ResponseEntity.ok(allocationService.getRoomSeatingChart(roomId, examId, publishedOnly));
    }

    @PostMapping("/validate/{examId}")
    @Operation(summary = "Validate generated seat allocation for an exam (Teacher only)")
    public ResponseEntity<ValidationReportDto> validateExam(@PathVariable String examId) {
        return ResponseEntity.ok(allocationService.validateExam(examId));
    }

    @PostMapping("/validate")
    @Operation(summary = "Validate generated seat allocation for a time slot (Teacher only)")
    public ResponseEntity<ValidationReportDto> validateSlot(@RequestBody Map<String, Object> body) {
        String slotKey = body.get("slotKey") != null ? String.valueOf(body.get("slotKey")) : "";
        return ResponseEntity.ok(allocationService.validateSlot(slotKey));
    }

    @PostMapping("/publish/{examId}")
    @Operation(summary = "Publish validated seat allocation for an exam (Teacher only)")
    public ResponseEntity<AllocationReportDto> publishExam(@PathVariable String examId) {
        return ResponseEntity.ok(allocationService.publishExam(examId));
    }

    @PostMapping("/publish")
    @Operation(summary = "Publish validated seat allocation for a slot (Teacher only)")
    public ResponseEntity<AllocationReportDto> publishSlot(@RequestBody Map<String, Object> body) {
        String slotKey = body.get("slotKey") != null ? String.valueOf(body.get("slotKey")) : "";
        return ResponseEntity.ok(allocationService.publishSlot(slotKey));
    }

    @PostMapping("/reallocate")
    @Operation(summary = "Preview or confirm emergency room cancellation reallocation (Teacher only)")
    public ResponseEntity<ReallocatePreviewResponse> reallocate(@RequestBody ReallocateRequest request) {
        return ResponseEntity.ok(allocationService.reallocateForCancelledRoom(request));
    }

    @DeleteMapping("/exam/{examId}")
    @Operation(summary = "Delete unpublished allocations for an exam (Teacher only)")
    public ResponseEntity<Map<String, String>> deleteAllocationsForExam(
        @PathVariable String examId,
        @RequestParam(defaultValue = "false") boolean force
    ) {
        allocationService.deleteAllocationsForExam(examId, force);
        return ResponseEntity.ok(Map.of("message", "Allocations removed successfully."));
    }
}
