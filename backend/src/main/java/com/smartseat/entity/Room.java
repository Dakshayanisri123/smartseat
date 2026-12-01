package com.smartseat.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "rooms",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_rooms_code", columnNames = "room_code"),
        @UniqueConstraint(name = "uk_rooms_name", columnNames = "room_name")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "room_code", nullable = false, length = 60)
    private String roomCode;

    @Column(name = "room_name", nullable = false, length = 80)
    private String roomName;

    @Column(length = 120)
    private String building;

    @Column(name = "room_rows", nullable = false)
    private Integer rows;

    @Column(name = "room_columns", nullable = false)
    private Integer columns;

    @Column(nullable = false)
    private Integer capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomStatus status;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("rowNumber ASC, columnNumber ASC")
    @Builder.Default
    private List<Seat> seats = new ArrayList<>();

    @PrePersist
    @PreUpdate
    protected void calculateCapacity() {
        if (this.rows != null && this.columns != null) {
            this.capacity = this.rows * this.columns;
        }
        if (this.status == null) {
            this.status = RoomStatus.AVAILABLE;
        }
    }
}
