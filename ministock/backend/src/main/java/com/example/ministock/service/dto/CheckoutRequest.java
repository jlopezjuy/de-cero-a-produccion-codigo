package com.example.ministock.service.dto;

import com.example.ministock.domain.enumeration.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * What a seller sends to charge a sale. There is no seller, price, total or status here: the seller comes from the
 * token, the price from the product and the total from both.
 */
public record CheckoutRequest(Long customerId, @NotNull PaymentMethod paymentMethod, @NotEmpty @Size(max = 500) @Valid List<Line> items) {
    /** The limits keep the sum of repeated lines far from overflowing an int. */
    public record Line(@NotNull Long productId, @NotNull @Min(1) @Max(100_000) Integer quantity) {}
}
