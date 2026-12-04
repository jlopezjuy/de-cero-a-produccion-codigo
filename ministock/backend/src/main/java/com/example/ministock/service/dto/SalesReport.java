package com.example.ministock.service.dto;

import com.example.ministock.domain.enumeration.PaymentMethod;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * CU7: completed sales in a period, in total, by payment method and by seller. Cancelled sales are not counted.
 */
public record SalesReport(
    Instant from,
    Instant to,
    long count,
    BigDecimal total,
    List<PaymentMethodTotal> byPaymentMethod,
    List<SellerTotal> bySeller
) {
    public record PaymentMethodTotal(PaymentMethod paymentMethod, long count, BigDecimal total) {}

    public record SellerTotal(String seller, long count, BigDecimal total) {}
}
