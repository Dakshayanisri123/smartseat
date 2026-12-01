package com.smartseat.dto.exam;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamResponse {
    private String id;
    private Long numericId;
    private String subject;
    private String subjectName;
    private String subjectCode;
    private String branch;
    private String date;
    private LocalDate examDate;
    private String timeSlot;
    private String shortTime;
    private LocalTime startTime;
    private LocalTime endTime;
    private String session;
    private String status;
    private String rawStatus;
    private Integer studentCount;
    private List<String> assignedRollNumbers;
}
