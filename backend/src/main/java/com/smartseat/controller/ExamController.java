package com.smartseat.controller;

import com.smartseat.dto.exam.ExamRequest;
import com.smartseat.dto.exam.ExamResponse;
import com.smartseat.service.ExamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/exams")
@RequiredArgsConstructor
@Tag(name = "Exams", description = "Examination scheduling and management endpoints")
public class ExamController {

    private final ExamService examService;

    @GetMapping
    @Operation(summary = "List exams with optional date and branch filters")
    public ResponseEntity<List<ExamResponse>> getExams(
        @RequestParam(required = false) String date,
        @RequestParam(required = false) String branch
    ) {
        return ResponseEntity.ok(examService.getAllExams(date, branch));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get exam details by ID or subject code")
    public ResponseEntity<ExamResponse> getExamById(@PathVariable String id) {
        return ResponseEntity.ok(examService.getExamById(id));
    }

    @PostMapping
    @Operation(summary = "Create a new exam schedule (Teacher only)")
    public ResponseEntity<ExamResponse> createExam(@Valid @RequestBody ExamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(examService.createExam(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an exam schedule or assigned students (Teacher only)")
    public ResponseEntity<ExamResponse> updateExam(
        @PathVariable String id,
        @Valid @RequestBody ExamRequest request
    ) {
        return ResponseEntity.ok(examService.updateExam(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an exam schedule (Teacher only)")
    public ResponseEntity<Map<String, String>> deleteExam(@PathVariable String id) {
        examService.deleteExam(id);
        return ResponseEntity.ok(Map.of("message", "Exam deleted successfully."));
    }
}
