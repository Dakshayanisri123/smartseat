package com.smartseat.service;

import com.smartseat.dto.auth.AuthResponse;
import com.smartseat.dto.auth.LoginRequest;
import com.smartseat.dto.auth.RegisterRequest;
import com.smartseat.entity.Role;
import com.smartseat.entity.Student;
import com.smartseat.entity.User;
import com.smartseat.exception.DuplicateResourceException;
import com.smartseat.repository.StudentRepository;
import com.smartseat.repository.UserRepository;
import com.smartseat.security.JwtService;
import com.smartseat.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (request.getRole() != null && !request.getRole().isBlank()
            && !"STUDENT".equalsIgnoreCase(request.getRole().trim())) {
            throw new IllegalArgumentException("Public registration is only permitted for STUDENT accounts.");
        }

        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email) || studentRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email is already registered: " + email);
        }

        String rollNumber = request.getRollNumber() != null ? request.getRollNumber().trim() : "";
        if (rollNumber.isEmpty()) {
            throw new IllegalArgumentException("Roll number is required for student registration.");
        }
        if (userRepository.existsByRollNumber(rollNumber) || studentRepository.existsByRollNumber(rollNumber)) {
            throw new DuplicateResourceException("Roll number is already registered: " + rollNumber);
        }

        String branch = (request.getBranch() != null && !request.getBranch().isBlank())
            ? request.getBranch().trim()
            : "CSE";
        int year = (request.getYear() != null && request.getYear() >= 1 && request.getYear() <= 4)
            ? request.getYear()
            : 3;

        User user = User.builder()
            .fullName(request.getFullName().trim())
            .email(email)
            .password(passwordEncoder.encode(request.getPassword()))
            .role(Role.STUDENT)
            .rollNumber(rollNumber)
            .branch(branch)
            .build();
        user = userRepository.save(user);

        Student student = Student.builder()
            .rollNumber(rollNumber)
            .fullName(user.getFullName())
            .branch(branch)
            .email(email)
            .year(year)
            .examSubject(request.getExamSubject() != null && !request.getExamSubject().isBlank()
                ? request.getExamSubject().trim()
                : defaultSubjectForBranch(branch))
            .user(user)
            .build();
        studentRepository.save(student);

        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);
        return buildAuthResponse(token, user, student);
    }

    public AuthResponse login(LoginRequest request) {
        String identifier = request.resolveIdentifier();
        if (identifier.isBlank()) {
            throw new BadCredentialsException("Identifier (roll number or email) is required.");
        }

        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(identifier, request.getPassword())
            );
        } catch (Exception ex) {
            throw new BadCredentialsException("Invalid credentials. Please check your login ID and password.");
        }

        User user = userRepository.findByEmailIgnoreCase(identifier)
            .or(() -> userRepository.findByRollNumber(identifier))
            .orElseThrow(() -> new BadCredentialsException("Invalid credentials."));

        if (request.getRole() != null && !request.getRole().isBlank()) {
            Role requestedRole;
            try {
                requestedRole = Role.valueOf(request.getRole().trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BadCredentialsException("Unsupported portal role: " + request.getRole());
            }
            if (user.getRole() != requestedRole) {
                throw new BadCredentialsException(
                    "Account is registered as " + user.getRole().name() + ", not " + requestedRole.name() + "."
                );
            }
        }

        Student student = user.getRollNumber() != null
            ? studentRepository.findByRollNumber(user.getRollNumber()).orElse(null)
            : null;

        UserPrincipal principal = new UserPrincipal(user);
        String token = jwtService.generateToken(principal);
        return buildAuthResponse(token, user, student);
    }

    private AuthResponse buildAuthResponse(String token, User user, Student student) {
        String lowerRole = user.getRole().name().toLowerCase();
        Integer year = student != null ? student.getYear() : (user.getRole() == Role.STUDENT ? 3 : null);

        AuthResponse.UserDto userDto = AuthResponse.UserDto.builder()
            .id(user.getId())
            .role(lowerRole)
            .name(user.getFullName())
            .fullName(user.getFullName())
            .email(user.getEmail())
            .rollNumber(user.getRollNumber())
            .branch(user.getBranch())
            .year(year)
            .department(user.getDepartment())
            .build();

        return AuthResponse.builder()
            .token(token)
            .id(user.getId())
            .fullName(user.getFullName())
            .role(user.getRole().name())
            .rollNumber(user.getRollNumber())
            .branch(user.getBranch())
            .user(userDto)
            .build();
    }

    private String defaultSubjectForBranch(String branch) {
        return switch (branch.toUpperCase()) {
            case "ECE" -> "Signals";
            case "ME" -> "Thermodynamics";
            case "CIVIL" -> "Surveying";
            default -> "Data Structures";
        };
    }
}
