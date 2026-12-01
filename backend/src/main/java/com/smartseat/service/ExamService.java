package com.smartseat.service;

import com.smartseat.dto.exam.ExamRequest;
import com.smartseat.dto.exam.ExamResponse;
import com.smartseat.entity.Exam;
import com.smartseat.entity.ExamSession;
import com.smartseat.entity.ExamStatus;
import com.smartseat.exception.ConflictException;
import com.smartseat.exception.DuplicateResourceException;
import com.smartseat.exception.ResourceNotFoundException;
import com.smartseat.repository.AllocationRepository;
import com.smartseat.repository.ExamRepository;
import com.smartseat.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ExamService {

    private static final LocalDate BASE_DEMO_DATE = LocalDate.of(2026, 12, 1);
    private static final Pattern DAY_LABEL_PATTERN = Pattern.compile("^day\\s*(\\d+)$", Pattern.CASE_INSENSITIVE);

    private final ExamRepository examRepository;
    private final StudentRepository studentRepository;
    private final AllocationRepository allocationRepository;

    @Transactional(readOnly = true)
    public List<ExamResponse> getAllExams(String date, String branch) {
        List<Exam> exams = examRepository.findAllByOrderByExamDateAscStartTimeAscIdAsc();
        return exams.stream()
            .filter(ex -> branch == null || branch.isBlank() || "All".equalsIgnoreCase(branch)
                || ex.getBranch().equalsIgnoreCase(branch.trim()))
            .filter(ex -> matchesDateFilter(ex, date))
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public ExamResponse getExamById(String idOrCode) {
        return toResponse(findExamEntity(idOrCode));
    }

    @Transactional
    public ExamResponse createExam(ExamRequest request) {
        String subjectName = request.resolveSubjectName();
        if (subjectName.isBlank()) {
            throw new IllegalArgumentException("Subject name is required.");
        }
        if (request.getBranch() == null || request.getBranch().isBlank()) {
            throw new IllegalArgumentException("Branch is required.");
        }
        String branch = request.getBranch().trim();

        String subjectCode = request.resolveSubjectCode();
        if (subjectCode.isBlank()) {
            subjectCode = generateSubjectCode(branch);
        }
        if (examRepository.existsBySubjectCodeIgnoreCase(subjectCode)) {
            throw new DuplicateResourceException("Exam already exists with subject code: " + subjectCode);
        }

        ParsedDate parsedDate = parseDate(request.getExamDate(), request.getDate());
        ExamSession session = parseSession(request.getSession(), request.getTimeSlot(), request.getStartTime());
        LocalTime startTime = parseTime(request.getStartTime(), session == ExamSession.MORNING ? LocalTime.of(9, 0) : LocalTime.of(14, 0));
        LocalTime endTime = parseTime(request.getEndTime(), session == ExamSession.MORNING ? LocalTime.of(12, 0) : LocalTime.of(17, 0));
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Exam end time must be after start time.");
        }

        ensureNoScheduleConflict(null, branch, parsedDate.examDate(), session, startTime, endTime);

        ExamStatus status = parseExamStatus(request.getStatus());
        List<String> assignedRolls = request.getAssignedRollNumbers() != null
            ? new ArrayList<>(request.getAssignedRollNumbers())
            : new ArrayList<>();

        int studentCount = resolveStudentCount(request.getStudentCount(), assignedRolls, branch);

        Exam exam = Exam.builder()
            .subjectName(subjectName)
            .subjectCode(subjectCode)
            .branch(branch)
            .examDate(parsedDate.examDate())
            .dateLabel(parsedDate.dateLabel())
            .startTime(startTime)
            .endTime(endTime)
            .session(session)
            .status(status)
            .studentCount(studentCount)
            .assignedRollNumbers(assignedRolls)
            .build();

        exam = examRepository.save(exam);
        return toResponse(exam);
    }

    @Transactional
    public ExamResponse updateExam(String idOrCode, ExamRequest request) {
        Exam exam = findExamEntity(idOrCode);

        String subjectName = request.resolveSubjectName();
        if (!subjectName.isBlank()) {
            exam.setSubjectName(subjectName);
        }
        String branch = (request.getBranch() != null && !request.getBranch().isBlank())
            ? request.getBranch().trim()
            : exam.getBranch();

        ParsedDate parsedDate = (request.getExamDate() != null || request.getDate() != null)
            ? parseDate(request.getExamDate(), request.getDate())
            : new ParsedDate(exam.getExamDate(), exam.getDateLabel());

        ExamSession session = (request.getSession() != null || request.getTimeSlot() != null)
            ? parseSession(request.getSession(), request.getTimeSlot(), request.getStartTime())
            : exam.getSession();

        LocalTime startTime = request.getStartTime() != null
            ? parseTime(request.getStartTime(), exam.getStartTime())
            : (session == ExamSession.MORNING ? LocalTime.of(9, 0) : LocalTime.of(14, 0));
        LocalTime endTime = request.getEndTime() != null
            ? parseTime(request.getEndTime(), exam.getEndTime())
            : (session == ExamSession.MORNING ? LocalTime.of(12, 0) : LocalTime.of(17, 0));

        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Exam end time must be after start time.");
        }

        ensureNoScheduleConflict(exam.getId(), branch, parsedDate.examDate(), session, startTime, endTime);

        exam.setBranch(branch);
        exam.setExamDate(parsedDate.examDate());
        exam.setDateLabel(parsedDate.dateLabel());
        exam.setSession(session);
        exam.setStartTime(startTime);
        exam.setEndTime(endTime);

        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            exam.setStatus(parseExamStatus(request.getStatus()));
        }
        if (request.getAssignedRollNumbers() != null) {
            exam.setAssignedRollNumbers(new ArrayList<>(request.getAssignedRollNumbers()));
        }
        if (request.getStudentCount() != null || request.getAssignedRollNumbers() != null) {
            exam.setStudentCount(resolveStudentCount(
                request.getStudentCount(),
                exam.getAssignedRollNumbers(),
                branch
            ));
        }

        exam = examRepository.save(exam);
        return toResponse(exam);
    }

    @Transactional
    public void deleteExam(String idOrCode) {
        Exam exam = findExamEntity(idOrCode);
        allocationRepository.deleteByExamId(exam.getId());
        examRepository.delete(exam);
    }

    public Exam findExamEntity(String idOrCode) {
        String trimmed = idOrCode == null ? "" : idOrCode.trim();
        try {
            Long id = Long.parseLong(trimmed);
            return examRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Exam not found with id: " + id));
        } catch (NumberFormatException ex) {
            return examRepository.findBySubjectCodeIgnoreCase(trimmed)
                .orElseThrow(() -> new ResourceNotFoundException("Exam not found: " + idOrCode));
        }
    }

    public ExamResponse toResponse(Exam exam) {
        String timeSlot = exam.getSession() == ExamSession.MORNING
            ? "Morning (9:00 AM - 12:00 PM)"
            : "Afternoon (2:00 PM - 5:00 PM)";
        String shortTime = exam.getSession() == ExamSession.MORNING ? "9 AM" : "2 PM";
        String displayStatus = switch (exam.getStatus()) {
            case PUBLISHED -> "Published";
            case ALLOCATION_GENERATED -> "Draft";
            case SCHEDULED -> "Scheduled";
        };
        int count = exam.getStudentCount() != null
            ? exam.getStudentCount()
            : resolveStudentCount(null, exam.getAssignedRollNumbers(), exam.getBranch());

        return ExamResponse.builder()
            .id(exam.getSubjectCode())
            .numericId(exam.getId())
            .subject(exam.getSubjectName())
            .subjectName(exam.getSubjectName())
            .subjectCode(exam.getSubjectCode())
            .branch(exam.getBranch())
            .date(exam.getDateLabel() != null ? exam.getDateLabel() : exam.getExamDate().toString())
            .examDate(exam.getExamDate())
            .timeSlot(timeSlot)
            .shortTime(shortTime)
            .startTime(exam.getStartTime())
            .endTime(exam.getEndTime())
            .session(exam.getSession().name())
            .status(displayStatus)
            .rawStatus(exam.getStatus().name())
            .studentCount(count)
            .assignedRollNumbers(exam.getAssignedRollNumbers() == null || exam.getAssignedRollNumbers().isEmpty()
                ? null
                : exam.getAssignedRollNumbers())
            .build();
    }

    private void ensureNoScheduleConflict(
        Long selfId,
        String branch,
        LocalDate examDate,
        ExamSession session,
        LocalTime startTime,
        LocalTime endTime
    ) {
        List<Exam> sameDayExams = examRepository.findByExamDateOrderByStartTimeAscIdAsc(examDate);
        for (Exam existing : sameDayExams) {
            if (selfId != null && existing.getId().equals(selfId)) {
                continue;
            }
            if (!existing.getBranch().equalsIgnoreCase(branch)) {
                continue;
            }
            boolean sameSession = existing.getSession() == session;
            boolean timeOverlaps = startTime.isBefore(existing.getEndTime())
                && endTime.isAfter(existing.getStartTime());
            if (sameSession || timeOverlaps) {
                throw new ConflictException(
                    "Schedule conflict: branch " + branch + " already has '" + existing.getSubjectName()
                        + "' scheduled on " + examDate + " (" + existing.getSession() + ")."
                );
            }
        }
    }

    private boolean matchesDateFilter(Exam exam, String dateFilter) {
        if (dateFilter == null || dateFilter.isBlank() || "All".equalsIgnoreCase(dateFilter)) {
            return true;
        }
        String trimmed = dateFilter.trim();
        if (exam.getDateLabel() != null && exam.getDateLabel().equalsIgnoreCase(trimmed)) {
            return true;
        }
        return exam.getExamDate().toString().equals(trimmed);
    }

    private int resolveStudentCount(Integer requestedCount, List<String> assignedRolls, String branch) {
        if (assignedRolls != null && !assignedRolls.isEmpty()) {
            return assignedRolls.size();
        }
        if (requestedCount != null && requestedCount > 0) {
            return requestedCount;
        }
        return studentRepository.findByBranchIgnoreCaseOrderByRollNumberAsc(branch).size();
    }

    private record ParsedDate(LocalDate examDate, String dateLabel) {}

    private ParsedDate parseDate(String examDateRaw, String dateLabelRaw) {
        String candidate = (examDateRaw != null && !examDateRaw.isBlank())
            ? examDateRaw.trim()
            : (dateLabelRaw != null ? dateLabelRaw.trim() : "");

        if (candidate.isBlank()) {
            return new ParsedDate(BASE_DEMO_DATE, "Day 1");
        }

        Matcher dayMatcher = DAY_LABEL_PATTERN.matcher(candidate);
        if (dayMatcher.matches()) {
            int dayNum = Math.max(1, Integer.parseInt(dayMatcher.group(1)));
            LocalDate date = BASE_DEMO_DATE.plusDays(dayNum - 1L);
            return new ParsedDate(date, "Day " + dayNum);
        }

        try {
            LocalDate date = LocalDate.parse(candidate);
            String label = (dateLabelRaw != null && !dateLabelRaw.isBlank())
                ? dateLabelRaw.trim()
                : date.toString();
            return new ParsedDate(date, label);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid exam date format: " + candidate + ". Expected YYYY-MM-DD or Day N.");
        }
    }

    private ExamSession parseSession(String sessionRaw, String timeSlotRaw, String startTimeRaw) {
        if (sessionRaw != null && !sessionRaw.isBlank()) {
            try {
                return ExamSession.valueOf(sessionRaw.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Invalid session: " + sessionRaw + ". Expected MORNING or AFTERNOON.");
            }
        }
        if (timeSlotRaw != null && !timeSlotRaw.isBlank()) {
            if (timeSlotRaw.toLowerCase(Locale.ROOT).contains("afternoon")) {
                return ExamSession.AFTERNOON;
            }
            return ExamSession.MORNING;
        }
        if (startTimeRaw != null && !startTimeRaw.isBlank()) {
            LocalTime t = parseTime(startTimeRaw, LocalTime.of(9, 0));
            return t.getHour() >= 12 ? ExamSession.AFTERNOON : ExamSession.MORNING;
        }
        return ExamSession.MORNING;
    }

    private LocalTime parseTime(String raw, LocalTime fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        return LocalTime.parse(raw.trim());
    }

    private ExamStatus parseExamStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return ExamStatus.SCHEDULED;
        }
        String norm = raw.trim().toUpperCase(Locale.ROOT);
        if ("DRAFT".equals(norm)) {
            return ExamStatus.ALLOCATION_GENERATED;
        }
        try {
            return ExamStatus.valueOf(norm);
        } catch (IllegalArgumentException ex) {
            return ExamStatus.SCHEDULED;
        }
    }

    private String generateSubjectCode(String branch) {
        String prefix = branch.toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
        if (prefix.length() > 3) prefix = prefix.substring(0, 3);
        if (prefix.isEmpty()) prefix = "EX";
        int idx = (int) examRepository.count() + 1;
        String candidate = prefix + "-" + String.format("%02d", idx);
        while (examRepository.existsBySubjectCodeIgnoreCase(candidate)) {
            idx++;
            candidate = prefix + "-" + String.format("%02d", idx);
        }
        return candidate;
    }
}
