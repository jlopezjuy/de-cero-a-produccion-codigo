package com.example.ministock.service.dto;

import com.example.ministock.domain.enumeration.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * What a seller sends to charge a sale. There is no seller, price, total or status here: the seller comes from the
 * token, the price from the product and the total from both.
 */
public record CheckoutRequest(Long customerId, @NotNull PaymentMethod paymentMethod, @NotEmpty @Valid List<Line> items) {
    public record Line(@NotNull Long productId, @NotNull @Min(1) Integer quantity) {}
}
