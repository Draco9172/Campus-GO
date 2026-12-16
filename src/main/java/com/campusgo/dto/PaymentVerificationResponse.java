package com.campusgo.dto;

import com.campusgo.entity.OrderStatus;

public record PaymentVerificationResponse(Long campusOrderId, OrderStatus status, String message) {}
