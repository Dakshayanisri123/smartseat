package com.smartseat.service;

import com.smartseat.dto.chat.ChatRequest;
import com.smartseat.dto.chat.ChatResponse;
import com.smartseat.entity.*;
import com.smartseat.repository.AllocationRepository;
import com.smartseat.repository.ExamRepository;
import com.smartseat.repository.RoomRepository;
import com.smartseat.repository.StudentRepository;
import com.smartseat.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChatbotService {

    private static final Pattern ROLL_QUERY_PATTERN = Pattern.compile("\\b\\d{6,12}\\b");

    @Value("${smartseat.ai.api-key:}")
    private String aiApiKey;

    @Value("${smartseat.ai.model:gemini-2.5-flash}")
    private String aiModel;

    private final StudentRepository studentRepository;
    private final ExamRepository examRepository;
    private final AllocationRepository allocationRepository;
    private final RoomRepository roomRepository;

    @Transactional(readOnly = true)
    public ChatResponse answer(ChatRequest request, UserPrincipal principal) {
        String message = request.getMessage() == null ? "" : request.getMessage().trim();
        String lower = message.toLowerCase(Locale.ROOT);

        if (principal.getRole() == Role.STUDENT) {
            String myRoll = principal.getRollNumber();
            Matcher m = ROLL_QUERY_PATTERN.matcher(message);
            while (m.find()) {
                String mentionedRoll = m.group();
                if (myRoll == null || !mentionedRoll.equals(myRoll)) {
                    return ChatResponse.builder()
                        .reply("For student privacy, I can only share exam schedules and seat allocations for your own roll number ("
                            + myRoll + "). I cannot look up another student's seat allocation.")
                        .aiPowered(false)
                        .build();
                }
            }
            if (lower.contains("another student") || lower.contains("other student")
                || lower.contains("friend's seat") || lower.contains("someone else")) {
                return ChatResponse.builder()
                    .reply("For student privacy, seat allocations are strictly personal. I can only display your own published seat details and exam schedule.")
                    .aiPowered(false)
                    .build();
            }
        }

        if (lower.contains("change") && lower.contains("seat")) {
            return ChatResponse.builder()
                .reply("Students cannot change assigned seats directly. Seat assignments are locked after validation by the Examination Cell. For documented medical or academic accommodations, please contact the Exam Cell office.")
                .aiPowered(false)
                .build();
        }

        if (lower.contains("broken") || lower.contains("damaged") || lower.contains("defect")) {
            return ChatResponse.builder()
                .reply("If your assigned seat is broken or unusable, notify the room invigilator immediately before the exam begins. The Exam Cell can mark the seat as Broken and reassign you to an available buffer seat.")
                .aiPowered(false)
                .build();
        }

        if (lower.contains("how") && (lower.contains("use") || lower.contains("smartseat") || lower.contains("work"))) {
            return ChatResponse.builder()
                .reply("SmartSeat lets you view your upcoming exam schedule under 'Exam Schedule', inspect your official hall ticket and seat slip under 'Seat Details', and view your highlighted position inside the hall layout under 'Room Seating Chart'.")
                .aiPowered(false)
                .build();
        }

        if (principal.getRole() == Role.TEACHER) {
            return ChatResponse.builder()
                .reply("You are logged into the Exam Cell / Teacher portal. Use Rooms, Students, Exams, and Seat Allocation to manage cohorts, generate conflict-free seating charts, validate constraints, and publish results.")
                .aiPowered(false)
                .build();
        }

        Student student = studentRepository.findByRollNumber(principal.getRollNumber())
            .orElse(null);
        List<Exam> branchExams = student != null
            ? examRepository.findByBranchIgnoreCaseOrderByExamDateAscStartTimeAsc(student.getBranch())
            : List.of();
        List<Allocation> publishedAllocations = student != null
            ? allocationRepository.findPublishedByStudentRollNumberWithDetails(student.getRollNumber())
            : List.of();
        List<Room> rooms = roomRepository.findAllByOrderByIdAsc();

        if (aiApiKey != null && !aiApiKey.isBlank()) {
            String aiReply = tryGeminiReply(message, student, branchExams, publishedAllocations, rooms);
            if (aiReply != null && !aiReply.isBlank()) {
                return ChatResponse.builder().reply(aiReply).aiPowered(true).build();
            }
        }

        String groundedReply = buildRuleBasedReply(lower, student, branchExams, publishedAllocations, rooms);
        return ChatResponse.builder().reply(groundedReply).aiPowered(false).build();
    }

    private String buildRuleBasedReply(
        String q,
        Student student,
        List<Exam> branchExams,
        List<Allocation> publishedAllocations,
        List<Room> rooms
    ) {
        if (publishedAllocations.isEmpty()) {
            if (!branchExams.isEmpty() && (q.contains("schedule") || q.contains("upcoming") || q.contains("exam"))) {
                String sched = branchExams.stream()
                    .map(e -> String.format("• %s (%s): %s, %s – %s",
                        e.getSubjectName(), e.getSubjectCode(),
                        e.getDateLabel() != null ? e.getDateLabel() : e.getExamDate(),
                        e.getStartTime(), e.getEndTime()))
                    .collect(Collectors.joining("\n"));
                return "Your seating chart has not been published yet, but here is your branch exam schedule:\n" + sched;
            }
            return "Your seating arrangement has not been published yet. Please check back later or contact the Examination Cell.";
        }

        Allocation primary = publishedAllocations.stream()
            .filter(a -> q.contains(a.getExam().getSubjectName().toLowerCase(Locale.ROOT)))
            .findFirst()
            .orElse(publishedAllocations.get(0));

        if (q.contains("find") || q.contains("where is") || q.contains("building") || q.contains("location")) {
            Room mentionedRoom = rooms.stream()
                .filter(r -> q.contains(r.getRoomName().toLowerCase(Locale.ROOT)))
                .findFirst()
                .orElse(primary.getSeat().getRoom());

            return String.format(
                "%s is located at %s. Your %s exam is in %s, Row %d, Column %d — Seat %s.",
                mentionedRoom.getRoomName(),
                mentionedRoom.getBuilding() != null ? mentionedRoom.getBuilding() : "the Examination Block",
                primary.getExam().getSubjectName(),
                primary.getSeat().getRoom().getRoomName(),
                primary.getSeat().getRowNumber(),
                primary.getSeat().getColumnNumber(),
                primary.getSeat().getSeatNumber()
            );
        }

        if (q.contains("seat") || q.contains("row") || q.contains("column") || q.contains("number")) {
            String summary = publishedAllocations.stream()
                .map(a -> String.format("• %s (%s, %s–%s): %s, Row %d, Col %d — Seat %s",
                    a.getExam().getSubjectName(),
                    a.getExam().getDateLabel() != null ? a.getExam().getDateLabel() : a.getExam().getExamDate(),
                    a.getExam().getStartTime(),
                    a.getExam().getEndTime(),
                    a.getSeat().getRoom().getRoomName(),
                    a.getSeat().getRowNumber(),
                    a.getSeat().getColumnNumber(),
                    a.getSeat().getSeatNumber()))
                .collect(Collectors.joining("\n"));
            return "Here are your published seat assignments:\n" + summary;
        }

        if (q.contains("time") || q.contains("when") || q.contains("schedule") || q.contains("date")) {
            String summary = branchExams.stream()
                .map(e -> {
                    Allocation alloc = publishedAllocations.stream()
                        .filter(a -> a.getExam().getId().equals(e.getId()))
                        .findFirst()
                        .orElse(null);
                    String seatInfo = alloc != null
                        ? alloc.getSeat().getRoom().getRoomName() + ", Seat " + alloc.getSeat().getSeatNumber()
                        : "Seat pending publication";
                    return String.format("• %s: %s (%s – %s) — %s",
                        e.getSubjectName(),
                        e.getDateLabel() != null ? e.getDateLabel() : e.getExamDate(),
                        e.getStartTime(),
                        e.getEndTime(),
                        seatInfo);
                })
                .collect(Collectors.joining("\n"));
            return "Your upcoming exam timings:\n" + summary;
        }

        if (q.contains("room") || q.contains("hall") || q.contains("where")) {
            Seat seat = primary.getSeat();
            Room room = seat.getRoom();
            return String.format(
                "Your %s exam is in %s (%s), Row %d, Column %d, Seat %s on %s (%s – %s).",
                primary.getExam().getSubjectName(),
                room.getRoomName(),
                room.getBuilding() != null ? room.getBuilding() : "Exam Block",
                seat.getRowNumber(),
                seat.getColumnNumber(),
                seat.getSeatNumber(),
                primary.getExam().getDateLabel() != null ? primary.getExam().getDateLabel() : primary.getExam().getExamDate(),
                primary.getExam().getStartTime(),
                primary.getExam().getEndTime()
            );
        }

        return String.format(
            "Hello %s! For %s (%s, %s – %s), you are assigned to %s, Seat %s (Row %d, Col %d). You have %d published seat assignment(s).",
            student != null ? student.getFullName() : "Student",
            primary.getExam().getSubjectName(),
            primary.getExam().getDateLabel() != null ? primary.getExam().getDateLabel() : primary.getExam().getExamDate(),
            primary.getExam().getStartTime(),
            primary.getExam().getEndTime(),
            primary.getSeat().getRoom().getRoomName(),
            primary.getSeat().getSeatNumber(),
            primary.getSeat().getRowNumber(),
            primary.getSeat().getColumnNumber(),
            publishedAllocations.size()
        );
    }

    @SuppressWarnings("unchecked")
    private String tryGeminiReply(
        String message,
        Student student,
        List<Exam> branchExams,
        List<Allocation> publishedAllocations,
        List<Room> rooms
    ) {
        try {
            String allocContext = publishedAllocations.stream()
                .map(a -> String.format("- %s (%s): Date=%s (%s-%s), Room=%s (%s), Seat=%s (Row %d, Col %d)",
                    a.getExam().getSubjectName(),
                    a.getExam().getSubjectCode(),
                    a.getExam().getDateLabel() != null ? a.getExam().getDateLabel() : a.getExam().getExamDate(),
                    a.getExam().getStartTime(),
                    a.getExam().getEndTime(),
                    a.getSeat().getRoom().getRoomName(),
                    a.getSeat().getRoom().getBuilding(),
                    a.getSeat().getSeatNumber(),
                    a.getSeat().getRowNumber(),
                    a.getSeat().getColumnNumber()))
                .collect(Collectors.joining("\n"));

            String examContext = branchExams.stream()
                .map(e -> String.format("- %s (%s): %s %s-%s, Status=%s",
                    e.getSubjectName(), e.getSubjectCode(),
                    e.getDateLabel() != null ? e.getDateLabel() : e.getExamDate(),
                    e.getStartTime(), e.getEndTime(), e.getStatus()))
                .collect(Collectors.joining("\n"));

            String systemPrompt = "You are SmartSeat AI Assistant. Answer concisely and accurately using ONLY the logged-in student's data below. "
                + "Never reveal or guess other students' data.\n"
                + "Student: " + (student != null ? student.getFullName() + " (Roll: " + student.getRollNumber() + ", Branch: " + student.getBranch() + ")" : "Unknown") + "\n"
                + "Published Seat Allocations:\n" + (allocContext.isEmpty() ? "None published yet" : allocContext) + "\n"
                + "Branch Exam Schedule:\n" + (examContext.isEmpty() ? "None" : examContext);

            RestClient client = RestClient.create();
            Map<String, Object> body = Map.of(
                "contents", List.of(
                    Map.of("parts", List.of(Map.of("text", systemPrompt + "\n\nStudent question: " + message)))
                )
            );

            Map<String, Object> response = client.post()
                .uri("https://generativelanguage.googleapis.com/v1beta/models/" + aiModel + ":generateContent?key=" + aiApiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

            if (response != null && response.get("candidates") instanceof List<?> candidates && !candidates.isEmpty()) {
                Object first = candidates.get(0);
                if (first instanceof Map<?, ?> candMap && candMap.get("content") instanceof Map<?, ?> contentMap
                    && contentMap.get("parts") instanceof List<?> parts && !parts.isEmpty()) {
                    Object part0 = parts.get(0);
                    if (part0 instanceof Map<?, ?> partMap && partMap.get("text") != null) {
                        return String.valueOf(partMap.get("text")).trim();
                    }
                }
            }
        } catch (Exception ex) {
            log.debug("Gemini API call skipped/failed; falling back to grounded rule-based chatbot: {}", ex.getMessage());
        }
        return null;
    }
}
