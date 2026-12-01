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
public class ValidationReportDto {
    private boolean valid;
    private boolean isValid;
    private int totalStudents;
    private int totalAllocated;
    private int unallocatedStudents;
    private int unassignedStudents;
    private int duplicateSeats;
    private int duplicateSeatAssignments;
    private int adjacencyViolations;
    private int constraintViolations;
    private int adjacencyPairsChecked;
    private int unavailableSeatViolations;
    private int brokenSeatsUsed;
    private int unavailableRoomViolations;
    private List<String> errorMessages;
    private List<String> violationDetails;
}
