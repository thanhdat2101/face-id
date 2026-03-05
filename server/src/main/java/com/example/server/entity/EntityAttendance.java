package com.example.server.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "attendance_checkin")
@Data
public class EntityAttendance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_code")
    private String studentCode;

    @Column(name = "check_in_time")
    private LocalDateTime checkInTime;

    // Join để lấy tên sinh viên hiển thị cho đẹp
    @ManyToOne
    @JoinColumn(name = "student_code", insertable = false, updatable = false)
    private EntityStudents student;
}