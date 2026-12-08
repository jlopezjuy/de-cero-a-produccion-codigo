package com.example.ministock.service.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * CU5: change the stock by hand, with a reason (breakage, a count). Quantity is the change: negative takes stock out.
 */
public record StockAdjustmentRequest(
    @NotNull Long productId,
    @NotNull @Min(-100_000) @Max(100_000) Integer quantity,
    @NotBlank @Size(max = 255) String reason
) {
    @AssertTrue(message = "must change the stock")
    public boolean isQuantityNonZero() {
        return quantity == null || quantity != 0;
    }
}
