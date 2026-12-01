package com.smartseat.dto.room;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomRequest {

    private String id;
    private String name;
    private String roomName;
    private String building;

    @Min(value = 1, message = "Rows must be at least 1")
    @Max(value = 50, message = "Rows cannot exceed 50")
    private Integer rows;

    @Min(value = 1, message = "Columns must be at least 1")
    @Max(value = 50, message = "Columns cannot exceed 50")
    private Integer cols;

    @Min(value = 1, message = "Columns must be at least 1")
    @Max(value = 50, message = "Columns cannot exceed 50")
    private Integer columns;

    private String status;

    public String resolveRoomName() {
        if (roomName != null && !roomName.isBlank()) {
            return roomName.trim();
        }
        if (name != null && !name.isBlank()) {
            return name.trim();
        }
        return "";
    }

    public Integer resolveColumns() {
        if (columns != null) {
            return columns;
        }
        return cols;
    }
}
