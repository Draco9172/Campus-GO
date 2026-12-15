
package com.campusgo.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "attendance_records",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"session_id", "usn"}
        )
)
public class AttendanceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private AttendanceSession session;

    private String usn;
    private String status;
    private LocalDateTime markedAt;

    public AttendanceRecord() {}

    public Long getId() { return id; }

    public AttendanceSession getSession() { return session; }
    public void setSession(AttendanceSession session) {
        this.session = session;
    }

    public String getUsn() { return usn; }
    public void setUsn(String usn) { this.usn = usn; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getMarkedAt() { return markedAt; }
    public void setMarkedAt(LocalDateTime markedAt) {
        this.markedAt = markedAt;
    }
}
