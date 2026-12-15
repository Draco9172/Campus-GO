package com.campusgo.dto;

import com.campusgo.entity.MenuItem;

public record MenuItemResponse(Long id, Long vendorId, String name, String description,
                               String category, Integer pricePaise, boolean available) {
    public static MenuItemResponse from(MenuItem item) {
        return new MenuItemResponse(item.getId(), item.getVendor().getId(), item.getName(),
                item.getDescription(), item.getCategory(), item.getPricePaise(), item.isAvailable());
    }
}
