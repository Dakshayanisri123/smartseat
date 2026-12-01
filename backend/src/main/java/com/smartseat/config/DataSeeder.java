package com.smartseat.config;

import com.smartseat.allocation.SeatAllocationEngine;
import com.smartseat.entity.*;
import com.smartseat.repository.*;
import com.smartseat.service.RoomService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private static final String[] FIRST_NAMES = {
        "Aarav", "Aditi", "Akash", "Ananya", "Arjun", "Bhavana", "Chaitanya", "Deepika",
        "Devansh", "Divya", "Esha", "Gaurav", "Harsha", "Ishaan", "Janhavi", "Karthik",
        "Keerthi", "Lakshmi", "Manish", "Meghana", "Nikhil", "Nithya", "Pranav", "Pooja",
        "Rahul", "Rhea", "Rohan", "Saanvi", "Siddharth", "Sneha", "Tanvi", "Varun"
    };

    private static final String[] LAST_NAMES = {
        "Sharma", "Reddy", "Nair", "Patel", "Verma", "Iyer", "Rao", "Gupta",
        "Mehta", "Kulkarni", "Joshi", "Agarwal", "Menon", "Deshmukh", "Pillai", "Bansal"
    };

    @Value("${smartseat.seed.enabled:true}")
    private boolean seedEnabled;

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final RoomRepository roomRepository;
    private final SeatRepository seatRepository;
    private final ExamRepository examRepository;
    private final AllocationRepository allocationRepository;
    private final PasswordEncoder passwordEncoder;
    private final SeatAllocationEngine allocationEngine;

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }
        if (userRepository.count() > 0 || roomRepository.count() > 0 || examRepository.count() > 0) {
            log.info("SmartSeat database already seeded; skipping demo data initialization.");
            return;
        }

        log.info("Seeding SmartSeat demo dataset (rooms, seats, students, exams, and initial published allocations)...");

        // 1. Seed Demo-Only Teacher Account (for local demonstration only when smartseat.seed.enabled=true; disable seeding in production with SEED_ENABLED=false)
        userRepository.save(User.builder()
            .fullName("Dr. Kavita Rao")
            .email("examcell@college.edu")
            .password(passwordEncoder.encode("teacher123"))
            .role(Role.TEACHER)
            .department("Controller of Examinations")
            .build());

        // 2. Seed 8 Demo Rooms (Total Capacity = 628 seats) & their individual Seats
        List<Room> rooms = seedRooms();
        Map<String, Room> roomByCode = new HashMap<>();
        for (Room r : rooms) {
            roomByCode.put(r.getRoomCode(), r);
        }

        // 3. Seed 760 Demo-Only Students + Student User Accounts (hashed once for fast startup; local demo only)
        String studentPassHash = passwordEncoder.encode("student123");
        List<Student> cseStudents = seedBranchStudents("CSE", 220, 2400080261L, "Data Structures", 0, studentPassHash);
        List<Student> eceStudents = seedBranchStudents("ECE", 200, 2400090001L, "Signals", 5, studentPassHash);
        List<Student> meStudents = seedBranchStudents("ME", 180, 2400100001L, "Thermodynamics", 11, studentPassHash);
        List<Student> civilStudents = seedBranchStudents("Civil", 160, 2400110001L, "Surveying", 17, studentPassHash);

        // 4. Seed 6 Demo Exams (no duplicate Day 2 exams)
        LocalDate day1 = LocalDate.of(2026, 12, 1);
        LocalDate day2 = LocalDate.of(2026, 12, 2);

        Exam ds01 = examRepository.save(Exam.builder()
            .subjectCode("DS-01").subjectName("Data Structures").branch("CSE")
            .examDate(day1).dateLabel("Day 1")
            .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(12, 0))
            .session(ExamSession.MORNING).status(ExamStatus.PUBLISHED).studentCount(220)
            .build());
        Exam ec01 = examRepository.save(Exam.builder()
            .subjectCode("EC-01").subjectName("Signals").branch("ECE")
            .examDate(day1).dateLabel("Day 1")
            .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(12, 0))
            .session(ExamSession.MORNING).status(ExamStatus.PUBLISHED).studentCount(200)
            .build());
        examRepository.save(Exam.builder()
            .subjectCode("ME-01").subjectName("Thermodynamics").branch("ME")
            .examDate(day1).dateLabel("Day 1")
            .startTime(LocalTime.of(14, 0)).endTime(LocalTime.of(17, 0))
            .session(ExamSession.AFTERNOON).status(ExamStatus.SCHEDULED).studentCount(180)
            .build());
        examRepository.save(Exam.builder()
            .subjectCode("CE-01").subjectName("Surveying").branch("Civil")
            .examDate(day1).dateLabel("Day 1")
            .startTime(LocalTime.of(14, 0)).endTime(LocalTime.of(17, 0))
            .session(ExamSession.AFTERNOON).status(ExamStatus.SCHEDULED).studentCount(160)
            .build());
        Exam cs02 = examRepository.save(Exam.builder()
            .subjectCode("CS-02").subjectName("DBMS").branch("CSE")
            .examDate(day2).dateLabel("Day 2")
            .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(12, 0))
            .session(ExamSession.MORNING).status(ExamStatus.PUBLISHED).studentCount(220)
            .build());
        Exam ec02 = examRepository.save(Exam.builder()
            .subjectCode("EC-02").subjectName("Control Systems").branch("ECE")
            .examDate(day2).dateLabel("Day 2")
            .startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(12, 0))
            .session(ExamSession.MORNING).status(ExamStatus.PUBLISHED).studentCount(200)
            .build());

        // 5. Seed Published Allocations for Day 1 Morning & Day 2 Morning
        seedPublishedSlot(
            List.of(
                new SeatAllocationEngine.ExamCohort(ds01, cseStudents),
                new SeatAllocationEngine.ExamCohort(ec01, eceStudents)
            ),
            List.of(roomByCode.get("room-a"), roomByCode.get("room-b"), roomByCode.get("room-e"), roomByCode.get("room-f")),
            false
        );

        seedPublishedSlot(
            List.of(
                new SeatAllocationEngine.ExamCohort(ec02, eceStudents),
                new SeatAllocationEngine.ExamCohort(cs02, cseStudents)
            ),
            List.of(roomByCode.get("room-e"), roomByCode.get("room-f"), roomByCode.get("room-a"), roomByCode.get("room-b")),
            true
        );

        log.info("SmartSeat demo data seeded: 8 rooms (628 seats), {} students, 6 exams.",
            cseStudents.size() + eceStudents.size() + meStudents.size() + civilStudents.size());
    }

    private List<Room> seedRooms() {
        record RoomDef(String code, String name, String building, int rows, int cols) {}
        List<RoomDef> defs = List.of(
            new RoomDef("room-a", "Hall A", "Block A • Ground Floor", 10, 8),
            new RoomDef("room-b", "Hall B", "Block A • First Floor", 10, 8),
            new RoomDef("room-c", "Room C", "Academic Wing • Room 201", 6, 6),
            new RoomDef("room-d", "Room D", "Academic Wing • Room 202", 6, 6),
            new RoomDef("room-e", "Hall E", "Central Exam Block • Floor 1", 15, 10),
            new RoomDef("room-f", "Hall F", "Central Exam Block • Floor 2", 15, 10),
            new RoomDef("room-g", "Room G", "Engineering Block • Room 304", 8, 6),
            new RoomDef("room-h", "Room H", "Engineering Block • Room 305", 8, 6)
        );

        List<Room> savedRooms = new ArrayList<>();
        List<Seat> allSeats = new ArrayList<>(628);

        for (RoomDef def : defs) {
            Room room = roomRepository.save(Room.builder()
                .roomCode(def.code())
                .roomName(def.name())
                .building(def.building())
                .rows(def.rows())
                .columns(def.cols())
                .capacity(def.rows() * def.cols())
                .status(RoomStatus.AVAILABLE)
                .build());
            savedRooms.add(room);

            for (int r = 1; r <= def.rows(); r++) {
                for (int c = 1; c <= def.cols(); c++) {
                    allSeats.add(Seat.builder()
                        .room(room)
                        .rowNumber(r)
                        .columnNumber(c)
                        .seatNumber(RoomService.formatSeatNumber(def.name(), r, c))
                        .status(SeatStatus.AVAILABLE)
                        .build());
                }
            }
        }
        seatRepository.saveAll(allSeats);
        return savedRooms;
    }

    private List<Student> seedBranchStudents(
        String branch,
        int count,
        long baseRoll,
        String subject,
        int startIndex,
        String encodedPassword
    ) {
        List<User> users = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            String rollNumber = String.valueOf(baseRoll + i);
            boolean isDemoStudent = "2400080261".equals(rollNumber);
            String fullName = isDemoStudent
                ? "Dakshayani Sri"
                : FIRST_NAMES[(i + startIndex) % FIRST_NAMES.length] + " " + LAST_NAMES[(i * 3 + startIndex) % LAST_NAMES.length];

            users.add(User.builder()
                .fullName(fullName)
                .email(rollNumber + "@smartseat.edu")
                .password(encodedPassword)
                .role(Role.STUDENT)
                .rollNumber(rollNumber)
                .branch(branch)
                .build());
        }
        users = userRepository.saveAll(users);

        List<Student> students = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            User u = users.get(i);
            boolean isDemoStudent = "2400080261".equals(u.getRollNumber());
            int year = isDemoStudent ? 3 : ((i % 3) + 2);
            students.add(Student.builder()
                .rollNumber(u.getRollNumber())
                .fullName(u.getFullName())
                .branch(branch)
                .email(u.getEmail())
                .year(year)
                .examSubject(subject)
                .user(u)
                .build());
        }
        return studentRepository.saveAll(students);
    }

    private void seedPublishedSlot(
        List<SeatAllocationEngine.ExamCohort> cohorts,
        List<Room> rooms,
        boolean placeDemoStudentAtE23
    ) {
        List<SeatAllocationEngine.RoomSeats> roomSeatsList = new ArrayList<>();
        for (Room room : rooms) {
            roomSeatsList.add(new SeatAllocationEngine.RoomSeats(
                room,
                seatRepository.findByRoomIdOrderByRowNumberAscColumnNumberAsc(room.getId())
            ));
        }

        SeatAllocationEngine.EngineResult result = allocationEngine.allocate(cohorts, roomSeatsList);
        List<Allocation> allocations = new ArrayList<>(result.assignments().size());
        for (SeatAllocationEngine.PlannedSeatAssignment planned : result.assignments()) {
            allocations.add(Allocation.builder()
                .exam(planned.exam())
                .student(planned.student())
                .seat(planned.seat())
                .published(true)
                .strategy(result.strategy())
                .build());
        }

        if (placeDemoStudentAtE23) {
            Allocation demoAlloc = allocations.stream()
                .filter(a -> "2400080261".equals(a.getStudent().getRollNumber()))
                .findFirst().orElse(null);
            Allocation e23Alloc = allocations.stream()
                .filter(a -> "E-2-3".equals(a.getSeat().getSeatNumber()))
                .findFirst().orElse(null);
            if (demoAlloc != null && e23Alloc != null
                && demoAlloc.getStudent().getBranch().equals(e23Alloc.getStudent().getBranch())) {
                Student temp = demoAlloc.getStudent();
                demoAlloc.setStudent(e23Alloc.getStudent());
                e23Alloc.setStudent(temp);
            }
        }

        allocationRepository.saveAll(allocations);
    }
}
