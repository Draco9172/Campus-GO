package com.campusgo.controller;

import com.campusgo.dto.MenuItemRequest;
import com.campusgo.dto.MenuItemResponse;
import com.campusgo.service.MenuService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/menu")
public class MenuController {
    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public List<MenuItemResponse> getMenu(@RequestParam Long vendorId) {
        return menuService.getMenu(vendorId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('VENDOR')")
    public MenuItemResponse create(@Valid @RequestBody MenuItemRequest request, Authentication authentication) {
        return menuService.create(authentication.getName(), request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('VENDOR')")
    public MenuItemResponse update(@PathVariable Long id, @Valid @RequestBody MenuItemRequest request,
                                   Authentication authentication) {
        return menuService.update(authentication.getName(), id, request);
    }

    @PatchMapping("/{id}/availability")
    @PreAuthorize("hasRole('VENDOR')")
    public MenuItemResponse setAvailability(@PathVariable Long id, @RequestBody Map<String, Boolean> request,
                                            Authentication authentication) {
        Boolean available = request.get("available");
        if (available == null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "available must be provided as a boolean");
        }
        return menuService.setAvailability(authentication.getName(), id, available);
    }
}
