package com.smartseat.controller;

import com.smartseat.dto.allocation.AllocationAssignmentDto;
import com.smartseat.dto.student.StudentImportResponse;
import com.smartseat.dto.student.StudentRequest;
import com.smartseat.dto.student.StudentResponse;
import com.smartseat.entity.Role;
import com.smartseat.security.UserPrincipal;
import com.smartseat.service.AllocationService;
import com.smartseat.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
@Tag(name = "Students", description = "Student management and search endpoints")
public class StudentController {

    private final StudentService studentService;
    private final AllocationService allocationService;

    @GetMapping
    @Operation(summary = "List or search students by roll number, name, or branch (Teacher only)")
    public ResponseEntity<List<StudentResponse>> getStudents(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String rollNumber,
        @RequestParam(required = false) String name,
        @RequestParam(required = false) String branch
    ) {
        return ResponseEntity.ok(studentService.getAllStudents(q, rollNumber, name, branch));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get student by ID (Teacher only)")
    public ResponseEntity<StudentResponse> getStudentById(@PathVariable String id) {
        return ResponseEntity.ok(studentService.getStudentById(id));
    }

    @GetMapping("/roll/{rollNumber}")
    @Operation(summary = "Get student by roll number (Teacher only)")
    public ResponseEntity<StudentResponse> getStudentByRollNumber(@PathVariable String rollNumber) {
        return ResponseEntity.ok(studentService.getStudentByRollNumber(rollNumber));
    }

    @GetMapping("/{rollNumber}/seat")
    @Operation(summary = "Get published seat allocations for a student roll number")
    public ResponseEntity<List<AllocationAssignmentDto>> getStudentSeat(
        @PathVariable String rollNumber,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        if (principal.getRole() == Role.STUDENT
            && (principal.getRollNumber() == null || !principal.getRollNumber().equals(rollNumber))) {
            throw new AccessDeniedException("Students can only view their own seat allocation.");
        }
        return ResponseEntity.ok(allocationService.getAllocationsForStudent(rollNumber, true));
    }

    @PostMapping
    @Operation(summary = "Create a new student (Teacher only)")
    public ResponseEntity<StudentResponse> createStudent(@Valid @RequestBody StudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.createStudent(request));
    }

    @PostMapping("/import")
    @Operation(summary = "Bulk import students (Teacher only)")
    public ResponseEntity<StudentImportResponse> importStudents(@RequestBody List<StudentRequest> requests) {
        return ResponseEntity.status(HttpStatus.CREATED).body(studentService.importStudents(requests));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing student (Teacher only)")
    public ResponseEntity<StudentResponse> updateStudent(
        @PathVariable String id,
        @Valid @RequestBody StudentRequest request
    ) {
        return ResponseEntity.ok(studentService.updateStudent(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a student (Teacher only)")
    public ResponseEntity<Map<String, String>> deleteStudent(@PathVariable String id) {
        studentService.deleteStudent(id);
        return ResponseEntity.ok(Map.of("message", "Student deleted successfully."));
    }
}
