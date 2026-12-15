package com.campusgo.service;

import com.campusgo.dto.AnnouncementRequest;
import com.campusgo.dto.AnnouncementResponse;
import com.campusgo.entity.Announcement;
import com.campusgo.entity.Role;
import com.campusgo.entity.User;
import com.campusgo.repository.AnnouncementRepository;
import com.campusgo.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class AnnouncementService {
    private final AnnouncementRepository announcements;
    private final UserRepository users;

    public AnnouncementService(AnnouncementRepository announcements, UserRepository users) {
        this.announcements = announcements;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<AnnouncementResponse> list() {
        return announcements.findAllByOrderByCreatedAtDesc().stream()
                .map(AnnouncementResponse::from).toList();
    }

    @Transactional
    public AnnouncementResponse create(String email, AnnouncementRequest request) {
        User teacher = users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (teacher.getRole() != Role.TEACHER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only teachers may post announcements");
        }
        Announcement announcement = new Announcement();
        announcement.setTeacher(teacher);
        announcement.setTitle(request.title().trim());
        announcement.setBody(request.body().trim());
        return AnnouncementResponse.from(announcements.saveAndFlush(announcement));
    }
}
