package com.smartseat.repository;

import com.smartseat.entity.Room;
import com.smartseat.entity.RoomStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {
    Optional<Room> findByRoomCodeIgnoreCase(String roomCode);
    Optional<Room> findByRoomNameIgnoreCase(String roomName);
    boolean existsByRoomNameIgnoreCase(String roomName);
    boolean existsByRoomCodeIgnoreCase(String roomCode);
    List<Room> findByStatusOrderByIdAsc(RoomStatus status);
    List<Room> findAllByOrderByIdAsc();
}
