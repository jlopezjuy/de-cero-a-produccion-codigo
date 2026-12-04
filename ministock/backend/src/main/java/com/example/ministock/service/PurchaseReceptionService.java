package com.example.ministock.service;

import com.example.ministock.domain.Purchase;
import com.example.ministock.domain.PurchaseItem;
import com.example.ministock.domain.User;
import com.example.ministock.domain.enumeration.MovementType;
import com.example.ministock.domain.enumeration.PurchaseStatus;
import com.example.ministock.repository.PurchaseItemRepository;
import com.example.ministock.repository.PurchaseRepository;
import com.example.ministock.service.dto.PurchaseDTO;
import com.example.ministock.service.mapper.PurchaseMapper;
import java.time.Instant;
import java.util.Comparator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * RF6: receiving a draft purchase adds every item's quantity to the stock and marks the purchase RECEIVED.
 * A purchase can be received once, and a received purchase can no longer be edited.
 */
@Service
@Transactional
public class PurchaseReceptionService {

    private final StockOperations operations;
    private final StockLedger ledger;
    private final PurchaseRepository purchaseRepository;
    private final PurchaseItemRepository purchaseItemRepository;
    private final PurchaseMapper purchaseMapper;

    PurchaseReceptionService(
        StockOperations operations,
        StockLedger ledger,
        PurchaseRepository purchaseRepository,
        PurchaseItemRepository purchaseItemRepository,
        PurchaseMapper purchaseMapper
    ) {
        this.operations = operations;
        this.ledger = ledger;
        this.purchaseRepository = purchaseRepository;
        this.purchaseItemRepository = purchaseItemRepository;
        this.purchaseMapper = purchaseMapper;
    }

    public PurchaseDTO receive(Long purchaseId) {
        Purchase purchase = purchaseRepository
            .findById(purchaseId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Purchase " + purchaseId + " does not exist."));
        if (purchase.getStatus() != PurchaseStatus.DRAFT) {
            throw new StockConflictException("purchasenotdraft", "Purchase " + purchaseId + " is " + purchase.getStatus() + ": only a draft can be received.");
        }
        User by = operations.currentUser().orElse(null);
        purchaseItemRepository
            .findByPurchaseId(purchaseId)
            .stream()
            .sorted(Comparator.comparing(item -> item.getProduct().getId()))
            .forEach((PurchaseItem item) ->
                ledger.move(item.getProduct(), MovementType.PURCHASE, item.getQuantity(), "Purchase #" + purchaseId, by)
            );
        purchase.setStatus(PurchaseStatus.RECEIVED);
        purchase.setReceivedAt(Instant.now());
        return purchaseMapper.toDto(purchaseRepository.save(purchase));
    }
}
