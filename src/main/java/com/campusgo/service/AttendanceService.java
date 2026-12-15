
package com.campusgo.service;

import com.campusgo.dto.AttendanceDTO.*;
import com.campusgo.entity.AttendanceSession;
import com.campusgo.entity.AttendanceRecord;
import com.campusgo.repository.AttendanceSessionRepository;
import com.campusgo.repository.AttendanceRecordRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
public class AttendanceService {

    private final AttendanceSessionRepository sessionRepository;
    private final AttendanceRecordRepository recordRepository;

    public AttendanceService(
            AttendanceSessionRepository sessionRepository,
            AttendanceRecordRepository recordRepository
    ) {
        this.sessionRepository = sessionRepository;
        this.recordRepository = recordRepository;
    }

    // Create attendance session
    public SessionResponse createSession(CreateSessionRequest request) {

        if (request.department() == null ||
                request.semester() == null ||
                request.section() == null ||
                request.subject() == null ||
                request.subject().isBlank()) {

            throw new IllegalArgumentException("Invalid class details");
        }

        AttendanceSession session = new AttendanceSession();

        session.setToken(UUID.randomUUID().toString());
        session.setDepartment(request.department());
        session.setSemester(request.semester());
        session.setSection(request.section());
        session.setAcademicYear(request.academicYear());
        session.setDay(request.day());
        session.setSubject(request.subject());

        session.setCreatedAt(LocalDateTime.now());
        session.setExpiresAt(LocalDateTime.now().plusMinutes(2));
        session.setActive(true);

        AttendanceSession saved = sessionRepository.save(session);

        return new SessionResponse(
                saved.getId(),
                saved.getToken(),
                saved.getSubject(),
                saved.getExpiresAt().toString()
        );
    }

    // Mark student attendance
    @Transactional
    public AttendanceResponse markAttendance(
            MarkAttendanceRequest request
    ) {
        AttendanceSession session = sessionRepository
                .findByToken(request.token())
                .orElseThrow(() ->
                        new IllegalArgumentException("Invalid QR code")
                );

        if (!session.isActive() ||
                LocalDateTime.now().isAfter(session.getExpiresAt())) {
            throw new IllegalArgumentException("QR code expired");
        }

        if (request.usn() == null || request.usn().isBlank()) {
            throw new IllegalArgumentException("USN is required");
        }

        String usn = request.usn().trim().toUpperCase();

        if (recordRepository.existsBySessionAndUsn(session, usn)) {
            throw new IllegalArgumentException("Attendance already marked");
        }

        AttendanceRecord record = new AttendanceRecord();
        record.setSession(session);
        record.setUsn(usn);
        record.setStatus("Present");
        record.setMarkedAt(LocalDateTime.now());

        recordRepository.save(record);

        return new AttendanceResponse(
                "Attendance marked successfully",
                usn,
                "Present"
        );
    }

    // Get attendance records for a particular session
    public List<StudentAttendanceResponse> getAttendance(Long sessionId) {

        if (!sessionRepository.existsById(sessionId)) {
            throw new IllegalArgumentException("Session not found");
        }

        return recordRepository.findBySessionId(sessionId)
                .stream()
                .map(record -> new StudentAttendanceResponse(
                        record.getUsn(),
                        record.getStatus(),
                        record.getMarkedAt().toString()
                ))
                .toList();
    }

    // Get overall attendance summary for a student
    public AttendanceSummaryResponse getStudentAttendanceSummary(
            AttendanceSummaryRequest request
    ) {

        validateStudentDetails(request);

        String usn = request.usn().trim().toUpperCase();
        String department = request.department().trim();
        String section = request.section().trim();
        String academicYear = request.academicYear().trim();

        long totalClasses =
                sessionRepository.countByDepartmentAndSemesterAndSectionAndAcademicYear(
                        department,
                        request.semester(),
                        section,
                        academicYear
                );

        long presentClasses =
                recordRepository
                        .countByUsnAndStatusAndSession_DepartmentAndSession_SemesterAndSession_SectionAndSession_AcademicYear(
                                usn,
                                "Present",
                                department,
                                request.semester(),
                                section,
                                academicYear
                        );

        long absentClasses = Math.max(0, totalClasses - presentClasses);

        double percentage = totalClasses > 0
                ? (presentClasses * 100.0) / totalClasses
                : 0.0;

        return new AttendanceSummaryResponse(
                (int) totalClasses,
                (int) presentClasses,
                (int) absentClasses,
                Math.round(percentage * 100.0) / 100.0
        );
    }

    // Get subject-wise attendance for a student
    public List<SubjectAttendanceResponse> getStudentSubjectAttendance(
            AttendanceSummaryRequest request
    ) {

        validateStudentDetails(request);

        String usn = request.usn().trim().toUpperCase();

        List<AttendanceSession> sessions =
                sessionRepository.findByDepartmentAndSemesterAndSectionAndAcademicYear(
                        request.department().trim(),
                        request.semester(),
                        request.section().trim(),
                        request.academicYear().trim()
                );

        Map<String, int[]> subjectCounts = new LinkedHashMap<>();

        for (AttendanceSession session : sessions) {

            String subject = session.getSubject();

            if (subject == null || subject.isBlank()) {
                continue;
            }

            int[] counts = subjectCounts.computeIfAbsent(
                    subject.trim(),
                    key -> new int[2]
            );

            // Index 0 = total classes, Index 1 = present classes
            counts[0]++;

            boolean isPresent = recordRepository.existsBySessionAndUsn(
                    session,
                    usn
            );

            if (isPresent) {
                counts[1]++;
            }
        }

        return subjectCounts.entrySet()
                .stream()
                .map(entry -> {

                    String subject = entry.getKey();

                    int total = entry.getValue()[0];
                    int present = entry.getValue()[1];
                    int absent = Math.max(0, total - present);

                    double percentage = total > 0
                            ? (present * 100.0) / total
                            : 0.0;

                    return new SubjectAttendanceResponse(
                            subject,
                            total,
                            present,
                            absent,
                            Math.round(percentage * 100.0) / 100.0
                    );
                })
                .toList();
    }

    // Validate student academic details
    private void validateStudentDetails(AttendanceSummaryRequest request) {

        if (request.usn() == null || request.usn().isBlank() ||
                request.department() == null || request.department().isBlank() ||
                request.semester() == null ||
                request.section() == null || request.section().isBlank() ||
                request.academicYear() == null || request.academicYear().isBlank()) {

            throw new IllegalArgumentException(
                    "Student academic details are required"
            );
        }
    }
}
