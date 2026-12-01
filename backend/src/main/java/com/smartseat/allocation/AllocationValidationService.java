package com.smartseat.allocation;

import com.smartseat.dto.allocation.ValidationReportDto;
import com.smartseat.entity.*;
import com.smartseat.repository.AllocationRepository;
import com.smartseat.repository.ExamRepository;
import com.smartseat.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class AllocationValidationService {

    private final AllocationRepository allocationRepository;
    private final ExamRepository examRepository;
    private final StudentRepository studentRepository;

    @Transactional(readOnly = true)
    public ValidationReportDto validateExam(Long examId) {
        Exam targetExam = examRepository.findById(examId)
            .orElseThrow(() -> new IllegalArgumentException("Exam not found: " + examId));
        List<Exam> slotExams = examRepository.findByExamDateAndSessionOrderByIdAsc(
            targetExam.getExamDate(),
            targetExam.getSession()
        );
        List<Allocation> slotAllocations = allocationRepository.findBySlotWithDetails(
            targetExam.getExamDate(),
            targetExam.getSession()
        );
        return validateInternal(slotExams, slotAllocations);
    }

    @Transactional(readOnly = true)
    public ValidationReportDto validateSlot(List<Exam> slotExams) {
        if (slotExams == null || slotExams.isEmpty()) {
            return ValidationReportDto.builder()
                .valid(false)
                .isValid(false)
                .errorMessages(List.of("No exams found for validation."))
                .violationDetails(List.of("No exams found for validation."))
                .build();
        }
        Exam first = slotExams.get(0);
        List<Allocation> slotAllocations = allocationRepository.findBySlotWithDetails(
            first.getExamDate(),
            first.getSession()
        );
        return validateInternal(slotExams, slotAllocations);
    }

    public ValidationReportDto validateInternal(List<Exam> exams, List<Allocation> allocations) {
        List<Student> expectedStudents = resolveExpectedStudents(exams);
        int totalStudents = expectedStudents.size();
        int totalAllocated = allocations.size();

        Set<Long> seenStudentIds = new HashSet<>();
        Set<Long> seenSeatIds = new HashSet<>();

        int duplicateSeats = 0;
        int duplicateStudents = 0;
        int unavailableSeatViolations = 0;
        int unavailableRoomViolations = 0;
        List<String> errorMessages = new ArrayList<>();

        // roomId -> ("row-col" -> Allocation)
        Map<Long, Map<String, Allocation>> roomGrids = new LinkedHashMap<>();
        Map<Long, Room> roomLookup = new HashMap<>();

        for (Allocation alloc : allocations) {
            Student student = alloc.getStudent();
            Seat seat = alloc.getSeat();
            Room room = seat.getRoom();
            roomLookup.put(room.getId(), room);

            if (!seenStudentIds.add(student.getId())) {
                duplicateStudents++;
                errorMessages.add("Duplicate seat assignment for student " + student.getRollNumber());
            }

            if (!seenSeatIds.add(seat.getId())) {
                duplicateSeats++;
                errorMessages.add("Seat " + seat.getSeatNumber() + " in " + room.getRoomName() + " assigned to multiple students.");
            }

            if (room.getStatus() == RoomStatus.UNAVAILABLE) {
                unavailableRoomViolations++;
                errorMessages.add("Unavailable room used: " + room.getRoomName() + " for seat " + seat.getSeatNumber());
            }

            if (seat.getStatus() == SeatStatus.BROKEN || seat.getStatus() == SeatStatus.BLOCKED) {
                unavailableSeatViolations++;
                errorMessages.add("Unavailable (" + seat.getStatus() + ") seat assigned: " + seat.getSeatNumber() + " in " + room.getRoomName());
            }

            roomGrids.computeIfAbsent(room.getId(), k -> new HashMap<>())
                .put(seat.getRowNumber() + "-" + seat.getColumnNumber(), alloc);
        }

        // Check 4-directional same-branch adjacency inside each room (right & bottom avoids double-counting pairs)
        int adjacencyPairsChecked = 0;
        int adjacencyViolations = 0;
        List<String> violationDetails = new ArrayList<>();

        for (Map.Entry<Long, Map<String, Allocation>> entry : roomGrids.entrySet()) {
            Room room = roomLookup.get(entry.getKey());
            Map<String, Allocation> grid = entry.getValue();
            for (int r = 1; r <= room.getRows(); r++) {
                for (int c = 1; c <= room.getColumns(); c++) {
                    Allocation current = grid.get(r + "-" + c);
                    if (current == null) {
                        continue;
                    }
                    String currentBranch = current.getStudent().getBranch();

                    Allocation right = grid.get(r + "-" + (c + 1));
                    if (right != null) {
                        adjacencyPairsChecked++;
                        if (currentBranch.equalsIgnoreCase(right.getStudent().getBranch())) {
                            adjacencyViolations++;
                            String msg = String.format(
                                "Adjacency violation in %s: %s (%s) & %s (%s)",
                                room.getRoomName(),
                                current.getSeat().getSeatNumber(), current.getStudent().getRollNumber(),
                                right.getSeat().getSeatNumber(), right.getStudent().getRollNumber()
                            );
                            violationDetails.add(msg);
                            errorMessages.add(msg);
                        }
                    }

                    Allocation bottom = grid.get((r + 1) + "-" + c);
                    if (bottom != null) {
                        adjacencyPairsChecked++;
                        if (currentBranch.equalsIgnoreCase(bottom.getStudent().getBranch())) {
                            adjacencyViolations++;
                            String msg = String.format(
                                "Adjacency violation in %s: %s (%s) & %s (%s)",
                                room.getRoomName(),
                                current.getSeat().getSeatNumber(), current.getStudent().getRollNumber(),
                                bottom.getSeat().getSeatNumber(), bottom.getStudent().getRollNumber()
                            );
                            violationDetails.add(msg);
                            errorMessages.add(msg);
                        }
                    }
                }
            }
        }

        int unallocatedCount = 0;
        for (Student expected : expectedStudents) {
            if (!seenStudentIds.contains(expected.getId())) {
                unallocatedCount++;
            }
        }
        if (unallocatedCount > 0) {
            errorMessages.add(unallocatedCount + " required student(s) do not have an assigned seat.");
        }
        if (totalAllocated != totalStudents) {
            errorMessages.add("Allocation count (" + totalAllocated + ") does not match required students (" + totalStudents + ").");
        }
        if (totalAllocated == 0) {
            errorMessages.add("No allocations exist for this exam slot.");
        }

        int totalDuplicateCount = duplicateSeats + duplicateStudents;
        boolean valid = totalAllocated > 0
            && totalAllocated == totalStudents
            && unallocatedCount == 0
            && totalDuplicateCount == 0
            && adjacencyViolations == 0
            && unavailableSeatViolations == 0
            && unavailableRoomViolations == 0;

        return ValidationReportDto.builder()
            .valid(valid)
            .isValid(valid)
            .totalStudents(totalStudents)
            .totalAllocated(totalAllocated)
            .unallocatedStudents(unallocatedCount)
            .unassignedStudents(unallocatedCount)
            .duplicateSeats(totalDuplicateCount)
            .duplicateSeatAssignments(totalDuplicateCount)
            .adjacencyViolations(adjacencyViolations)
            .constraintViolations(adjacencyViolations)
            .adjacencyPairsChecked(adjacencyPairsChecked)
            .unavailableSeatViolations(unavailableSeatViolations)
            .brokenSeatsUsed(unavailableSeatViolations)
            .unavailableRoomViolations(unavailableRoomViolations)
            .errorMessages(errorMessages)
            .violationDetails(violationDetails)
            .build();
    }

    public List<Student> resolveExpectedStudents(List<Exam> exams) {
        List<Student> result = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Exam exam : exams) {
            List<Student> cohort = resolveStudentsForExam(exam);
            for (Student s : cohort) {
                if (seen.add(s.getId())) {
                    result.add(s);
                }
            }
        }
        return result;
    }

    public List<Student> resolveStudentsForExam(Exam exam) {
        if (exam.getAssignedRollNumbers() != null && !exam.getAssignedRollNumbers().isEmpty()) {
            return studentRepository.findByRollNumberInOrderByRollNumberAsc(exam.getAssignedRollNumbers());
        }
        return studentRepository.findByBranchIgnoreCaseOrderByRollNumberAsc(exam.getBranch());
    }
}
