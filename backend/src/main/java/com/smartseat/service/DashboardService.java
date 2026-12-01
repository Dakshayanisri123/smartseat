package com.smartseat.service;

import com.smartseat.dto.allocation.AllocationAssignmentDto;
import com.smartseat.dto.dashboard.StudentDashboardResponse;
import com.smartseat.dto.dashboard.TeacherDashboardResponse;
import com.smartseat.dto.exam.ExamResponse;
import com.smartseat.dto.student.StudentResponse;
import com.smartseat.entity.*;
import com.smartseat.exception.ResourceNotFoundException;
import com.smartseat.repository.*;
import com.smartseat.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final StudentRepository studentRepository;
    private final RoomRepository roomRepository;
    private final SeatRepository seatRepository;
    private final ExamRepository examRepository;
    private final AllocationRepository allocationRepository;
    private final StudentService studentService;
    private final ExamService examService;
    private final AllocationService allocationService;

    @Transactional(readOnly = true)
    public StudentDashboardResponse getStudentDashboard(UserPrincipal principal) {
        Student student = resolveAuthenticatedStudent(principal);
        StudentResponse profile = studentService.toResponse(student);

        List<ExamResponse> upcomingExams = examRepository
            .findByBranchIgnoreCaseOrderByExamDateAscStartTimeAsc(student.getBranch())
            .stream()
            .map(examService::toResponse)
            .toList();

        List<Allocation> published = allocationRepository
            .findPublishedByStudentRollNumberWithDetails(student.getRollNumber());
        List<AllocationAssignmentDto> allocationDtos = published.stream()
            .map(allocationService::toAssignmentDto)
            .toList();

        List<StudentDashboardResponse.HallTicketDto> hallTickets = published.stream()
            .map(a -> toHallTicket(student, a))
            .toList();

        return StudentDashboardResponse.builder()
            .profile(profile)
            .upcomingExams(upcomingExams)
            .publishedAllocations(allocationDtos)
            .hallTickets(hallTickets)
            .build();
    }

    @Transactional(readOnly = true)
    public StudentDashboardResponse.HallTicketDto getHallTicket(UserPrincipal principal, String examIdOrCode) {
        Student student = resolveAuthenticatedStudent(principal);
        Exam exam = examService.findExamEntity(examIdOrCode);

        Allocation alloc = allocationRepository.findPublishedByStudentRollNumberWithDetails(student.getRollNumber())
            .stream()
            .filter(a -> a.getExam().getId().equals(exam.getId()))
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException(
                "Published seat allocation not found for exam " + exam.getSubjectCode()
            ));

        return toHallTicket(student, alloc);
    }

    @Transactional(readOnly = true)
    public TeacherDashboardResponse getTeacherDashboard() {
        List<Student> students = studentRepository.findAllByOrderByRollNumberAsc();
        List<Room> rooms = roomRepository.findAllByOrderByIdAsc();
        List<Exam> exams = examRepository.findAllByOrderByExamDateAscStartTimeAscIdAsc();
        List<Allocation> allocations = allocationRepository.findAllWithDetails();

        long totalStudents = students.size();
        long totalRooms = rooms.size();
        long totalExams = exams.size();
        long unavailableRooms = rooms.stream().filter(r -> r.getStatus() == RoomStatus.UNAVAILABLE).count();

        long brokenSeats = seatRepository.countByStatus(SeatStatus.BROKEN);
        long blockedSeats = seatRepository.countByStatus(SeatStatus.BLOCKED);
        long availableSeats = 0;
        for (Room room : rooms) {
            if (room.getStatus() == RoomStatus.AVAILABLE) {
                availableSeats += seatRepository.countByRoomIdAndStatus(room.getId(), SeatStatus.AVAILABLE);
            }
        }

        long totalAllocatedStudents = allocationRepository.countDistinctAllocatedStudents();
        long publishedAllocations = exams.stream().filter(e -> e.getStatus() == ExamStatus.PUBLISHED).count();
        long pendingAllocations = exams.stream().filter(e -> e.getStatus() != ExamStatus.PUBLISHED).count();

        Map<String, Long> branchCounts = new LinkedHashMap<>();
        for (Student s : students) {
            branchCounts.merge(s.getBranch(), 1L, Long::sum);
        }
        List<Map<String, Object>> branchDistribution = branchCounts.entrySet().stream()
            .map(e -> Map.<String, Object>of("branch", e.getKey(), "students", e.getValue()))
            .toList();

        // Count occupancy in first published/generated slot for room utilization chart
        Map<String, Long> roomOccupancy = new HashMap<>();
        if (!allocations.isEmpty()) {
            Exam firstSlotExam = allocations.get(0).getExam();
            for (Allocation a : allocations) {
                if (a.getExam().getExamDate().equals(firstSlotExam.getExamDate())
                    && a.getExam().getSession() == firstSlotExam.getSession()) {
                    roomOccupancy.merge(a.getSeat().getRoom().getRoomName(), 1L, Long::sum);
                }
            }
        }

        List<Map<String, Object>> roomUtilization = rooms.stream()
            .map(r -> {
                long cap = r.getStatus() == RoomStatus.AVAILABLE
                    ? seatRepository.countByRoomIdAndStatus(r.getId(), SeatStatus.AVAILABLE)
                    : 0L;
                long occ = roomOccupancy.getOrDefault(r.getRoomName(), 0L);
                long pct = cap > 0 ? Math.round((occ * 100.0) / cap) : 0L;
                return Map.<String, Object>of(
                    "name", r.getRoomName(),
                    "capacity", cap,
                    "occupied", occ,
                    "utilization", pct
                );
            })
            .toList();

        List<Map<String, Object>> examEnrollment = exams.stream()
            .map(e -> {
                int count = e.getStudentCount() != null
                    ? e.getStudentCount()
                    : branchCounts.getOrDefault(e.getBranch(), 0L).intValue();
                return Map.<String, Object>of(
                    "examId", e.getSubjectCode(),
                    "name", e.getSubjectName(),
                    "branch", e.getBranch(),
                    "students", count
                );
            })
            .toList();

        return TeacherDashboardResponse.builder()
            .totalStudents(totalStudents)
            .totalRooms(totalRooms)
            .totalExams(totalExams)
            .totalAllocatedStudents(totalAllocatedStudents)
            .availableSeats(availableSeats)
            .brokenSeats(brokenSeats)
            .blockedSeats(blockedSeats)
            .pendingAllocations(pendingAllocations)
            .publishedAllocations(publishedAllocations)
            .unavailableRooms(unavailableRooms)
            .branchDistribution(branchDistribution)
            .roomUtilization(roomUtilization)
            .examEnrollment(examEnrollment)
            .build();
    }

    private Student resolveAuthenticatedStudent(UserPrincipal principal) {
        if (principal.getRollNumber() != null && !principal.getRollNumber().isBlank()) {
            return studentRepository.findByRollNumber(principal.getRollNumber())
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
        }
        return studentRepository.findAllByOrderByRollNumberAsc().stream()
            .filter(s -> s.getEmail() != null && s.getEmail().equalsIgnoreCase(principal.getEmail()))
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("Student profile not found for user: " + principal.getEmail()));
    }

    private StudentDashboardResponse.HallTicketDto toHallTicket(Student student, Allocation alloc) {
        Exam exam = alloc.getExam();
        Seat seat = alloc.getSeat();
        Room room = seat.getRoom();
        return StudentDashboardResponse.HallTicketDto.builder()
            .examId(exam.getSubjectCode())
            .subjectName(exam.getSubjectName())
            .branch(student.getBranch())
            .examDate(exam.getDateLabel() != null ? exam.getDateLabel() : exam.getExamDate().toString())
            .examTime(exam.getStartTime() + " - " + exam.getEndTime())
            .roomName(room.getRoomName())
            .building(room.getBuilding())
            .seatNumber(seat.getSeatNumber())
            .row(seat.getRowNumber())
            .column(seat.getColumnNumber())
            .studentName(student.getFullName())
            .rollNumber(student.getRollNumber())
            .status("Published")
            .build();
    }
}
