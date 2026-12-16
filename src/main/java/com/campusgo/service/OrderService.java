package com.campusgo.service;

import com.campusgo.dto.OrderCreateRequest;
import com.campusgo.dto.OrderResponse;
import com.campusgo.entity.*;
import com.campusgo.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class OrderService {
    private static final List<OrderStatus> UNPAID = List.of(OrderStatus.PLACED, OrderStatus.ACCEPTED);
    private final OrderRepository orders;
    private final UserRepository users;
    private final StudentRepository students;
    private final VendorRepository vendors;
    private final MenuItemRepository menuItems;

    public OrderService(OrderRepository orders, UserRepository users, StudentRepository students,
                        VendorRepository vendors, MenuItemRepository menuItems) {
        this.orders = orders;
        this.users = users;
        this.students = students;
        this.vendors = vendors;
        this.menuItems = menuItems;
    }

    @Transactional
    public OrderResponse place(String email, OrderCreateRequest request) {
        User student = users.findByEmailForUpdate(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (student.getRole() != Role.STUDENT || !students.existsByUserId(student.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only registered students can place orders");
        }
        if (orders.countByStudentIdAndStatusIn(student.getId(), UNPAID) >= 3) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already have 3 unpaid orders");
        }

        Vendor vendor = vendors.findById(request.vendorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vendor not found"));
        if (!vendor.isOpen()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This vendor is closed");
        }

        Order order = new Order();
        order.setStudent(student);
        order.setVendor(vendor);
        order.setCustomerNotes(request.customerNotes());
        long total = 0;
        List<OrderItem> snapshotItems = new ArrayList<>();
        for (OrderCreateRequest.OrderLineRequest line : request.items()) {
            MenuItem menuItem = menuItems.findById(line.menuItemId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Menu item not found: " + line.menuItemId()));
            if (!menuItem.getVendor().getId().equals(vendor.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "All items must belong to the selected vendor");
            }
            if (!menuItem.isAvailable()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Menu item is unavailable: " + menuItem.getName());
            }
            try {
                total = Math.addExact(total, Math.multiplyExact((long) menuItem.getPricePaise(), line.quantity()));
            } catch (ArithmeticException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order total is too large");
            }
            OrderItem snapshot = new OrderItem();
            snapshot.setMenuItem(menuItem);
            snapshot.setItemName(menuItem.getName());
            snapshot.setUnitPricePaise(menuItem.getPricePaise());
            snapshot.setQuantity(line.quantity());
            snapshotItems.add(snapshot);
        }
        if (total > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order total exceeds the supported limit");
        }
        order.setTotalPaise((int) total);
        snapshotItems.forEach(order::addItem);
        return OrderResponse.from(orders.saveAndFlush(order));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list(String email, Role role) {
        List<Order> results = switch (role) {
            case STUDENT -> orders.findStudentHistory(email);
            case VENDOR -> orders.findVendorQueue(email);
            default -> throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Teachers do not have an order queue");
        };
        return results.stream().map(OrderResponse::from).toList();
    }

    @Transactional
    public OrderResponse changeStatus(String email, Role role, Long orderId, OrderStatus requested, String reason) {
        Order order = orders.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        OffsetDateTime now = OffsetDateTime.now();

        if (role == Role.STUDENT) {
            if (!order.getStudent().getEmail().equals(email)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This is not your order");
            }
            if (requested != OrderStatus.CANCELLED ||
                    (order.getStatus() != OrderStatus.PLACED && order.getStatus() != OrderStatus.ACCEPTED)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Students may cancel only PLACED or ACCEPTED orders");
            }
            order.setStatus(OrderStatus.CANCELLED);
            order.setCancelledAt(now);
        } else if (role == Role.VENDOR) {
            if (!order.getVendor().getUser().getEmail().equals(email)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This is not your vendor order");
            }
            switch (requested) {
                case ACCEPTED -> {
                    requireStatus(order, OrderStatus.PLACED);
                    order.setAcceptedAt(now);
                }
                case REJECTED -> {
                    requireStatus(order, OrderStatus.PLACED);
                    if (reason == null || reason.isBlank()) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A rejection reason is required");
                    }
                    order.setRejectionReason(reason.trim());
                }
                case READY -> {
                    requireStatus(order, OrderStatus.PAID);
                    order.setReadyAt(now);
                }
                case COLLECTED -> {
                    requireStatus(order, OrderStatus.READY);
                    order.setCollectedAt(now);
                }
                default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Vendors may accept, reject, mark READY, or mark COLLECTED; payment status is system-managed");
            }
            order.setStatus(requested);
        } else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Role cannot change order status");
        }
        return OrderResponse.from(order);
    }

    private void requireStatus(Order order, OrderStatus expected) {
        if (order.getStatus() != expected) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot change order from " + order.getStatus() + "; expected " + expected);
        }
    }
}
