package com.example.ministock.service;

import com.example.ministock.domain.Product;
import com.example.ministock.domain.StockMovement;
import com.example.ministock.domain.User;
import com.example.ministock.domain.enumeration.MovementType;
import com.example.ministock.repository.ProductRepository;
import com.example.ministock.repository.StockMovementRepository;
import java.time.Instant;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The only place where a product's stock changes (RF1, RF2). Every change leaves a {@link StockMovement} with the
 * resulting stock, and the stock never goes below zero. It joins the caller's transaction, so a sale, a cancellation,
 * a reception or an adjustment either keeps all its movements or none.
 */
@Component
@Transactional(propagation = Propagation.MANDATORY)
public class StockLedger {

    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;

    public StockLedger(ProductRepository productRepository, StockMovementRepository stockMovementRepository) {
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
    }

    /**
     * Adds {@code delta} (negative to take out) to the product's stock and records why.
     *
     * @throws StockConflictException when the result would be negative
     */
    public StockMovement move(Product product, MovementType type, int delta, String note, User by) {
        int after = product.getStock() + delta;
        if (after < 0) {
            throw new StockConflictException(
                "insufficientstock",
                "Not enough stock of " + product.getSku() + ": " + product.getStock() + " available, " + (-delta) + " requested."
            );
        }
        product.setStock(after);
        // Flushing here makes a lost race on the optimistic lock fail now, before anything else is written.
        productRepository.saveAndFlush(product);
        StockMovement movement = new StockMovement()
            .type(type)
            .quantity(delta)
            .stockAfter(after)
            .occurredAt(Instant.now())
            .note(note)
            .product(product)
            .createdBy(by);
        return stockMovementRepository.save(movement);
    }
}
