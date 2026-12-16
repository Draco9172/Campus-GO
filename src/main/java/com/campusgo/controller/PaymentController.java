package com.campusgo.controller;

import com.campusgo.dto.PaymentOrderResponse;
import com.campusgo.dto.PaymentVerificationRequest;
import com.campusgo.dto.PaymentVerificationResponse;
import com.campusgo.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@PreAuthorize("hasRole('STUDENT')")
public class PaymentController {
    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/orders/{orderId}")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentOrderResponse createPaymentOrder(@PathVariable Long orderId, Authentication auth) {
        return paymentService.createProviderOrder(auth.getName(), orderId);
    }

    @PostMapping("/verify")
    public PaymentVerificationResponse verify(@Valid @RequestBody PaymentVerificationRequest request,
                                              Authentication auth) {
        return paymentService.verify(auth.getName(), request);
    }
}
