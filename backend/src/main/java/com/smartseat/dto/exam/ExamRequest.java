package com.smartseat.dto.exam;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExamRequest {
    private String id;
    private String subject;
    private String subjectName;
    private String subjectCode;
    private String branch;
    private String date;
    private String examDate;
    private String timeSlot;
    private String startTime;
    private String endTime;
    private String session;
    private String status;
    private Integer studentCount;
    private List<String> assignedRollNumbers;

    public String resolveSubjectName() {
        if (subjectName != null && !subjectName.isBlank()) {
            return subjectName.trim();
        }
        if (subject != null && !subject.isBlank()) {
            return subject.trim();
        }
        return "";
    }

    public String resolveSubjectCode() {
        if (subjectCode != null && !subjectCode.isBlank()) {
            return subjectCode.trim();
        }
        if (id != null && !id.isBlank()) {
            return id.trim();
        }
        return "";
    }
}
