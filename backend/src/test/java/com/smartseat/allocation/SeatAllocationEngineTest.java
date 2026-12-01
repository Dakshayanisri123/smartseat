package com.smartseat.allocation;

import com.smartseat.entity.*;
import com.smartseat.exception.InsufficientCapacityException;
import com.smartseat.exception.InvalidAllocationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SeatAllocationEngineTest {

    private SeatAllocationEngine engine;

    @BeforeEach
    void setUp() {
        engine = new SeatAllocationEngine();
    }

    @Test
    void checkerboardAllocationPreventsSameBranchAdjacencyAndExcludesBrokenSeats() {
        Room room = buildRoom(1L, "Hall A", 4, 4, RoomStatus.AVAILABLE);
        List<Seat> seats = buildSeats(room);
        // Mark A-1-1 as BROKEN and A-1-2 as BLOCKED
        seats.get(0).setStatus(SeatStatus.BROKEN);
        seats.get(1).setStatus(SeatStatus.BLOCKED);

        Exam cseExam = buildExam(1L, "DS-01", "Data Structures", "CSE");
        Exam eceExam = buildExam(2L, "EC-01", "Signals", "ECE");

        List<Student> cse = buildStudents("CSE", 7, 2400080001L);
        List<Student> ece = buildStudents("ECE", 7, 2400090001L);

        SeatAllocationEngine.EngineResult result = engine.allocate(
            List.of(
                new SeatAllocationEngine.ExamCohort(cseExam, cse),
                new SeatAllocationEngine.ExamCohort(eceExam, ece)
            ),
            List.of(new SeatAllocationEngine.RoomSeats(room, seats))
        );

        assertEquals("Checkerboard (2-Branch)", result.strategy());
        assertEquals(14, result.assignments().size());

        Map<String, String> grid = new HashMap<>();
        for (SeatAllocationEngine.PlannedSeatAssignment a : result.assignments()) {
            assertNotEquals(SeatStatus.BROKEN, a.seat().getStatus());
            assertNotEquals(SeatStatus.BLOCKED, a.seat().getStatus());
            grid.put(a.seat().getRowNumber() + "-" + a.seat().getColumnNumber(), a.student().getBranch());
        }

        // Verify zero horizontal or vertical same-branch neighbors
        for (int r = 1; r <= 4; r++) {
            for (int c = 1; c <= 4; c++) {
                String curr = grid.get(r + "-" + c);
                if (curr == null) continue;
                String right = grid.get(r + "-" + (c + 1));
                String bottom = grid.get((r + 1) + "-" + c);
                if (right != null) assertNotEquals(curr, right);
                if (bottom != null) assertNotEquals(curr, bottom);
            }
        }
    }

    @Test
    void multiBranchGraphColoringRespectsFourDirectionAdjacency() {
        Room room = buildRoom(1L, "Hall E", 5, 6, RoomStatus.AVAILABLE);
        List<Seat> seats = buildSeats(room);

        Exam cseExam = buildExam(1L, "CS-01", "OS", "CSE");
        Exam eceExam = buildExam(2L, "EC-01", "DSP", "ECE");
        Exam meExam = buildExam(3L, "ME-01", "Thermo", "ME");

        List<Student> cse = buildStudents("CSE", 10, 2400080001L);
        List<Student> ece = buildStudents("ECE", 8, 2400090001L);
        List<Student> me = buildStudents("ME", 8, 2400100001L);

        SeatAllocationEngine.EngineResult result = engine.allocate(
            List.of(
                new SeatAllocationEngine.ExamCohort(cseExam, cse),
                new SeatAllocationEngine.ExamCohort(eceExam, ece),
                new SeatAllocationEngine.ExamCohort(meExam, me)
            ),
            List.of(new SeatAllocationEngine.RoomSeats(room, seats))
        );

        assertEquals(26, result.assignments().size());
        Map<String, String> grid = new HashMap<>();
        for (SeatAllocationEngine.PlannedSeatAssignment a : result.assignments()) {
            grid.put(a.seat().getRowNumber() + "-" + a.seat().getColumnNumber(), a.student().getBranch());
        }
        for (int r = 1; r <= 5; r++) {
            for (int c = 1; c <= 6; c++) {
                String curr = grid.get(r + "-" + c);
                if (curr == null) continue;
                String right = grid.get(r + "-" + (c + 1));
                String bottom = grid.get((r + 1) + "-" + c);
                if (right != null) assertNotEquals(curr, right);
                if (bottom != null) assertNotEquals(curr, bottom);
            }
        }
    }

    @Test
    void insufficientCapacityThrowsWithoutPartialAllocation() {
        Room unavailable = buildRoom(1L, "Hall A", 10, 10, RoomStatus.UNAVAILABLE);
        Room smallRoom = buildRoom(2L, "Room C", 2, 2, RoomStatus.AVAILABLE);

        Exam cseExam = buildExam(1L, "DS-01", "Data Structures", "CSE");
        List<Student> students = buildStudents("CSE", 10, 2400080001L);

        InsufficientCapacityException ex = assertThrows(
            InsufficientCapacityException.class,
            () -> engine.allocate(
                List.of(new SeatAllocationEngine.ExamCohort(cseExam, students)),
                List.of(
                    new SeatAllocationEngine.RoomSeats(unavailable, buildSeats(unavailable)),
                    new SeatAllocationEngine.RoomSeats(smallRoom, buildSeats(smallRoom))
                )
            )
        );
        assertEquals(10, ex.getRequiredSeats());
        assertEquals(4, ex.getAvailableSeats());
    }

    @Test
    void duplicateStudentAcrossSlotCohortsThrowsInvalidAllocation() {
        Room room = buildRoom(1L, "Hall A", 4, 4, RoomStatus.AVAILABLE);
        Student shared = Student.builder().id(99L).rollNumber("2400080999").fullName("Test").branch("CSE").build();
        Exam e1 = buildExam(1L, "DS-01", "DS", "CSE");
        Exam e2 = buildExam(2L, "EC-01", "Signals", "ECE");

        assertThrows(
            InvalidAllocationException.class,
            () -> engine.allocate(
                List.of(
                    new SeatAllocationEngine.ExamCohort(e1, List.of(shared)),
                    new SeatAllocationEngine.ExamCohort(e2, List.of(shared))
                ),
                List.of(new SeatAllocationEngine.RoomSeats(room, buildSeats(room)))
            )
        );
    }

    private Room buildRoom(Long id, String name, int rows, int cols, RoomStatus status) {
        return Room.builder()
            .id(id).roomCode("room-" + id).roomName(name)
            .rows(rows).columns(cols).capacity(rows * cols).status(status)
            .build();
    }

    private List<Seat> buildSeats(Room room) {
        List<Seat> list = new ArrayList<>();
        long id = 1L;
        for (int r = 1; r <= room.getRows(); r++) {
            for (int c = 1; c <= room.getColumns(); c++) {
                list.add(Seat.builder()
                    .id(room.getId() * 1000 + id++)
                    .room(room).rowNumber(r).columnNumber(c)
                    .seatNumber(room.getRoomName() + "-" + r + "-" + c)
                    .status(SeatStatus.AVAILABLE)
                    .build());
            }
        }
        return list;
    }

    private Exam buildExam(Long id, String code, String subject, String branch) {
        return Exam.builder()
            .id(id).subjectCode(code).subjectName(subject).branch(branch)
            .examDate(LocalDate.of(2026, 12, 1))
            .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(12, 0))
            .session(ExamSession.MORNING).status(ExamStatus.SCHEDULED)
            .build();
    }

    private List<Student> buildStudents(String branch, int count, long startRoll) {
        List<Student> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(Student.builder()
                .id(startRoll + i)
                .rollNumber(String.valueOf(startRoll + i))
                .fullName(branch + " Student " + i)
                .branch(branch)
                .build());
        }
        return list;
    }
}
