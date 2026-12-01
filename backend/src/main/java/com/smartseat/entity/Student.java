package com.smartseat.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "students",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_students_roll_number", columnNames = "roll_number"),
        @UniqueConstraint(name = "uk_students_email", columnNames = "email")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "roll_number", nullable = false, length = 40)
    private String rollNumber;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, length = 40)
    private String branch;

    @Column(length = 160)
    private String email;

    @Column(name = "academic_year")
    private Integer year;

    @Column(name = "exam_subject", length = 120)
    private String examSubject;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", referencedColumnName = "id")
    private User user;
}
