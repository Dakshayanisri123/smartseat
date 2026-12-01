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
public class SlotAllocationDto {
    private String slotKey;
    private String date;
    private String timeSlot;
    private String status;
    private String strategy;
    private List<String> selectedRoomIds;
    private List<AllocationAssignmentDto> assignments;
    private List<Object> unallocatedStudents;
}
