package com.smartseat.dto.student;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentImportResponse {
    private int importedCount;
    private int skippedCount;
    private List<StudentResponse> students;
    private List<String> errors;
}
