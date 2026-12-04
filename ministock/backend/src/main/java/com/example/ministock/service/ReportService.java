package com.example.ministock.service;

import com.example.ministock.domain.enumeration.PaymentMethod;
import com.example.ministock.repository.ProductRepository;
import com.example.ministock.repository.SaleRepository;
import com.example.ministock.service.dto.ProductDTO;
import com.example.ministock.service.dto.SalesReport;
import com.example.ministock.service.mapper.ProductMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * CU6 and CU7: the two reports.
 */
@Service
@Transactional(readOnly = true)
public class ReportService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final SaleRepository saleRepository;

    ReportService(ProductRepository productRepository, ProductMapper productMapper, SaleRepository saleRepository) {
        this.productRepository = productRepository;
        this.productMapper = productMapper;
        this.saleRepository = saleRepository;
    }

    public List<ProductDTO> lowStock() {
        return productRepository.findLowStock().stream().map(productMapper::toDto).toList();
    }

    /** Sales from {@code from} (included) to {@code to} (excluded). */
    public SalesReport sales(Instant from, Instant to) {
        if (!from.isBefore(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The period must start before it ends.");
        }
        List<SalesReport.PaymentMethodTotal> byPaymentMethod = saleRepository
            .totalsByPaymentMethod(from, to)
            .stream()
            .map(row -> new SalesReport.PaymentMethodTotal((PaymentMethod) row[0], (Long) row[1], (BigDecimal) row[2]))
            .toList();
        List<SalesReport.SellerTotal> bySeller = saleRepository
            .totalsBySeller(from, to)
            .stream()
            .map(row -> new SalesReport.SellerTotal((String) row[0], (Long) row[1], (BigDecimal) row[2]))
            .toList();
        long count = byPaymentMethod.stream().mapToLong(SalesReport.PaymentMethodTotal::count).sum();
        BigDecimal total = byPaymentMethod.stream().map(SalesReport.PaymentMethodTotal::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new SalesReport(from, to, count, total, byPaymentMethod, bySeller);
    }
}
