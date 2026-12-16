package com.campusgo.service;

import com.campusgo.dto.PaymentOrderResponse;
import com.campusgo.dto.PaymentVerificationRequest;
import com.campusgo.dto.PaymentVerificationResponse;
import com.campusgo.entity.Order;
import com.campusgo.entity.OrderStatus;
import com.campusgo.repository.OrderRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;

@Service
public class PaymentService {
    private final OrderRepository orders;
    private final RazorpayGateway razorpay;
    private final ApplicationEventPublisher events;

    public PaymentService(OrderRepository orders, RazorpayGateway razorpay, ApplicationEventPublisher events) {
        this.orders = orders;
        this.razorpay = razorpay;
        this.events = events;
    }

    @Transactional
    public PaymentOrderResponse createProviderOrder(String studentEmail, Long orderId) {
        Order order = orders.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        requireOwner(order, studentEmail);
        if (order.getStatus() != OrderStatus.ACCEPTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment is available only for ACCEPTED orders");
        }
        if (order.getTotalPaise() == null || order.getTotalPaise() <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A payment requires a positive order total");
        }
        String providerOrderId = order.getRazorpayOrderId();
        if (providerOrderId == null) {
            providerOrderId = razorpay.createOrder(order.getId(), order.getTotalPaise());
            order.setRazorpayOrderId(providerOrderId);
            orders.flush();
        }
        return new PaymentOrderResponse(order.getId(), providerOrderId, razorpay.keyId(),
                order.getTotalPaise(), "INR");
    }

    @Transactional
    public PaymentVerificationResponse verify(String studentEmail, PaymentVerificationRequest request) {
        if (!razorpay.verifyCheckoutSignature(request.razorpayOrderId(), request.razorpayPaymentId(),
                request.razorpaySignature())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Razorpay signature");
        }

        Order initial = orders.findByRazorpayOrderId(request.razorpayOrderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment order not found"));
        requireOwner(initial, studentEmail);

        RazorpayGateway.CapturedPayment payment = razorpay.fetchPayment(request.razorpayPaymentId());
        if (!request.razorpayPaymentId().equals(payment.id())
                || !request.razorpayOrderId().equals(payment.orderId())
                || payment.amountPaise() != initial.getTotalPaise()
                || !"INR".equals(payment.currency())
                || !"captured".equalsIgnoreCase(payment.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Payment is not captured for this order or its amount does not match");
        }

        Order order = orders.findByIdForUpdate(initial.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        requireOwner(order, studentEmail);
        if (!request.razorpayOrderId().equals(order.getRazorpayOrderId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment order no longer matches this campus order");
        }
        if (order.getStatus() == OrderStatus.PAID) {
            if (request.razorpayPaymentId().equals(order.getRazorpayPaymentId())) {
                return new PaymentVerificationResponse(order.getId(), order.getStatus(), "Payment already verified");
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A different payment is already recorded");
        }
        if (order.getStatus() != OrderStatus.ACCEPTED && order.getStatus() != OrderStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order cannot be paid in its current state");
        }

        boolean latePayment = order.getStatus() == OrderStatus.CANCELLED;
        order.setStatus(OrderStatus.PAID); // A verified captured payment wins a cancellation race.
        order.setPaidAt(OffsetDateTime.now());
        order.setRazorpayPaymentId(payment.id());
        orders.flush();
        events.publishEvent(new PaymentCapturedEvent(order.getId(), order.getVendor().getUser().getEmail(),
                order.getVendor().getName(), order.getTotalPaise(), latePayment));
        return new PaymentVerificationResponse(order.getId(), OrderStatus.PAID,
                latePayment ? "Captured payment verified; payment took precedence over cancellation" : "Payment verified");
    }

    private void requireOwner(Order order, String email) {
        if (!order.getStudent().getEmail().equals(email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This is not your order");
        }
    }
}
