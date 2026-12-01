package com.smartseat.dto.allocation;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllocationAssignmentDto {
    private Long id;
    private String slotKey;
    private String examId;
    private Long numericExamId;
    private String subject;
    private String date;
    private String examDate;
    private String time;
    private String timeSlot;
    private String roomId;
    private Long numericRoomId;
    private String roomName;
    private String seatId;
    private String seatNumber;
    private Integer row;
    private Integer col;
    private String rollNumber;
    private String studentName;
    private String branch;
    private String status;
}
