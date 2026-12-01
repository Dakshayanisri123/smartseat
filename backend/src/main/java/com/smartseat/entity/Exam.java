package com.smartseat.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "exams",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_exams_subject_code", columnNames = "subject_code")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Exam {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "subject_name", nullable = false, length = 120)
    private String subjectName;

    @Column(name = "subject_code", nullable = false, length = 40)
    private String subjectCode;

    @Column(nullable = false, length = 40)
    private String branch;

    @Column(name = "exam_date", nullable = false)
    private LocalDate examDate;

    @Column(name = "date_label", length = 40)
    private String dateLabel;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ExamSession session;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ExamStatus status;

    @Column(name = "student_count")
    private Integer studentCount;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "exam_assigned_rolls", joinColumns = @JoinColumn(name = "exam_id"))
    @Column(name = "roll_number", length = 40)
    @Builder.Default
    private List<String> assignedRollNumbers = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (this.status == null) {
            this.status = ExamStatus.SCHEDULED;
        }
    }
}
