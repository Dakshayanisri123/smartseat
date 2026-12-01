package com.smartseat.controller;

import com.smartseat.dto.room.RoomRequest;
import com.smartseat.dto.room.RoomResponse;
import com.smartseat.dto.room.SeatDto;
import com.smartseat.dto.room.SeatStatusRequest;
import com.smartseat.service.RoomService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
@Tag(name = "Rooms", description = "Examination room and seat management endpoints")
public class RoomController {

    private final RoomService roomService;

    @GetMapping
    @Operation(summary = "List all examination rooms and seat availability summaries")
    public ResponseEntity<List<RoomResponse>> getRooms() {
        return ResponseEntity.ok(roomService.getAllRooms());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get room details by ID or room code")
    public ResponseEntity<RoomResponse> getRoomById(@PathVariable String id) {
        return ResponseEntity.ok(roomService.getRoomById(id));
    }

    @GetMapping("/{id}/seats")
    @Operation(summary = "Get all individual seats for a room")
    public ResponseEntity<List<SeatDto>> getRoomSeats(@PathVariable String id) {
        return ResponseEntity.ok(roomService.getSeatsForRoom(id));
    }

    @PostMapping
    @Operation(summary = "Create a room and auto-generate its seat grid (Teacher only)")
    public ResponseEntity<RoomResponse> createRoom(@Valid @RequestBody RoomRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(roomService.createRoom(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update room dimensions, name, or availability status (Teacher only)")
    public ResponseEntity<RoomResponse> updateRoom(
        @PathVariable String id,
        @Valid @RequestBody RoomRequest request
    ) {
        return ResponseEntity.ok(roomService.updateRoom(id, request));
    }

    @RequestMapping(value = "/{id}/seats/{seatNumber}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    @Operation(summary = "Update an individual seat status (AVAILABLE, BROKEN, BLOCKED) (Teacher only)")
    public ResponseEntity<SeatDto> updateSeatStatus(
        @PathVariable String id,
        @PathVariable String seatNumber,
        @Valid @RequestBody SeatStatusRequest request
    ) {
        return ResponseEntity.ok(roomService.updateSeatStatus(id, seatNumber, request.getStatus()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a room (Teacher only)")
    public ResponseEntity<Map<String, String>> deleteRoom(@PathVariable String id) {
        roomService.deleteRoom(id);
        return ResponseEntity.ok(Map.of("message", "Room deleted successfully."));
    }
}
