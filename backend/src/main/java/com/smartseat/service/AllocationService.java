package com.smartseat.service;

import com.smartseat.allocation.AllocationValidationService;
import com.smartseat.allocation.SeatAllocationEngine;
import com.smartseat.dto.allocation.*;
import com.smartseat.dto.exam.ExamRequest;
import com.smartseat.entity.*;
import com.smartseat.exception.ConflictException;
import com.smartseat.exception.InvalidAllocationException;
import com.smartseat.exception.ResourceNotFoundException;
import com.smartseat.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AllocationService {

    private final AllocationRepository allocationRepository;
    private final ExamRepository examRepository;
    private final RoomRepository roomRepository;
    private final SeatRepository seatRepository;
    private final ExamService examService;
    private final RoomService roomService;
    private final SeatAllocationEngine allocationEngine;
    private final AllocationValidationService validationService;

    @Transactional(readOnly = true)
    public Map<String, SlotAllocationDto> getAllocationsBySlot(boolean publishedOnly) {
        List<Allocation> allocations = publishedOnly
            ? allocationRepository.findAllPublishedWithDetails()
            : allocationRepository.findAllWithDetails();

        Map<String, List<Allocation>> grouped = new LinkedHashMap<>();
        for (Allocation alloc : allocations) {
            String slotKey = buildSlotKey(alloc.getExam());
            grouped.computeIfAbsent(slotKey, k -> new ArrayList<>()).add(alloc);
        }

        Map<String, SlotAllocationDto> result = new LinkedHashMap<>();
        for (Map.Entry<String, List<Allocation>> entry : grouped.entrySet()) {
            List<Allocation> list = entry.getValue();
            Exam firstExam = list.get(0).getExam();
            boolean allPublished = list.stream().allMatch(Allocation::isPublished);
            String strategy = list.get(0).getStrategy() != null
                ? list.get(0).getStrategy()
                : "Checkerboard (2-Branch)";

            List<String> roomIds = list.stream()
                .map(a -> a.getSeat().getRoom().getRoomCode())
                .distinct()
                .toList();

            List<AllocationAssignmentDto> dtos = list.stream()
                .map(this::toAssignmentDto)
                .toList();

            result.put(entry.getKey(), SlotAllocationDto.builder()
                .slotKey(entry.getKey())
                .date(firstExam.getDateLabel() != null ? firstExam.getDateLabel() : firstExam.getExamDate().toString())
                .timeSlot(formatTimeSlot(firstExam.getSession()))
                .status(allPublished ? "Published" : "Draft")
                .strategy(strategy)
                .selectedRoomIds(roomIds)
                .assignments(dtos)
                .unallocatedStudents(List.of())
                .build());
        }
        return result;
    }

    @Transactional
    public AllocationReportDto generateForExam(String examIdOrCode, AllocationGenerateRequest request) {
        Exam targetExam = examService.findExamEntity(examIdOrCode);
        List<Exam> slotExams = examRepository.findByExamDateAndSessionOrderByIdAsc(
            targetExam.getExamDate(),
            targetExam.getSession()
        );
        if (slotExams.isEmpty()) {
            slotExams = List.of(targetExam);
        }
        List<String> roomIds = request != null ? request.getRoomIds() : null;
        boolean force = request != null && Boolean.TRUE.equals(request.getForceReplacePublished());
        return generateInternal(slotExams, roomIds, force);
    }

    @Transactional
    public AllocationReportDto generateForSlot(AllocationGenerateRequest request) {
        List<Exam> slotExams = new ArrayList<>();
        if (request.getExams() != null && !request.getExams().isEmpty()) {
            for (ExamRequest er : request.getExams()) {
                String code = er.resolveSubjectCode();
                if (!code.isBlank()) {
                    slotExams.add(examService.findExamEntity(code));
                }
            }
        } else if (request.getExamIds() != null && !request.getExamIds().isEmpty()) {
            for (String id : request.getExamIds()) {
                slotExams.add(examService.findExamEntity(id));
            }
        } else if (request.getSlotKey() != null && !request.getSlotKey().isBlank()) {
            slotExams.addAll(findExamsBySlotKey(request.getSlotKey()));
        }

        if (slotExams.isEmpty()) {
            throw new ResourceNotFoundException("No exams found for allocation generation.");
        }

        boolean force = Boolean.TRUE.equals(request.getForceReplacePublished());
        return generateInternal(slotExams, request.getRoomIds(), force);
    }

    private AllocationReportDto generateInternal(
        List<Exam> slotExams,
        List<String> requestedRoomIds,
        boolean forceReplacePublished
    ) {
        List<Long> examIds = slotExams.stream().map(Exam::getId).toList();
        for (Exam ex : slotExams) {
            if (allocationRepository.existsByExamIdAndPublishedTrue(ex.getId()) && !forceReplacePublished) {
                throw new ConflictException(
                    "Exam '" + ex.getSubjectName() + "' (" + ex.getSubjectCode()
                        + ") already has a PUBLISHED allocation. Published allocations cannot be modified without explicit authorization."
                );
            }
        }

        // Safely replace previous unpublished allocations before generating new ones
        allocationRepository.deleteByExamIdIn(examIds);
        allocationRepository.flush();

        List<Room> candidateRooms = resolveRooms(requestedRoomIds);
        if (candidateRooms.isEmpty()) {
            throw new InvalidAllocationException("No available rooms selected for allocation.");
        }

        List<SeatAllocationEngine.ExamCohort> cohorts = new ArrayList<>();
        for (Exam exam : slotExams) {
            List<Student> students = validationService.resolveStudentsForExam(exam);
            cohorts.add(new SeatAllocationEngine.ExamCohort(exam, students));
        }

        List<SeatAllocationEngine.RoomSeats> roomSeatsList = new ArrayList<>();
        for (Room room : candidateRooms) {
            List<Seat> seats = seatRepository.findByRoomIdOrderByRowNumberAscColumnNumberAsc(room.getId());
            roomSeatsList.add(new SeatAllocationEngine.RoomSeats(room, seats));
        }

        SeatAllocationEngine.EngineResult engineResult = allocationEngine.allocate(cohorts, roomSeatsList);

        List<Allocation> toSave = new ArrayList<>(engineResult.assignments().size());
        for (SeatAllocationEngine.PlannedSeatAssignment planned : engineResult.assignments()) {
            toSave.add(Allocation.builder()
                .exam(planned.exam())
                .student(planned.student())
                .seat(planned.seat())
                .published(false)
                .strategy(engineResult.strategy())
                .build());
        }
        List<Allocation> saved = allocationRepository.saveAll(toSave);
        allocationRepository.flush();

        for (Exam exam : slotExams) {
            exam.setStatus(ExamStatus.ALLOCATION_GENERATED);
        }
        examRepository.saveAll(slotExams);

        ValidationReportDto validation = validationService.validateSlot(slotExams);
        if (!validation.isValid()) {
            throw new InvalidAllocationException(
                "Generated allocation failed validation: " + String.join("; ", validation.getErrorMessages())
            );
        }

        List<AllocationAssignmentDto> dtos = saved.stream()
            .map(this::toAssignmentDto)
            .toList();

        String slotKey = buildSlotKey(slotExams.get(0));
        return AllocationReportDto.builder()
            .success(true)
            .slotKey(slotKey)
            .strategy(engineResult.strategy())
            .totalStudents(validation.getTotalStudents())
            .allocatedCount(dtos.size())
            .seatsUsed(dtos.size())
            .unallocatedCount(0)
            .availableSeats(engineResult.availableSeats())
            .status("Draft")
            .message("Allocation generated and validated successfully.")
            .assignments(dtos)
            .unallocatedStudents(List.of())
            .validation(validation)
            .build();
    }

    @Transactional(readOnly = true)
    public List<AllocationAssignmentDto> getAllocationsForExam(String examIdOrCode, boolean publishedOnly) {
        Exam exam = examService.findExamEntity(examIdOrCode);
        return allocationRepository.findByExamIdWithDetails(exam.getId()).stream()
            .filter(a -> !publishedOnly || a.isPublished())
            .map(this::toAssignmentDto)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<AllocationAssignmentDto> getAllocationsForStudent(String rollNumber, boolean publishedOnly) {
        List<Allocation> list = publishedOnly
            ? allocationRepository.findPublishedByStudentRollNumberWithDetails(rollNumber.trim())
            : allocationRepository.findByStudentRollNumberWithDetails(rollNumber.trim());
        return list.stream().map(this::toAssignmentDto).toList();
    }

    @Transactional(readOnly = true)
    public RoomSeatingChartResponse getRoomSeatingChart(
        String roomIdOrCode,
        String examIdOrCode,
        boolean publishedOnly
    ) {
        Room room = roomService.findRoomEntity(roomIdOrCode);
        Exam exam = examService.findExamEntity(examIdOrCode);

        List<Seat> seats = seatRepository.findByRoomIdOrderByRowNumberAscColumnNumberAsc(room.getId());
        List<Allocation> slotAllocations = allocationRepository.findByRoomIdAndSlotWithDetails(
            room.getId(),
            exam.getExamDate(),
            exam.getSession()
        );

        Map<Long, Allocation> bySeatId = new HashMap<>();
        for (Allocation alloc : slotAllocations) {
            if (!publishedOnly || alloc.isPublished()) {
                bySeatId.put(alloc.getSeat().getId(), alloc);
            }
        }

        List<RoomSeatingChartResponse.ChartSeatDto> chartSeats = seats.stream()
            .map(seat -> {
                Allocation alloc = bySeatId.get(seat.getId());
                if (seat.getStatus() == SeatStatus.BROKEN || seat.getStatus() == SeatStatus.BLOCKED) {
                    return RoomSeatingChartResponse.ChartSeatDto.builder()
                        .row(seat.getRowNumber())
                        .column(seat.getColumnNumber())
                        .seatNumber(seat.getSeatNumber())
                        .status(seat.getStatus().name())
                        .build();
                }
                if (alloc != null) {
                    return RoomSeatingChartResponse.ChartSeatDto.builder()
                        .row(seat.getRowNumber())
                        .column(seat.getColumnNumber())
                        .seatNumber(seat.getSeatNumber())
                        .rollNumber(alloc.getStudent().getRollNumber())
                        .studentName(alloc.getStudent().getFullName())
                        .branch(alloc.getStudent().getBranch())
                        .subject(alloc.getExam().getSubjectName())
                        .status("ALLOCATED")
                        .build();
                }
                return RoomSeatingChartResponse.ChartSeatDto.builder()
                    .row(seat.getRowNumber())
                    .column(seat.getColumnNumber())
                    .seatNumber(seat.getSeatNumber())
                    .status("AVAILABLE")
                    .build();
            })
            .toList();

        return RoomSeatingChartResponse.builder()
            .roomId(room.getRoomCode())
            .roomName(room.getRoomName())
            .building(room.getBuilding())
            .rows(room.getRows())
            .columns(room.getColumns())
            .capacity(room.getCapacity())
            .seats(chartSeats)
            .build();
    }

    @Transactional(readOnly = true)
    public ValidationReportDto validateExam(String examIdOrCode) {
        Exam exam = examService.findExamEntity(examIdOrCode);
        return validationService.validateExam(exam.getId());
    }

    @Transactional(readOnly = true)
    public ValidationReportDto validateSlot(String slotKey) {
        List<Exam> slotExams = findExamsBySlotKey(slotKey);
        return validationService.validateSlot(slotExams);
    }

    @Transactional
    public AllocationReportDto publishExam(String examIdOrCode) {
        Exam exam = examService.findExamEntity(examIdOrCode);
        List<Exam> slotExams = examRepository.findByExamDateAndSessionOrderByIdAsc(
            exam.getExamDate(),
            exam.getSession()
        );
        return publishExamsInternal(slotExams.isEmpty() ? List.of(exam) : slotExams);
    }

    @Transactional
    public AllocationReportDto publishSlot(String slotKey) {
        List<Exam> slotExams = findExamsBySlotKey(slotKey);
        if (slotExams.isEmpty()) {
            throw new ResourceNotFoundException("No exams found for slot: " + slotKey);
        }
        return publishExamsInternal(slotExams);
    }

    private AllocationReportDto publishExamsInternal(List<Exam> slotExams) {
        ValidationReportDto validation = validationService.validateSlot(slotExams);
        if (!validation.isValid()) {
            throw new InvalidAllocationException(
                "Cannot publish allocation because validation failed: "
                    + String.join("; ", validation.getErrorMessages())
            );
        }

        Exam first = slotExams.get(0);
        List<Allocation> allocations = allocationRepository.findBySlotWithDetails(
            first.getExamDate(),
            first.getSession()
        );
        for (Allocation alloc : allocations) {
            alloc.setPublished(true);
        }
        allocationRepository.saveAll(allocations);

        for (Exam ex : slotExams) {
            ex.setStatus(ExamStatus.PUBLISHED);
        }
        examRepository.saveAll(slotExams);

        return AllocationReportDto.builder()
            .success(true)
            .slotKey(buildSlotKey(first))
            .strategy(allocations.isEmpty() ? "" : allocations.get(0).getStrategy())
            .totalStudents(validation.getTotalStudents())
            .allocatedCount(allocations.size())
            .seatsUsed(allocations.size())
            .unallocatedCount(0)
            .status("Published")
            .message("Seating arrangement validated and published successfully.")
            .assignments(allocations.stream().map(this::toAssignmentDto).toList())
            .unallocatedStudents(List.of())
            .validation(validation)
            .build();
    }

    @Transactional
    public void deleteAllocationsForExam(String examIdOrCode, boolean force) {
        Exam exam = examService.findExamEntity(examIdOrCode);
        if (allocationRepository.existsByExamIdAndPublishedTrue(exam.getId()) && !force) {
            throw new ConflictException(
                "Cannot delete published allocations for '" + exam.getSubjectName()
                    + "' without explicit force=true authorization."
            );
        }
        allocationRepository.deleteByExamId(exam.getId());
        exam.setStatus(ExamStatus.SCHEDULED);
        examRepository.save(exam);
    }

    @Transactional
    public ReallocatePreviewResponse reallocateForCancelledRoom(ReallocateRequest request) {
        String roomLookup = (request.getCancelledRoomId() != null && !request.getCancelledRoomId().isBlank())
            ? request.getCancelledRoomId()
            : request.getCancelledRoomName();
        Room cancelledRoom = roomService.findRoomEntity(roomLookup);
        boolean confirm = Boolean.TRUE.equals(request.getConfirm());

        List<Room> remainingRooms = roomRepository.findByStatusOrderByIdAsc(RoomStatus.AVAILABLE).stream()
            .filter(r -> !r.getId().equals(cancelledRoom.getId()))
            .toList();

        List<SeatAllocationEngine.RoomSeats> remainingRoomSeats = new ArrayList<>();
        int remainingCapacity = 0;
        for (Room r : remainingRooms) {
            List<Seat> seats = seatRepository.findByRoomIdOrderByRowNumberAscColumnNumberAsc(r.getId());
            remainingCapacity += (int) seats.stream()
                .filter(s -> s.getStatus() != SeatStatus.BROKEN && s.getStatus() != SeatStatus.BLOCKED)
                .count();
            remainingRoomSeats.add(new SeatAllocationEngine.RoomSeats(r, seats));
        }

        List<Allocation> allAllocations = allocationRepository.findAllWithDetails();
        Map<String, List<Allocation>> affectedBySlot = new LinkedHashMap<>();
        for (Allocation alloc : allAllocations) {
            String slotKey = buildSlotKey(alloc.getExam());
            if (request.getAffectedSlots() != null && !request.getAffectedSlots().isEmpty()
                && !request.getAffectedSlots().contains(slotKey)) {
                continue;
            }
            if (alloc.getSeat().getRoom().getId().equals(cancelledRoom.getId())) {
                affectedBySlot.computeIfAbsent(slotKey, k -> new ArrayList<>()).add(alloc);
            }
        }

        if (confirm) {
            cancelledRoom.setStatus(RoomStatus.UNAVAILABLE);
            roomRepository.save(cancelledRoom);
        }

        int totalDisplaced = 0;
        List<ReallocatePreviewResponse.SlotPreview> previews = new ArrayList<>();

        for (Map.Entry<String, List<Allocation>> entry : affectedBySlot.entrySet()) {
            String slotKey = entry.getKey();
            List<Allocation> displaced = entry.getValue();
            totalDisplaced += displaced.size();

            Exam firstExam = displaced.get(0).getExam();
            List<Exam> slotExams = examRepository.findByExamDateAndSessionOrderByIdAsc(
                firstExam.getExamDate(),
                firstExam.getSession()
            );

            List<SeatAllocationEngine.ExamCohort> cohorts = new ArrayList<>();
            int expectedCount = 0;
            for (Exam ex : slotExams) {
                List<Student> students = validationService.resolveStudentsForExam(ex);
                expectedCount += students.size();
                cohorts.add(new SeatAllocationEngine.ExamCohort(ex, students));
            }

            List<AllocationAssignmentDto> newAssignmentDtos = new ArrayList<>();
            String strategy = "";
            boolean sufficient = true;
            int unallocatedCount = 0;
            ValidationReportDto validation = null;
            List<ReallocatePreviewResponse.ChangedSeatDto> changedSeats = new ArrayList<>();

            try {
                SeatAllocationEngine.EngineResult engineResult = allocationEngine.allocate(cohorts, remainingRoomSeats);
                strategy = engineResult.strategy();

                Map<String, SeatAllocationEngine.PlannedSeatAssignment> byRoll = new HashMap<>();
                for (SeatAllocationEngine.PlannedSeatAssignment p : engineResult.assignments()) {
                    byRoll.put(p.student().getRollNumber(), p);
                    newAssignmentDtos.add(AllocationAssignmentDto.builder()
                        .slotKey(slotKey)
                        .examId(p.exam().getSubjectCode())
                        .numericExamId(p.exam().getId())
                        .subject(p.exam().getSubjectName())
                        .date(p.exam().getDateLabel() != null ? p.exam().getDateLabel() : p.exam().getExamDate().toString())
                        .examDate(p.exam().getExamDate().toString())
                        .time(p.exam().getSession() == ExamSession.MORNING ? "9 AM" : "2 PM")
                        .timeSlot(formatTimeSlot(p.exam().getSession()))
                        .roomId(p.seat().getRoom().getRoomCode())
                        .numericRoomId(p.seat().getRoom().getId())
                        .roomName(p.seat().getRoom().getRoomName())
                        .seatId(p.seat().getSeatNumber())
                        .seatNumber(p.seat().getSeatNumber())
                        .row(p.seat().getRowNumber())
                        .col(p.seat().getColumnNumber())
                        .rollNumber(p.student().getRollNumber())
                        .studentName(p.student().getFullName())
                        .branch(p.student().getBranch())
                        .status("Draft")
                        .build());
                }

                for (Allocation old : displaced) {
                    SeatAllocationEngine.PlannedSeatAssignment next = byRoll.get(old.getStudent().getRollNumber());
                    changedSeats.add(ReallocatePreviewResponse.ChangedSeatDto.builder()
                        .rollNumber(old.getStudent().getRollNumber())
                        .studentName(old.getStudent().getFullName())
                        .branch(old.getStudent().getBranch())
                        .oldRoom(old.getSeat().getRoom().getRoomName())
                        .oldSeat(old.getSeat().getSeatNumber())
                        .newRoom(next != null ? next.seat().getRoom().getRoomName() : null)
                        .newSeat(next != null ? next.seat().getSeatNumber() : null)
                        .build());
                }

                if (confirm) {
                    List<Long> slotExamIds = slotExams.stream().map(Exam::getId).toList();
                    allocationRepository.deleteByExamIdIn(slotExamIds);
                    allocationRepository.flush();
                    List<Allocation> toSave = engineResult.assignments().stream()
                        .map(p -> Allocation.builder()
                            .exam(p.exam())
                            .student(p.student())
                            .seat(p.seat())
                            .published(false)
                            .strategy(engineResult.strategy())
                            .build())
                        .toList();
                    allocationRepository.saveAll(toSave);
                    for (Exam ex : slotExams) {
                        ex.setStatus(ExamStatus.ALLOCATION_GENERATED);
                    }
                    examRepository.saveAll(slotExams);
                    validation = validationService.validateSlot(slotExams);
                }
            } catch (RuntimeException ex) {
                sufficient = false;
                unallocatedCount = Math.max(0, expectedCount - remainingCapacity);
            }

            previews.add(ReallocatePreviewResponse.SlotPreview.builder()
                .slotKey(slotKey)
                .date(firstExam.getDateLabel() != null ? firstExam.getDateLabel() : firstExam.getExamDate().toString())
                .timeSlot(formatTimeSlot(firstExam.getSession()))
                .totalStudents(expectedCount)
                .remainingCapacity(remainingCapacity)
                .sufficientCapacity(sufficient)
                .unallocatedCount(unallocatedCount)
                .strategy(strategy)
                .selectedRoomIds(remainingRooms.stream().map(Room::getRoomCode).toList())
                .newAssignments(newAssignmentDtos)
                .validation(validation)
                .changedSeats(changedSeats)
                .build());
        }

        return ReallocatePreviewResponse.builder()
            .confirmed(confirm)
            .cancelledRoomId(cancelledRoom.getRoomCode())
            .cancelledRoomName(cancelledRoom.getRoomName())
            .displacedCount(totalDisplaced)
            .slotPreviews(previews)
            .build();
    }

    private List<Room> resolveRooms(List<String> requestedRoomIds) {
        if (requestedRoomIds == null || requestedRoomIds.isEmpty()) {
            return roomRepository.findByStatusOrderByIdAsc(RoomStatus.AVAILABLE);
        }
        List<Room> rooms = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (String idOrCode : requestedRoomIds) {
            Room room = roomService.findRoomEntity(idOrCode);
            if (room.getStatus() == RoomStatus.AVAILABLE && seen.add(room.getId())) {
                rooms.add(room);
            }
        }
        return rooms;
    }

    private List<Exam> findExamsBySlotKey(String slotKey) {
        if (slotKey == null || !slotKey.contains("__")) {
            return List.of();
        }
        String[] parts = slotKey.split("__", 2);
        String datePart = parts[0].trim();
        String timePart = parts[1].trim();
        ExamSession session = timePart.toLowerCase(Locale.ROOT).contains("afternoon")
            ? ExamSession.AFTERNOON
            : ExamSession.MORNING;

        List<Exam> byLabel = examRepository.findByDateLabelIgnoreCaseAndSessionOrderByIdAsc(datePart, session);
        if (!byLabel.isEmpty()) {
            return byLabel;
        }
        try {
            LocalDate parsed = LocalDate.parse(datePart);
            return examRepository.findByExamDateAndSessionOrderByIdAsc(parsed, session);
        } catch (Exception ex) {
            return List.of();
        }
    }

    public AllocationAssignmentDto toAssignmentDto(Allocation alloc) {
        Exam exam = alloc.getExam();
        Student student = alloc.getStudent();
        Seat seat = alloc.getSeat();
        Room room = seat.getRoom();

        return AllocationAssignmentDto.builder()
            .id(alloc.getId())
            .slotKey(buildSlotKey(exam))
            .examId(exam.getSubjectCode())
            .numericExamId(exam.getId())
            .subject(exam.getSubjectName())
            .date(exam.getDateLabel() != null ? exam.getDateLabel() : exam.getExamDate().toString())
            .examDate(exam.getExamDate().toString())
            .time(exam.getSession() == ExamSession.MORNING ? "9 AM" : "2 PM")
            .timeSlot(formatTimeSlot(exam.getSession()))
            .roomId(room.getRoomCode())
            .numericRoomId(room.getId())
            .roomName(room.getRoomName())
            .seatId(seat.getSeatNumber())
            .seatNumber(seat.getSeatNumber())
            .row(seat.getRowNumber())
            .col(seat.getColumnNumber())
            .rollNumber(student.getRollNumber())
            .studentName(student.getFullName())
            .branch(student.getBranch())
            .status(alloc.isPublished() ? "Published" : "Draft")
            .build();
    }

    public static String buildSlotKey(Exam exam) {
        String date = exam.getDateLabel() != null ? exam.getDateLabel() : exam.getExamDate().toString();
        return date + "__" + formatTimeSlot(exam.getSession());
    }

    public static String formatTimeSlot(ExamSession session) {
        return session == ExamSession.MORNING
            ? "Morning (9:00 AM - 12:00 PM)"
            : "Afternoon (2:00 PM - 5:00 PM)";
    }
}
