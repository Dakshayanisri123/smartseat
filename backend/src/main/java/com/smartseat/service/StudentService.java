package com.smartseat.service;

import com.smartseat.dto.student.StudentImportResponse;
import com.smartseat.dto.student.StudentRequest;
import com.smartseat.dto.student.StudentResponse;
import com.smartseat.entity.Role;
import com.smartseat.entity.Student;
import com.smartseat.entity.User;
import com.smartseat.exception.DuplicateResourceException;
import com.smartseat.exception.ResourceNotFoundException;
import com.smartseat.repository.AllocationRepository;
import com.smartseat.repository.StudentRepository;
import com.smartseat.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class StudentService {

    private static final Set<String> VALID_BRANCHES = Set.of("CSE", "ECE", "ME", "Civil");

    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final AllocationRepository allocationRepository;
    private final PasswordEncoder passwordEncoder;

    public List<StudentResponse> getAllStudents(String q, String rollNumber, String name, String branch) {
        String effectiveQuery = firstNonBlank(q, rollNumber, name);
        String effectiveBranch = (branch != null && !branch.isBlank() && !"All".equalsIgnoreCase(branch))
            ? branch.trim()
            : null;

        List<Student> students = (effectiveQuery != null || effectiveBranch != null)
            ? studentRepository.searchStudents(effectiveQuery, effectiveBranch)
            : studentRepository.findAllByOrderByRollNumberAsc();

        return students.stream().map(this::toResponse).toList();
    }

    public StudentResponse getStudentById(String idOrKey) {
        Student student = findStudentEntity(idOrKey);
        return toResponse(student);
    }

    public StudentResponse getStudentByRollNumber(String rollNumber) {
        Student student = studentRepository.findByRollNumber(rollNumber.trim())
            .orElseThrow(() -> new ResourceNotFoundException("Student not found with roll number: " + rollNumber));
        return toResponse(student);
    }

    @Transactional
    public StudentResponse createStudent(StudentRequest request) {
        String roll = request.getRollNumber().trim();
        String fullName = request.resolveFullName();
        if (fullName.isBlank()) {
            throw new IllegalArgumentException("Student name is required.");
        }

        if (studentRepository.existsByRollNumber(roll) || userRepository.existsByRollNumber(roll)) {
            throw new DuplicateResourceException("Duplicate roll number: " + roll);
        }

        String email = (request.getEmail() != null && !request.getEmail().isBlank())
            ? request.getEmail().trim().toLowerCase()
            : (roll.toLowerCase() + "@smartseat.edu");

        if (studentRepository.existsByEmailIgnoreCase(email) || userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Duplicate email: " + email);
        }

        String branch = normalizeBranch(request.getBranch());
        int year = request.getYear() != null ? request.getYear() : 3;
        String subject = (request.getExamSubject() != null && !request.getExamSubject().isBlank())
            ? request.getExamSubject().trim()
            : defaultSubjectForBranch(branch);

        String rawPassword = (request.getPassword() != null && !request.getPassword().isBlank())
            ? request.getPassword()
            : "student123";

        User user = User.builder()
            .fullName(fullName)
            .email(email)
            .password(passwordEncoder.encode(rawPassword))
            .role(Role.STUDENT)
            .rollNumber(roll)
            .branch(branch)
            .build();
        user = userRepository.save(user);

        Student student = Student.builder()
            .rollNumber(roll)
            .fullName(fullName)
            .branch(branch)
            .email(email)
            .year(year)
            .examSubject(subject)
            .user(user)
            .build();
        student = studentRepository.save(student);
        return toResponse(student);
    }

    @Transactional
    public StudentResponse updateStudent(String idOrKey, StudentRequest request) {
        Student student = findStudentEntity(idOrKey);
        String fullName = request.resolveFullName();
        if (fullName.isBlank()) {
            throw new IllegalArgumentException("Student name is required.");
        }

        String newRoll = request.getRollNumber().trim();
        if (!newRoll.equals(student.getRollNumber())) {
            if (studentRepository.existsByRollNumber(newRoll) || userRepository.existsByRollNumber(newRoll)) {
                throw new DuplicateResourceException("Duplicate roll number: " + newRoll);
            }
            student.setRollNumber(newRoll);
        }

        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            String newEmail = request.getEmail().trim().toLowerCase();
            if (!newEmail.equalsIgnoreCase(student.getEmail())
                && (studentRepository.existsByEmailIgnoreCase(newEmail) || userRepository.existsByEmailIgnoreCase(newEmail))) {
                throw new DuplicateResourceException("Duplicate email: " + newEmail);
            }
            student.setEmail(newEmail);
        }

        String branch = normalizeBranch(request.getBranch());
        student.setFullName(fullName);
        student.setBranch(branch);
        if (request.getYear() != null) {
            student.setYear(request.getYear());
        }
        if (request.getExamSubject() != null && !request.getExamSubject().isBlank()) {
            student.setExamSubject(request.getExamSubject().trim());
        }

        User user = student.getUser();
        if (user != null) {
            user.setFullName(student.getFullName());
            user.setRollNumber(student.getRollNumber());
            user.setBranch(student.getBranch());
            user.setEmail(student.getEmail());
            userRepository.save(user);
        }

        student = studentRepository.save(student);
        return toResponse(student);
    }

    @Transactional
    public void deleteStudent(String idOrKey) {
        Student student = findStudentEntity(idOrKey);
        allocationRepository.deleteByStudentId(student.getId());
        User linkedUser = student.getUser();
        studentRepository.delete(student);
        if (linkedUser != null) {
            userRepository.delete(linkedUser);
        }
    }

    @Transactional
    public StudentImportResponse importStudents(List<StudentRequest> requests) {
        List<StudentResponse> imported = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        String defaultHash = passwordEncoder.encode("student123");

        int index = 0;
        for (StudentRequest req : requests) {
            index++;
            String roll = req.getRollNumber() != null ? req.getRollNumber().trim() : "";
            String name = req.resolveFullName();
            String branchRaw = req.getBranch() != null ? req.getBranch().trim() : "";

            if (roll.isEmpty()) {
                errors.add("Row " + index + ": Missing roll number.");
                continue;
            }
            if (name.isEmpty()) {
                errors.add("Row " + index + " (" + roll + "): Missing student name.");
                continue;
            }
            String branch = matchBranch(branchRaw);
            if (branch == null) {
                errors.add("Row " + index + " (" + roll + "): Invalid branch '" + branchRaw + "'.");
                continue;
            }
            if (studentRepository.existsByRollNumber(roll) || userRepository.existsByRollNumber(roll)) {
                errors.add("Row " + index + " (" + roll + "): Duplicate roll number.");
                continue;
            }

            String email = (req.getEmail() != null && !req.getEmail().isBlank())
                ? req.getEmail().trim().toLowerCase()
                : (roll.toLowerCase() + "@smartseat.edu");
            if (studentRepository.existsByEmailIgnoreCase(email) || userRepository.existsByEmailIgnoreCase(email)) {
                errors.add("Row " + index + " (" + roll + "): Duplicate email " + email + ".");
                continue;
            }

            int year = (req.getYear() != null && req.getYear() >= 1 && req.getYear() <= 4) ? req.getYear() : 3;
            String subject = (req.getExamSubject() != null && !req.getExamSubject().isBlank())
                ? req.getExamSubject().trim()
                : defaultSubjectForBranch(branch);

            User user = userRepository.save(User.builder()
                .fullName(name)
                .email(email)
                .password(defaultHash)
                .role(Role.STUDENT)
                .rollNumber(roll)
                .branch(branch)
                .build());

            Student saved = studentRepository.save(Student.builder()
                .rollNumber(roll)
                .fullName(name)
                .branch(branch)
                .email(email)
                .year(year)
                .examSubject(subject)
                .user(user)
                .build());

            imported.add(toResponse(saved));
        }

        return StudentImportResponse.builder()
            .importedCount(imported.size())
            .skippedCount(errors.size())
            .students(imported)
            .errors(errors)
            .build();
    }

    public Student findStudentEntity(String idOrKey) {
        String trimmed = idOrKey == null ? "" : idOrKey.trim();
        if (trimmed.startsWith("stu-")) {
            String roll = trimmed.substring(4);
            return studentRepository.findByRollNumber(roll)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found: " + idOrKey));
        }
        try {
            Long id = Long.parseLong(trimmed);
            return studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        } catch (NumberFormatException ex) {
            return studentRepository.findByRollNumber(trimmed)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found: " + idOrKey));
        }
    }

    public StudentResponse toResponse(Student s) {
        return StudentResponse.builder()
            .id(s.getId())
            .rollNumber(s.getRollNumber())
            .name(s.getFullName())
            .fullName(s.getFullName())
            .branch(s.getBranch())
            .email(s.getEmail())
            .year(s.getYear())
            .examSubject(s.getExamSubject())
            .build();
    }

    private String normalizeBranch(String branch) {
        String matched = matchBranch(branch);
        return matched != null ? matched : branch.trim();
    }

    private String matchBranch(String branchRaw) {
        if (branchRaw == null) return null;
        for (String valid : VALID_BRANCHES) {
            if (valid.equalsIgnoreCase(branchRaw.trim())) {
                return valid;
            }
        }
        return null;
    }

    private String defaultSubjectForBranch(String branch) {
        return switch (branch.toUpperCase()) {
            case "ECE" -> "Signals";
            case "ME" -> "Thermodynamics";
            case "CIVIL" -> "Surveying";
            default -> "Data Structures";
        };
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }
}
