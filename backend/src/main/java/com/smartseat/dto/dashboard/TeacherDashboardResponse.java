package com.smartseat.dto.dashboard;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeacherDashboardResponse {
    private long totalStudents;
    private long totalRooms;
    private long totalExams;
    private long totalAllocatedStudents;
    private long availableSeats;
    private long brokenSeats;
    private long blockedSeats;
    private long pendingAllocations;
    private long publishedAllocations;
    private long unavailableRooms;
    private List<Map<String, Object>> branchDistribution;
    private List<Map<String, Object>> roomUtilization;
    private List<Map<String, Object>> examEnrollment;
}
