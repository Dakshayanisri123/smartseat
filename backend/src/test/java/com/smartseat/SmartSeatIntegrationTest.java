package com.smartseat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartseat.entity.Role;
import com.smartseat.entity.User;
import com.smartseat.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SmartSeatIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private RoomRepository roomRepository;
    @Autowired private ExamRepository examRepository;
    @Autowired private AllocationRepository allocationRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private String teacherToken;

    @BeforeEach
    void cleanAndSeedTeacher() throws Exception {
        allocationRepository.deleteAll();
        examRepository.deleteAll();
        studentRepository.deleteAll();
        roomRepository.deleteAll();
        userRepository.deleteAll();

        userRepository.save(User.builder()
            .fullName("Dr. Kavita Rao")
            .email("examcell@college.edu")
            .password(passwordEncoder.encode("teacher123"))
            .role(Role.TEACHER)
            .department("Controller of Examinations")
            .build());

        teacherToken = loginAndGetToken("examcell@college.edu", "teacher123", "teacher");
    }

    @Test
    void studentRegistrationAndLoginWorkAndRejectDuplicatesOrBadPasswords() throws Exception {
        Map<String, Object> registerPayload = Map.of(
            "fullName", "Dakshayani Sri",
            "email", "dakshayani@smartseat.edu",
            "password", "student123",
            "rollNumber", "2400080261",
            "branch", "CSE",
            "year", 3
        );

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(registerPayload)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.token", not(emptyString())))
            .andExpect(jsonPath("$.role", is("STUDENT")))
            .andExpect(jsonPath("$.rollNumber", is("2400080261")))
            .andExpect(jsonPath("$.user.role", is("student")));

        // Duplicate roll number rejected with 409 JSON
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "fullName", "Another Student",
                    "email", "other@smartseat.edu",
                    "password", "student123",
                    "rollNumber", "2400080261",
                    "branch", "CSE"
                ))))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.error", is("Conflict")));

        // Student login succeeds
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "identifier", "2400080261",
                    "password", "student123",
                    "role", "student"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token", not(emptyString())))
            .andExpect(jsonPath("$.user.rollNumber", is("2400080261")));

        // Invalid login returns 401 JSON
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "identifier", "2400080261",
                    "password", "wrongpass",
                    "role", "student"
                ))))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status", is(401)));
    }

    @Test
    void roomCreationGeneratesExactSeatsAndExamConflictIsRejected() throws Exception {
        // Create Room A (10 x 8 = 80 seats)
        MvcResult roomRes = mockMvc.perform(post("/api/rooms")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "roomName", "Hall A",
                    "building", "Block A",
                    "rows", 10,
                    "columns", 8
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.capacity", is(80)))
            .andExpect(jsonPath("$.availableSeats", is(80)))
            .andReturn();

        String createdRoomId = objectMapper.readTree(roomRes.getResponse().getContentAsString()).get("id").asText();
        mockMvc.perform(get("/api/rooms/" + createdRoomId + "/seats")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(80)));

        // Create CSE exam in Day 1 Morning
        mockMvc.perform(post("/api/exams")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "subjectCode", "DS-01",
                    "subjectName", "Data Structures",
                    "branch", "CSE",
                    "examDate", "2026-12-01",
                    "startTime", "09:00",
                    "endTime", "12:00",
                    "session", "MORNING"
                ))))
            .andExpect(status().isCreated());

        // Conflicting CSE exam in same Day 1 Morning session must fail with 409
        mockMvc.perform(post("/api/exams")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "subjectCode", "CS-99",
                    "subjectName", "Algorithms",
                    "branch", "CSE",
                    "examDate", "2026-12-01",
                    "startTime", "09:00",
                    "endTime", "12:00",
                    "session", "MORNING"
                ))))
            .andExpect(status().isConflict());
    }

    @Test
    void allocationWorkflowCheckerboardRegenerationInsufficientCapacityAndStudentRestrictions() throws Exception {
        // 1. Create 1 small room (2x3 = 6 seats)
        mockMvc.perform(post("/api/rooms")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "roomName", "Room C",
                    "rows", 2,
                    "columns", 3
                ))))
            .andExpect(status().isCreated());

        // 2. Register 4 CSE + 3 ECE students = 7 students (> 6 seats)
        for (int i = 1; i <= 4; i++) {
            createStudentViaApi("240008000" + i, "CSE Stu " + i, "CSE");
        }
        for (int i = 1; i <= 3; i++) {
            createStudentViaApi("240009000" + i, "ECE Stu " + i, "ECE");
        }

        // 3. Create 2 exams in same slot
        createExamViaApi("DS-01", "Data Structures", "CSE");
        createExamViaApi("EC-01", "Signals", "ECE");

        // 4. Generate -> must fail with Insufficient Capacity (required=7, available=6) and 0 allocations saved
        mockMvc.perform(post("/api/allocations/generate/DS-01")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.requiredSeats", is(7)))
            .andExpect(jsonPath("$.availableSeats", is(6)));
        assertEquals(0, allocationRepository.count());

        // 5. Add Room D (2x2 = 4 seats -> total 10 seats >= 7 students)
        mockMvc.perform(post("/api/rooms")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "roomName", "Room D",
                    "rows", 2,
                    "columns", 2
                ))))
            .andExpect(status().isCreated());

        // 6. Generate twice -> must replace cleanly without duplicate allocations
        mockMvc.perform(post("/api/allocations/generate/DS-01")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.allocatedCount", is(7)))
            .andExpect(jsonPath("$.validation.valid", is(true)))
            .andExpect(jsonPath("$.validation.adjacencyViolations", is(0)));

        mockMvc.perform(post("/api/allocations/generate/DS-01")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.allocatedCount", is(7)));
        assertEquals(7, allocationRepository.count());

        // 7. Student logs in -> unpublished allocations must NOT be visible yet
        String student1Token = loginAndGetToken("2400080001", "student123", "student");
        mockMvc.perform(get("/api/allocations/student/2400080001")
                .header("Authorization", "Bearer " + student1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));

        // 8. Publish allocation -> now visible to student, and cannot be silently regenerated
        mockMvc.perform(post("/api/allocations/publish/DS-01")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status", is("Published")));

        mockMvc.perform(post("/api/allocations/generate/DS-01")
                .header("Authorization", "Bearer " + teacherToken))
            .andExpect(status().isConflict());

        // 9. Verify student access restrictions:
        //    - Can view own seat & dashboard & seating chart
        mockMvc.perform(get("/api/allocations/student/2400080001")
                .header("Authorization", "Bearer " + student1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/student/dashboard")
                .header("Authorization", "Bearer " + student1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.profile.rollNumber", is("2400080001")))
            .andExpect(jsonPath("$.publishedAllocations", hasSize(1)));

        mockMvc.perform(get("/api/allocations/room/room-c/exam/DS-01")
                .header("Authorization", "Bearer " + student1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.roomName", is("Room C")))
            .andExpect(jsonPath("$.seats", hasSize(6)));

        //    - Cannot view another student's allocation (403)
        mockMvc.perform(get("/api/allocations/student/2400080002")
                .header("Authorization", "Bearer " + student1Token))
            .andExpect(status().isForbidden());

        //    - Cannot access teacher APIs (403)
        mockMvc.perform(get("/api/students")
                .header("Authorization", "Bearer " + student1Token))
            .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/rooms")
                .header("Authorization", "Bearer " + student1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"roomName\":\"Hack\",\"rows\":2,\"columns\":2}"))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/teacher/dashboard")
                .header("Authorization", "Bearer " + student1Token))
            .andExpect(status().isForbidden());

        //    - Chatbot answers own seat and refuses another student's roll number
        mockMvc.perform(post("/api/ai/chat")
                .header("Authorization", "Bearer " + student1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"What is my seat number?\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reply", containsString("Data Structures")));

        mockMvc.perform(post("/api/ai/chat")
                .header("Authorization", "Bearer " + student1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"message\":\"Where is 2400080002 sitting?\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.reply", containsString("privacy")));
    }

    private void createStudentViaApi(String roll, String name, String branch) throws Exception {
        mockMvc.perform(post("/api/students")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "rollNumber", roll,
                    "name", name,
                    "branch", branch,
                    "year", 3
                ))))
            .andExpect(status().isCreated());
    }

    private void createExamViaApi(String code, String subject, String branch) throws Exception {
        mockMvc.perform(post("/api/exams")
                .header("Authorization", "Bearer " + teacherToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "subjectCode", code,
                    "subjectName", subject,
                    "branch", branch,
                    "examDate", "2026-12-01",
                    "startTime", "09:00",
                    "endTime", "12:00",
                    "session", "MORNING"
                ))))
            .andExpect(status().isCreated());
    }

    private String loginAndGetToken(String identifier, String password, String role) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "identifier", identifier,
                    "password", password,
                    "role", role
                ))))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.get("token").asText();
    }
}
