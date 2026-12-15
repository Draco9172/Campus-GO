package com.campusgo.repository;

import com.campusgo.entity.Timetable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TimetableRepository
        extends JpaRepository<Timetable, Long> {

    Optional<Timetable> findByDepartmentAndSemesterAndSectionAndAcademicYear(
            String department,
            Integer semester,
            String section,
            String academicYear
    );
}