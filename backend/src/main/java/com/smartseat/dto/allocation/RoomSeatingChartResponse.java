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
public class RoomSeatingChartResponse {
    private String roomId;
    private String roomName;
    private String building;
    private Integer rows;
    private Integer columns;
    private Integer capacity;
    private List<ChartSeatDto> seats;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChartSeatDto {
        private Integer row;
        private Integer column;
        private String seatNumber;
        private String rollNumber;
        private String studentName;
        private String branch;
        private String subject;
        private String status;
    }
}
