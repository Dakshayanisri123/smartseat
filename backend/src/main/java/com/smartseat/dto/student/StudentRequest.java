package com.smartseat.dto.student;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentRequest {

    @NotBlank(message = "Roll number is required")
    private String rollNumber;

    // Frontend sends 'name', API clients may send 'fullName'
    private String name;
    private String fullName;

    @NotBlank(message = "Branch is required")
    private String branch;

    private String email;

    @Min(value = 1, message = "Year must be between 1 and 4")
    @Max(value = 4, message = "Year must be between 1 and 4")
    private Integer year;

    private String examSubject;

    private String password;

    public String resolveFullName() {
        if (fullName != null && !fullName.isBlank()) {
            return fullName.trim();
        }
        if (name != null && !name.isBlank()) {
            return name.trim();
        }
        return "";
    }
}
