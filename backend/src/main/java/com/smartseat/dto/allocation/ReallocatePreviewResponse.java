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
public class ReallocatePreviewResponse {
    private boolean confirmed;
    private String cancelledRoomId;
    private String cancelledRoomName;
    private int displacedCount;
    private List<SlotPreview> slotPreviews;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SlotPreview {
        private String slotKey;
        private String date;
        private String timeSlot;
        private int totalStudents;
        private int remainingCapacity;
        private boolean sufficientCapacity;
        private int unallocatedCount;
        private String strategy;
        private List<String> selectedRoomIds;
        private List<AllocationAssignmentDto> newAssignments;
        private ValidationReportDto validation;
        private List<ChangedSeatDto> changedSeats;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChangedSeatDto {
        private String rollNumber;
        private String studentName;
        private String branch;
        private String oldRoom;
        private String oldSeat;
        private String newRoom;
        private String newSeat;
    }
}
