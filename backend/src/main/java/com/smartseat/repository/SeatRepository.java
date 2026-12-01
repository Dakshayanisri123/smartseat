package com.smartseat.repository;

import com.smartseat.entity.Seat;
import com.smartseat.entity.SeatStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SeatRepository extends JpaRepository<Seat, Long> {
    List<Seat> findByRoomIdOrderByRowNumberAscColumnNumberAsc(Long roomId);
    Optional<Seat> findByRoomIdAndSeatNumberIgnoreCase(Long roomId, String seatNumber);
    long countByStatus(SeatStatus status);
    long countByRoomIdAndStatus(Long roomId, SeatStatus status);
    void deleteByRoomId(Long roomId);
}
