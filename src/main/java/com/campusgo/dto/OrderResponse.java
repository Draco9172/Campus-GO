package com.campusgo.dto;

import com.campusgo.entity.Order;
import com.campusgo.entity.OrderItem;
import com.campusgo.entity.OrderStatus;
import java.time.OffsetDateTime;
import java.util.List;

public record OrderResponse(Long id, Long vendorId, String vendorName, String studentEmail,
                            OrderStatus status, Integer totalPaise, String customerNotes,
                            String rejectionReason, OffsetDateTime placedAt, OffsetDateTime acceptedAt,
                            OffsetDateTime paidAt, OffsetDateTime readyAt, OffsetDateTime collectedAt,
                            OffsetDateTime cancelledAt, List<Item> items) {
    public record Item(Long menuItemId, String name, Integer unitPricePaise, Integer quantity) {
        static Item from(OrderItem item) {
            return new Item(item.getMenuItem() == null ? null : item.getMenuItem().getId(),
                    item.getItemName(), item.getUnitPricePaise(), item.getQuantity());
        }
    }
    public static OrderResponse from(Order order) {
        return new OrderResponse(order.getId(), order.getVendor().getId(), order.getVendor().getName(),
                order.getStudent().getEmail(), order.getStatus(), order.getTotalPaise(), order.getCustomerNotes(),
                order.getRejectionReason(), order.getPlacedAt(), order.getAcceptedAt(), order.getPaidAt(),
                order.getReadyAt(), order.getCollectedAt(), order.getCancelledAt(),
                order.getItems().stream().map(Item::from).toList());
    }
}
