package com.smartseat.dto.allocation;

import com.smartseat.dto.exam.ExamRequest;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllocationGenerateRequest {
    private String slotKey;
    private String date;
    private String timeSlot;
    private List<ExamRequest> exams;
    private List<String> examIds;
    private List<String> roomIds;
    private String strategy;
    private Boolean forceReplacePublished;
}
