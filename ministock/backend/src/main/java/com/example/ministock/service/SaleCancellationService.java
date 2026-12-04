package com.example.ministock.service;

import com.example.ministock.domain.Sale;
import com.example.ministock.domain.SaleItem;
import com.example.ministock.domain.User;
import com.example.ministock.domain.enumeration.MovementType;
import com.example.ministock.domain.enumeration.SaleStatus;
import com.example.ministock.repository.SaleItemRepository;
import com.example.ministock.repository.SaleRepository;
import com.example.ministock.service.dto.SaleDTO;
import com.example.ministock.service.mapper.SaleMapper;
import java.util.Comparator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * RF5: cancelling a completed sale gives every item's stock back, with SALE_CANCELLATION movements. A sale can be
 * cancelled once.
 */
@Service
@Transactional
public class SaleCancellationService {

    private final StockOperations operations;
    private final StockLedger ledger;
    private final SaleRepository saleRepository;
    private final SaleItemRepository saleItemRepository;
    private final SaleMapper saleMapper;

    SaleCancellationService(
        StockOperations operations,
        StockLedger ledger,
        SaleRepository saleRepository,
        SaleItemRepository saleItemRepository,
        SaleMapper saleMapper
    ) {
        this.operations = operations;
        this.ledger = ledger;
        this.saleRepository = saleRepository;
        this.saleItemRepository = saleItemRepository;
        this.saleMapper = saleMapper;
    }

    public SaleDTO cancel(Long saleId) {
        Sale sale = saleRepository
            .findById(saleId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sale " + saleId + " does not exist."));
        if (sale.getStatus() != SaleStatus.COMPLETED) {
            throw new StockConflictException("salenotcompleted", "Sale " + saleId + " is " + sale.getStatus() + ": only a completed sale can be cancelled.");
        }
        User by = operations.currentUser().orElse(null);
        saleItemRepository
            .findBySaleId(saleId)
            .stream()
            .sorted(Comparator.comparing(item -> item.getProduct().getId()))
            .forEach((SaleItem item) ->
                ledger.move(item.getProduct(), MovementType.SALE_CANCELLATION, item.getQuantity(), "Cancellation of sale #" + saleId, by)
            );
        sale.setStatus(SaleStatus.CANCELLED);
        return saleMapper.toDto(saleRepository.save(sale));
    }
}
