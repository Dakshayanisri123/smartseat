package com.smartseat.dto.room;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomResponse {
    private String id;
    private Long numericId;
    private String name;
    private String roomName;
    private String building;
    private Integer rows;
    private Integer cols;
    private Integer columns;
    private Integer totalSeats;
    private Integer capacity;
    private Integer availableSeats;
    private String status;
    private List<String> brokenSeats;
    private List<String> blockedSeats;
}
