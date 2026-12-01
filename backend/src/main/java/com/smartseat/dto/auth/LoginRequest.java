package com.smartseat.dto.auth;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

    // Supports frontend { identifier, password, role } as well as { email, password } or { rollNumber, password }
    private String identifier;
    private String email;
    private String rollNumber;

    @NotBlank(message = "Password is required")
    private String password;

    private String role;

    public String resolveIdentifier() {
        if (identifier != null && !identifier.isBlank()) {
            return identifier.trim();
        }
        if (email != null && !email.isBlank()) {
            return email.trim();
        }
        if (rollNumber != null && !rollNumber.isBlank()) {
            return rollNumber.trim();
        }
        return "";
    }
}
