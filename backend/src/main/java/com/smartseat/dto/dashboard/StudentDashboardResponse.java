package com.smartseat.dto.dashboard;

import com.smartseat.dto.allocation.AllocationAssignmentDto;
import com.smartseat.dto.exam.ExamResponse;
import com.smartseat.dto.student.StudentResponse;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentDashboardResponse {
    private StudentResponse profile;
    private List<ExamResponse> upcomingExams;
    private List<AllocationAssignmentDto> publishedAllocations;
    private List<HallTicketDto> hallTickets;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HallTicketDto {
        private String examId;
        private String subjectName;
        private String branch;
        private String examDate;
        private String examTime;
        private String roomName;
        private String building;
        private String seatNumber;
        private Integer row;
        private Integer column;
        private String studentName;
        private String rollNumber;
        private String status;
    }
}
