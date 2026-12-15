
package com.campusgo.repository;

import com.campusgo.entity.AttendanceRecord;
import com.campusgo.entity.AttendanceSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttendanceRecordRepository
        extends JpaRepository<AttendanceRecord, Long> {

    boolean existsBySessionAndUsn(
            AttendanceSession session,
            String usn
    );

    List<AttendanceRecord> findBySessionId(Long sessionId);

    long countByUsnAndStatusAndSession_DepartmentAndSession_SemesterAndSession_SectionAndSession_AcademicYear(
            String usn,
            String status,
            String department,
            Integer semester,
            String section,
            String academicYear
    );
}
