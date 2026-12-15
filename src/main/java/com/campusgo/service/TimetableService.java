
package com.campusgo.service;

import com.campusgo.dto.TimetableEntryRequest;
import com.campusgo.dto.TimetableRequest;
import com.campusgo.dto.TimetableResponse;
import com.campusgo.entity.Timetable;
import com.campusgo.entity.TimetableEntry;
import com.campusgo.repository.TimetableRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

@Service
public class TimetableService {

    private final TimetableRepository timetableRepository;

    public TimetableService(TimetableRepository timetableRepository) {
        this.timetableRepository = timetableRepository;
    }

    @Transactional
    public TimetableResponse saveTimetable(TimetableRequest request) {

        // Check whether this class timetable already exists.
        Timetable timetable = timetableRepository
                .findByDepartmentAndSemesterAndSectionAndAcademicYear(
                        request.getDepartment(),
                        request.getSemester(),
                        request.getSection(),
                        request.getAcademicYear()
                )
                .orElseGet(Timetable::new);

        // Set timetable information.
        timetable.setDepartment(request.getDepartment());
        timetable.setSemester(request.getSemester());
        timetable.setSection(request.getSection());
        timetable.setAcademicYear(request.getAcademicYear());

        // Remove old entries when updating.
        timetable.getEntries().clear();

        // Add the new timetable entries.
        if (request.getEntries() != null) {

            for (TimetableEntryRequest entryRequest : request.getEntries()) {

                TimetableEntry entry = new TimetableEntry();

                entry.setDay(entryRequest.getDay());
                entry.setStartTime(entryRequest.getStartTime());
                entry.setEndTime(entryRequest.getEndTime());
                entry.setSubject(entryRequest.getSubject());
                entry.setBreak(entryRequest.isBreak());

                // Connect entry to its parent timetable.
                entry.setTimetable(timetable);

                timetable.getEntries().add(entry);
            }
        }

        // Save timetable and its entries together.
        Timetable savedTimetable = timetableRepository.save(timetable);

        return convertToResponse(savedTimetable);
    }

    private TimetableResponse convertToResponse(Timetable timetable) {

        TimetableResponse response = new TimetableResponse();

        response.setId(timetable.getId());
        response.setDepartment(timetable.getDepartment());
        response.setSemester(timetable.getSemester());
        response.setSection(timetable.getSection());
        response.setAcademicYear(timetable.getAcademicYear());

        response.setEntries(
                timetable.getEntries()
                        .stream()
                        .map(entry -> {
                            TimetableEntryRequest dto =
                                    new TimetableEntryRequest();

                            dto.setDay(entry.getDay());
                            dto.setStartTime(entry.getStartTime());
                            dto.setEndTime(entry.getEndTime());
                            dto.setSubject(entry.getSubject());
                            dto.setBreak(entry.isBreak());

                            return dto;
                        })
                        .collect(Collectors.toList())
        );

        return response;
    }
    @Transactional(readOnly = true)
    public TimetableResponse getTimetable(
            String department,
            Integer semester,
            String section,
            String academicYear) {

        Timetable timetable = timetableRepository
                .findByDepartmentAndSemesterAndSectionAndAcademicYear(
                        department,
                        semester,
                        section,
                        academicYear
                )
                .orElseThrow(() ->
                        new RuntimeException("Timetable not found")
                );

        return convertToResponse(timetable);
    }
}
