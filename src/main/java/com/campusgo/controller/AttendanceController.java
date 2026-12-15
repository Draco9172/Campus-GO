
package com.campusgo.controller;

import com.campusgo.dto.AttendanceDTO.*;
import com.campusgo.service.AttendanceService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@CrossOrigin
public class AttendanceController {

    private final AttendanceService attendanceService;

    public AttendanceController(AttendanceService attendanceService) {
        this.attendanceService = attendanceService;
    }

    // Create attendance session
    @PostMapping("/sessions")
    public ResponseEntity<SessionResponse> createSession(
            @RequestBody CreateSessionRequest request
    ) {
        return ResponseEntity.ok(
                attendanceService.createSession(request)
        );
    }

    // Mark student attendance
    @PostMapping("/mark")
    public ResponseEntity<AttendanceResponse> markAttendance(
            @RequestBody MarkAttendanceRequest request
    ) {
        return ResponseEntity.ok(
                attendanceService.markAttendance(request)
        );
    }

    // Get attendance records for a session
    @GetMapping("/sessions/{sessionId}/records")
    public ResponseEntity<List<StudentAttendanceResponse>> getAttendance(
            @PathVariable Long sessionId
    ) {
        return ResponseEntity.ok(
                attendanceService.getAttendance(sessionId)
        );
    }

    // Get overall attendance summary
    @PostMapping("/student/summary")
    public ResponseEntity<AttendanceSummaryResponse> getStudentAttendanceSummary(
            @RequestBody AttendanceSummaryRequest request
    ) {
        return ResponseEntity.ok(
                attendanceService.getStudentAttendanceSummary(request)
        );
    }

    // Get attendance subject-wise
    @PostMapping("/student/subjects")
    public ResponseEntity<List<SubjectAttendanceResponse>> getStudentSubjectAttendance(
            @RequestBody AttendanceSummaryRequest request
    ) {
        return ResponseEntity.ok(
                attendanceService.getStudentSubjectAttendance(request)
        );
    }
}
