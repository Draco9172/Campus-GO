package com.campusgo.service;

import com.campusgo.dto.MenuItemRequest;
import com.campusgo.dto.MenuItemResponse;
import com.campusgo.entity.MenuItem;
import com.campusgo.entity.Vendor;
import com.campusgo.repository.MenuItemRepository;
import com.campusgo.repository.VendorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class MenuService {
    private final MenuItemRepository menuItems;
    private final VendorRepository vendors;

    public MenuService(MenuItemRepository menuItems, VendorRepository vendors) {
        this.menuItems = menuItems;
        this.vendors = vendors;
    }

    @Transactional(readOnly = true)
    public List<MenuItemResponse> getMenu(Long vendorId) {
        requireVendor(vendorId);
        return menuItems.findByVendorId(vendorId).stream().map(MenuItemResponse::from).toList();
    }

    @Transactional
    public MenuItemResponse create(String email, MenuItemRequest request) {
        Vendor vendor = ownVendor(email);
        MenuItem item = new MenuItem(vendor, request.name(), request.pricePaise(), request.category());
        item.setDescription(request.description());
        return MenuItemResponse.from(menuItems.save(item));
    }

    @Transactional
    public MenuItemResponse update(String email, Long itemId, MenuItemRequest request) {
        MenuItem item = ownItem(email, itemId);
        item.setName(request.name());
        item.setDescription(request.description());
        item.setCategory(request.category());
        item.setPricePaise(request.pricePaise());
        return MenuItemResponse.from(item);
    }

    @Transactional
    public MenuItemResponse setAvailability(String email, Long itemId, boolean available) {
        MenuItem item = ownItem(email, itemId);
        item.setAvailable(available);
        return MenuItemResponse.from(item);
    }

    private Vendor ownVendor(String email) {
        return vendors.findByUserEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Vendor account not found"));
    }

    private MenuItem ownItem(String email, Long itemId) {
        MenuItem item = menuItems.findById(itemId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Menu item not found"));
        if (!item.getVendor().getUser().getEmail().equals(email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this menu item");
        }
        return item;
    }

    private void requireVendor(Long vendorId) {
        if (!vendors.existsById(vendorId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vendor not found");
        }
    }
}
