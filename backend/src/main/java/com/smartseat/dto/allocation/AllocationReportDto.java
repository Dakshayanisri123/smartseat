package com.smartseat.dto.allocation;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllocationReportDto {
    private boolean success;
    private String slotKey;
    private String strategy;
    private int totalStudents;
    private int allocatedCount;
    private int seatsUsed;
    private int unallocatedCount;
    private int availableSeats;
    private String status;
    private String message;
    private List<AllocationAssignmentDto> assignments;
    private List<Object> unallocatedStudents;
    private ValidationReportDto validation;
}
