package com.smartseat.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "allocations",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_allocation_student_exam",
            columnNames = {"student_id", "exam_id"}
        ),
        @UniqueConstraint(
            name = "uk_allocation_seat_exam",
            columnNames = {"seat_id", "exam_id"}
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Allocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "exam_id", nullable = false)
    private Exam exam;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;

    @Column(name = "allocated_at", nullable = false, updatable = false)
    private LocalDateTime allocatedAt;

    @Column(nullable = false)
    @Builder.Default
    private boolean published = false;

    @Column(length = 80)
    private String strategy;

    @PrePersist
    protected void onCreate() {
        if (this.allocatedAt == null) {
            this.allocatedAt = LocalDateTime.now();
        }
    }
}
