package com.campusgo.service;

public record PaymentCapturedEvent(Long orderId, String vendorEmail, String vendorName,
                                   int amountPaise, boolean paymentArrivedAfterCancellation) {}
