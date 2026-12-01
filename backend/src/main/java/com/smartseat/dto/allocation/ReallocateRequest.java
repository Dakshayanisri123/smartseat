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
public class ReallocateRequest {
    private String cancelledRoomId;
    private String cancelledRoomName;
    private List<String> affectedSlots;
    private Boolean confirm;
}
