
package com.campusgo.repository;

import com.campusgo.entity.AttendanceSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttendanceSessionRepository
        extends JpaRepository<AttendanceSession, Long> {

    // Find attendance session using QR token
    Optional<AttendanceSession> findByToken(String token);

    // Count all classes for a department, semester, section and academic year
    long countByDepartmentAndSemesterAndSectionAndAcademicYear(
            String department,
            Integer semester,
            String section,
            String academicYear
    );

    // Get all sessions for subject-wise attendance calculation
    List<AttendanceSession> findByDepartmentAndSemesterAndSectionAndAcademicYear(
            String department,
            Integer semester,
            String section,
            String academicYear
    );
}
