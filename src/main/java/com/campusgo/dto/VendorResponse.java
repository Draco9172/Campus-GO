package com.campusgo.dto;

import com.campusgo.entity.Vendor;

public record VendorResponse(Long id, String name, boolean open) {
    public static VendorResponse from(Vendor vendor) {
        return new VendorResponse(vendor.getId(), vendor.getName(), vendor.isOpen());
    }
}
