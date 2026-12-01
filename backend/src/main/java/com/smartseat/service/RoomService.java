package com.smartseat.service;

import com.smartseat.dto.room.RoomRequest;
import com.smartseat.dto.room.RoomResponse;
import com.smartseat.dto.room.SeatDto;
import com.smartseat.entity.Room;
import com.smartseat.entity.RoomStatus;
import com.smartseat.entity.Seat;
import com.smartseat.entity.SeatStatus;
import com.smartseat.exception.DuplicateResourceException;
import com.smartseat.exception.ResourceNotFoundException;
import com.smartseat.repository.RoomRepository;
import com.smartseat.repository.SeatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository roomRepository;
    private final SeatRepository seatRepository;

    @Transactional(readOnly = true)
    public List<RoomResponse> getAllRooms() {
        return roomRepository.findAllByOrderByIdAsc().stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse getRoomById(String idOrCode) {
        return toResponse(findRoomEntity(idOrCode));
    }

    @Transactional(readOnly = true)
    public List<SeatDto> getSeatsForRoom(String idOrCode) {
        Room room = findRoomEntity(idOrCode);
        return seatRepository.findByRoomIdOrderByRowNumberAscColumnNumberAsc(room.getId())
            .stream()
            .map(s -> SeatDto.builder()
                .id(s.getId())
                .seatId(s.getSeatNumber())
                .seatNumber(s.getSeatNumber())
                .row(s.getRowNumber())
                .column(s.getColumnNumber())
                .status(s.getStatus().name())
                .build())
            .toList();
    }

    @Transactional
    public RoomResponse createRoom(RoomRequest request) {
        String roomName = request.resolveRoomName();
        if (roomName.isBlank()) {
            throw new IllegalArgumentException("Room name is required.");
        }
        if (roomRepository.existsByRoomNameIgnoreCase(roomName)) {
            throw new DuplicateResourceException("Room already exists with name: " + roomName);
        }
        Integer rows = request.getRows();
        Integer cols = request.resolveColumns();
        if (rows == null || rows < 1 || cols == null || cols < 1) {
            throw new IllegalArgumentException("Valid rows and columns (>= 1) are required.");
        }

        String roomCode = generateUniqueRoomCode(request.getId(), roomName);
        RoomStatus status = parseRoomStatus(request.getStatus());

        Room room = Room.builder()
            .roomCode(roomCode)
            .roomName(roomName)
            .building(request.getBuilding() != null ? request.getBuilding().trim() : "Examination Block")
            .rows(rows)
            .columns(cols)
            .capacity(rows * cols)
            .status(status)
            .build();
        room = roomRepository.save(room);

        List<Seat> seats = buildSeatsForRoom(room);
        seatRepository.saveAll(seats);
        room.setSeats(seats);
        return toResponse(room);
    }

    @Transactional
    public RoomResponse updateRoom(String idOrCode, RoomRequest request) {
        Room room = findRoomEntity(idOrCode);
        String newName = request.resolveRoomName();
        if (!newName.isBlank() && !newName.equalsIgnoreCase(room.getRoomName())) {
            if (roomRepository.existsByRoomNameIgnoreCase(newName)) {
                throw new DuplicateResourceException("Room already exists with name: " + newName);
            }
            room.setRoomName(newName);
        }
        if (request.getBuilding() != null) {
            room.setBuilding(request.getBuilding().trim());
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            room.setStatus(parseRoomStatus(request.getStatus()));
        }

        Integer newRows = request.getRows() != null ? request.getRows() : room.getRows();
        Integer newCols = request.resolveColumns() != null ? request.resolveColumns() : room.getColumns();
        boolean dimensionsChanged = !newRows.equals(room.getRows()) || !newCols.equals(room.getColumns());

        if (dimensionsChanged) {
            room.setRows(newRows);
            room.setColumns(newCols);
            room.setCapacity(newRows * newCols);
            room.getSeats().clear();
            roomRepository.saveAndFlush(room);
            List<Seat> newSeats = buildSeatsForRoom(room);
            room.getSeats().addAll(newSeats);
        } else if (!newName.isBlank()) {
            // Keep seat numbers in sync with updated room name prefix
            List<Seat> existingSeats = seatRepository.findByRoomIdOrderByRowNumberAscColumnNumberAsc(room.getId());
            for (Seat s : existingSeats) {
                s.setSeatNumber(formatSeatNumber(room.getRoomName(), s.getRowNumber(), s.getColumnNumber()));
            }
        }

        room = roomRepository.save(room);
        return toResponse(room);
    }

    @Transactional
    public SeatDto updateSeatStatus(String roomIdOrCode, String seatNumber, String statusRaw) {
        Room room = findRoomEntity(roomIdOrCode);
        Seat seat = seatRepository.findByRoomIdAndSeatNumberIgnoreCase(room.getId(), seatNumber.trim())
            .orElseThrow(() -> new ResourceNotFoundException(
                "Seat " + seatNumber + " not found in room " + room.getRoomName()
            ));

        SeatStatus nextStatus;
        try {
            nextStatus = SeatStatus.valueOf(statusRaw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid seat status: " + statusRaw + ". Expected AVAILABLE, BROKEN, or BLOCKED.");
        }
        seat.setStatus(nextStatus);
        seat = seatRepository.save(seat);
        return SeatDto.builder()
            .id(seat.getId())
            .seatId(seat.getSeatNumber())
            .seatNumber(seat.getSeatNumber())
            .row(seat.getRowNumber())
            .column(seat.getColumnNumber())
            .status(seat.getStatus().name())
            .build();
    }

    @Transactional
    public void deleteRoom(String idOrCode) {
        Room room = findRoomEntity(idOrCode);
        roomRepository.delete(room);
    }

    public Room findRoomEntity(String idOrCode) {
        String trimmed = idOrCode == null ? "" : idOrCode.trim();
        try {
            Long numericId = Long.parseLong(trimmed);
            return roomRepository.findById(numericId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found with id: " + numericId));
        } catch (NumberFormatException ex) {
            return roomRepository.findByRoomCodeIgnoreCase(trimmed)
                .or(() -> roomRepository.findByRoomNameIgnoreCase(trimmed))
                .orElseThrow(() -> new ResourceNotFoundException("Room not found: " + idOrCode));
        }
    }

    public List<Seat> buildSeatsForRoom(Room room) {
        List<Seat> seats = new ArrayList<>(room.getRows() * room.getColumns());
        for (int r = 1; r <= room.getRows(); r++) {
            for (int c = 1; c <= room.getColumns(); c++) {
                seats.add(Seat.builder()
                    .room(room)
                    .rowNumber(r)
                    .columnNumber(c)
                    .seatNumber(formatSeatNumber(room.getRoomName(), r, c))
                    .status(SeatStatus.AVAILABLE)
                    .build());
            }
        }
        return seats;
    }

    public static String formatSeatNumber(String roomName, int row, int col) {
        String trimmed = roomName == null ? "R" : roomName.trim();
        String[] parts = trimmed.split("\\s+");
        String code = parts.length > 0 && !parts[parts.length - 1].isEmpty()
            ? parts[parts.length - 1]
            : "R";
        return code + "-" + row + "-" + col;
    }

    public RoomResponse toResponse(Room room) {
        List<Seat> seats = seatRepository.findByRoomIdOrderByRowNumberAscColumnNumberAsc(room.getId());
        List<String> broken = new ArrayList<>();
        List<String> blocked = new ArrayList<>();
        int usableCount = 0;

        for (Seat s : seats) {
            if (s.getStatus() == SeatStatus.BROKEN) {
                broken.add(s.getSeatNumber());
            } else if (s.getStatus() == SeatStatus.BLOCKED) {
                blocked.add(s.getSeatNumber());
            } else {
                usableCount++;
            }
        }

        int availableSeats = room.getStatus() == RoomStatus.AVAILABLE ? usableCount : 0;
        String displayStatus = room.getStatus() == RoomStatus.AVAILABLE ? "Available" : "Unavailable";

        return RoomResponse.builder()
            .id(room.getRoomCode())
            .numericId(room.getId())
            .name(room.getRoomName())
            .roomName(room.getRoomName())
            .building(room.getBuilding())
            .rows(room.getRows())
            .cols(room.getColumns())
            .columns(room.getColumns())
            .totalSeats(room.getCapacity())
            .capacity(room.getCapacity())
            .availableSeats(availableSeats)
            .status(displayStatus)
            .brokenSeats(broken)
            .blockedSeats(blocked)
            .build();
    }

    private RoomStatus parseRoomStatus(String statusRaw) {
        if (statusRaw == null || statusRaw.isBlank()) {
            return RoomStatus.AVAILABLE;
        }
        try {
            return RoomStatus.valueOf(statusRaw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid room status: " + statusRaw + ". Expected AVAILABLE or UNAVAILABLE.");
        }
    }

    private String generateUniqueRoomCode(String requestedId, String roomName) {
        String base = (requestedId != null && !requestedId.isBlank())
            ? requestedId.trim().toLowerCase(Locale.ROOT)
            : roomName.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
        if (base.isBlank()) {
            base = "room";
        }
        String candidate = base;
        int suffix = 1;
        while (roomRepository.existsByRoomCodeIgnoreCase(candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }
}
