package com.campusgo.dto;

import com.campusgo.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OrderStatusRequest(@NotNull OrderStatus status, @Size(max = 500) String rejectionReason) {}
