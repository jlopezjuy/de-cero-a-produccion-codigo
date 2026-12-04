package com.example.ministock.service;

import com.example.ministock.domain.Product;
import com.example.ministock.domain.enumeration.MovementType;
import com.example.ministock.service.dto.StockAdjustmentRequest;
import com.example.ministock.service.dto.StockMovementDTO;
import com.example.ministock.service.mapper.StockMovementMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * CU5: a manual stock change with a reason (breakage, a count). It cannot take the stock below zero.
 */
@Service
@Transactional
public class StockAdjustmentService {

    private final StockOperations operations;
    private final StockLedger ledger;
    private final StockMovementMapper stockMovementMapper;

    StockAdjustmentService(StockOperations operations, StockLedger ledger, StockMovementMapper stockMovementMapper) {
        this.operations = operations;
        this.ledger = ledger;
        this.stockMovementMapper = stockMovementMapper;
    }

    public StockMovementDTO adjust(StockAdjustmentRequest request) {
        Product product = operations.product(request.productId());
        return stockMovementMapper.toDto(
            ledger.move(product, MovementType.ADJUSTMENT, request.quantity(), request.reason().strip(), operations.currentUser().orElse(null))
        );
    }
}
