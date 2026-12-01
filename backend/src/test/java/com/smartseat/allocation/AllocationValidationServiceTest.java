package com.smartseat.allocation;

import com.smartseat.dto.allocation.ValidationReportDto;
import com.smartseat.entity.*;
import com.smartseat.repository.AllocationRepository;
import com.smartseat.repository.ExamRepository;
import com.smartseat.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AllocationValidationServiceTest {

    @Mock
    private AllocationRepository allocationRepository;
    @Mock
    private ExamRepository examRepository;
    @Mock
    private StudentRepository studentRepository;

    private AllocationValidationService validationService;

    @BeforeEach
    void setUp() {
        validationService = new AllocationValidationService(
            allocationRepository, examRepository, studentRepository
        );
    }

    @Test
    void detectsSameBranchAdjacencyAndBrokenSeatViolations() {
        Room room = Room.builder().id(1L).roomCode("room-a").roomName("Hall A").rows(2).columns(2).capacity(4).status(RoomStatus.AVAILABLE).build();
        Seat s11 = Seat.builder().id(1L).room(room).rowNumber(1).columnNumber(1).seatNumber("A-1-1").status(SeatStatus.AVAILABLE).build();
        Seat s12 = Seat.builder().id(2L).room(room).rowNumber(1).columnNumber(2).seatNumber("A-1-2").status(SeatStatus.BROKEN).build();

        Student st1 = Student.builder().id(1L).rollNumber("2400080001").fullName("Stu 1").branch("CSE").build();
        Student st2 = Student.builder().id(2L).rollNumber("2400080002").fullName("Stu 2").branch("CSE").build();

        Exam exam = Exam.builder()
            .id(1L).subjectCode("DS-01").subjectName("Data Structures").branch("CSE")
            .examDate(LocalDate.of(2026, 12, 1)).startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(12, 0))
            .session(ExamSession.MORNING).status(ExamStatus.ALLOCATION_GENERATED)
            .build();

        when(studentRepository.findByBranchIgnoreCaseOrderByRollNumberAsc("CSE")).thenReturn(List.of(st1, st2));
        when(allocationRepository.findBySlotWithDetails(exam.getExamDate(), exam.getSession()))
            .thenReturn(List.of(
                Allocation.builder().id(1L).exam(exam).student(st1).seat(s11).build(),
                Allocation.builder().id(2L).exam(exam).student(st2).seat(s12).build()
            ));

        ValidationReportDto report = validationService.validateSlot(List.of(exam));

        assertFalse(report.isValid());
        assertEquals(1, report.getAdjacencyViolations());
        assertEquals(1, report.getUnavailableSeatViolations());
        assertFalse(report.getErrorMessages().isEmpty());
    }

    @Test
    void validCheckerboardPassesAllChecks() {
        Room room = Room.builder().id(1L).roomCode("room-a").roomName("Hall A").rows(2).columns(2).capacity(4).status(RoomStatus.AVAILABLE).build();
        Seat s11 = Seat.builder().id(1L).room(room).rowNumber(1).columnNumber(1).seatNumber("A-1-1").status(SeatStatus.AVAILABLE).build();
        Seat s12 = Seat.builder().id(2L).room(room).rowNumber(1).columnNumber(2).seatNumber("A-1-2").status(SeatStatus.AVAILABLE).build();

        Student cse = Student.builder().id(1L).rollNumber("2400080001").fullName("CSE Stu").branch("CSE").build();
        Student ece = Student.builder().id(2L).rollNumber("2400090001").fullName("ECE Stu").branch("ECE").build();

        Exam eCse = Exam.builder()
            .id(1L).subjectCode("DS-01").subjectName("DS").branch("CSE")
            .examDate(LocalDate.of(2026, 12, 1)).startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(12, 0))
            .session(ExamSession.MORNING).status(ExamStatus.ALLOCATION_GENERATED).build();
        Exam eEce = Exam.builder()
            .id(2L).subjectCode("EC-01").subjectName("Signals").branch("ECE")
            .examDate(LocalDate.of(2026, 12, 1)).startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(12, 0))
            .session(ExamSession.MORNING).status(ExamStatus.ALLOCATION_GENERATED).build();

        when(studentRepository.findByBranchIgnoreCaseOrderByRollNumberAsc("CSE")).thenReturn(List.of(cse));
        when(studentRepository.findByBranchIgnoreCaseOrderByRollNumberAsc("ECE")).thenReturn(List.of(ece));
        when(allocationRepository.findBySlotWithDetails(eCse.getExamDate(), eCse.getSession()))
            .thenReturn(List.of(
                Allocation.builder().id(1L).exam(eCse).student(cse).seat(s11).build(),
                Allocation.builder().id(2L).exam(eEce).student(ece).seat(s12).build()
            ));

        ValidationReportDto report = validationService.validateSlot(List.of(eCse, eEce));

        assertTrue(report.isValid());
        assertEquals(0, report.getAdjacencyViolations());
        assertEquals(0, report.getDuplicateSeats());
        assertEquals(0, report.getUnallocatedStudents());
        assertEquals(0, report.getUnavailableSeatViolations());
    }
}
