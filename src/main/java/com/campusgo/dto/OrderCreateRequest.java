package com.campusgo.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record OrderCreateRequest(
        @NotNull @Positive Long vendorId,
        @NotEmpty @Size(max = 30) List<@Valid OrderLineRequest> items,
        @Size(max = 1000) String customerNotes) {
    public record OrderLineRequest(@NotNull @Positive Long menuItemId,
                                   @NotNull @Positive Integer quantity) {}
}
