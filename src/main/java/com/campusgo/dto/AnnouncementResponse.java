package com.campusgo.dto;

import com.campusgo.entity.Announcement;
import java.time.OffsetDateTime;

public record AnnouncementResponse(Long id, String title, String body,
                                   String teacherName, OffsetDateTime createdAt) {
    public static AnnouncementResponse from(Announcement announcement) {
        return new AnnouncementResponse(announcement.getId(), announcement.getTitle(), announcement.getBody(),
                announcement.getTeacher().getName(), announcement.getCreatedAt());
    }
}
