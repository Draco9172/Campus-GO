package com.campusgo.dto;

public record PaymentOrderResponse(Long campusOrderId, String razorpayOrderId, String keyId,
                                   Integer amountPaise, String currency) {}
