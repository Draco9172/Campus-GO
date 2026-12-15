package com.campusgo.controller;

import com.campusgo.dto.OrderCreateRequest;
import com.campusgo.dto.OrderResponse;
import com.campusgo.dto.OrderStatusRequest;
import com.campusgo.entity.Role;
import com.campusgo.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('STUDENT')")
    public OrderResponse place(@Valid @RequestBody OrderCreateRequest request, Authentication auth) {
        return orderService.place(auth.getName(), request);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('STUDENT', 'VENDOR')")
    public List<OrderResponse> list(Authentication auth) {
        Role role = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_VENDOR"))
                ? Role.VENDOR : Role.STUDENT;
        return orderService.list(auth.getName(), role);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('STUDENT', 'VENDOR')")
    public OrderResponse changeStatus(@PathVariable Long id, @Valid @RequestBody OrderStatusRequest request,
                                      Authentication auth) {
        Role role = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_VENDOR"))
                ? Role.VENDOR : Role.STUDENT;
        return orderService.changeStatus(auth.getName(), role, id, request.status(), request.rejectionReason());
    }
}
