
package com.campusgo.dto;

public class AttendanceDTO {

    public record CreateSessionRequest(
            String department,
            Integer semester,
            String section,
            String academicYear,
            String day,
            String subject
    ) {}

    public record SessionResponse(
            Long sessionId,
            String token,
            String subject,
            String expiresAt
    ) {}

    public record MarkAttendanceRequest(
            String token,
            String usn
    ) {}

    public record AttendanceResponse(
            String message,
            String usn,
            String status
    ) {}

    public record StudentAttendanceResponse(
            String usn,
            String status,
            String markedAt
    ) {}

    // Student attendance summary request
    public record AttendanceSummaryRequest(
            String usn,
            String department,
            Integer semester,
            String section,
            String academicYear
    ) {}

    // Overall attendance summary response
    public record AttendanceSummaryResponse(
            int totalClasses,
            int presentClasses,
            int absentClasses,
            double attendancePercentage
    ) {}

    // Individual subject attendance response
    public record SubjectAttendanceResponse(
            String subject,
            int totalClasses,
            int presentClasses,
            int absentClasses,
            double attendancePercentage
    ) {}
}
