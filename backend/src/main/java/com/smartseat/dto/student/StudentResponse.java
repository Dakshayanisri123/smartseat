package com.smartseat.dto.student;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentResponse {
    private Long id;
    private String rollNumber;
    private String name;
    private String fullName;
    private String branch;
    private String email;
    private Integer year;
    private String examSubject;
}
