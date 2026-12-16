package com.campusgo.controller;

import com.campusgo.dto.AnnouncementRequest;
import com.campusgo.dto.AnnouncementResponse;
import com.campusgo.service.AnnouncementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {
    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public List<AnnouncementResponse> list() {
        return announcementService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('TEACHER')")
    public AnnouncementResponse create(@Valid @RequestBody AnnouncementRequest request, Authentication auth) {
        return announcementService.create(auth.getName(), request);
    }
}
