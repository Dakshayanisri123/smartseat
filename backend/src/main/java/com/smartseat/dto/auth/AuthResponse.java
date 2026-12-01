package com.smartseat.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private String token;
    private Long id;
    private String fullName;
    private String role;
    private String rollNumber;
    private String branch;
    private UserDto user;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserDto {
        private Long id;
        private String role;
        private String name;
        private String fullName;
        private String email;
        private String rollNumber;
        private String branch;
        private Integer year;
        private String department;
    }
}
