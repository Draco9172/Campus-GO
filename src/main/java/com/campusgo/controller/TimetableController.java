package com.campusgo.controller;

import com.campusgo.dto.TimetableRequest;
import com.campusgo.dto.TimetableResponse;
import com.campusgo.service.TimetableService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/timetables")
public class TimetableController {

    private final TimetableService timetableService;

    public TimetableController(TimetableService timetableService) {
        this.timetableService = timetableService;
    }

    // Create or update timetable
    @PutMapping
    public ResponseEntity<TimetableResponse> saveTimetable(
            @RequestBody TimetableRequest request) {

        TimetableResponse response =
                timetableService.saveTimetable(request);

        return ResponseEntity.ok(response);
    }
    @GetMapping
    public ResponseEntity<TimetableResponse> getTimetable(
            @RequestParam String department,
            @RequestParam Integer semester,
            @RequestParam String section,
            @RequestParam String academicYear) {

        TimetableResponse response = timetableService.getTimetable(
                department,
                semester,
                section,
                academicYear
        );

        return ResponseEntity.ok(response);
    }
}