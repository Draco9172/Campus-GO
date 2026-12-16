package com.campusgo.controller;

import com.campusgo.dto.VendorResponse;
import com.campusgo.repository.VendorRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/vendors")
public class VendorController {
    private final VendorRepository vendors;

    public VendorController(VendorRepository vendors) {
        this.vendors = vendors;
    }

    @GetMapping
    public List<VendorResponse> listVendors() {
        return vendors.findAll().stream().map(VendorResponse::from)
                .sorted(Comparator.comparing(VendorResponse::name, String.CASE_INSENSITIVE_ORDER)).toList();
    }
}
