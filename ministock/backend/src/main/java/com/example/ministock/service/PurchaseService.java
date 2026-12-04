package com.example.ministock.service;

import com.example.ministock.domain.Purchase;
import com.example.ministock.domain.enumeration.PurchaseStatus;
import java.time.Instant;
import com.example.ministock.repository.PurchaseRepository;
import com.example.ministock.service.dto.PurchaseDTO;
import com.example.ministock.service.mapper.PurchaseMapper;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.example.ministock.domain.Purchase}.
 */
@Service
@Transactional
public class PurchaseService {

    private static final Logger LOG = LoggerFactory.getLogger(PurchaseService.class);

    private final PurchaseRepository purchaseRepository;

    private final PurchaseMapper purchaseMapper;

    public PurchaseService(PurchaseRepository purchaseRepository, PurchaseMapper purchaseMapper) {
        this.purchaseRepository = purchaseRepository;
        this.purchaseMapper = purchaseMapper;
    }

    /**
     * Save a purchase.
     *
     * @param purchaseDTO the entity to save.
     * @return the persisted entity.
     */
    public PurchaseDTO save(PurchaseDTO purchaseDTO) {
        LOG.debug("Request to save Purchase : {}", purchaseDTO);
        Purchase purchase = purchaseMapper.toEntity(purchaseDTO);
        // RF6: a purchase is born a draft; only "receive" moves it forward.
        purchase.setStatus(PurchaseStatus.DRAFT);
        purchase.setReceivedAt(null);
        purchase = purchaseRepository.save(purchase);
        return purchaseMapper.toDto(purchase);
    }

    /**
     * Update a purchase.
     *
     * @param purchaseDTO the entity to save.
     * @return the persisted entity.
     */
    public PurchaseDTO update(PurchaseDTO purchaseDTO) {
        LOG.debug("Request to update Purchase : {}", purchaseDTO);
        Purchase existing = requireDraft(purchaseDTO.getId());
        Purchase purchase = purchaseMapper.toEntity(purchaseDTO);
        purchase.setStatus(existing.getStatus());
        purchase.setReceivedAt(existing.getReceivedAt());
        purchase = purchaseRepository.save(purchase);
        return purchaseMapper.toDto(purchase);
    }

    /**
     * Partially update a purchase.
     *
     * @param purchaseDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<PurchaseDTO> partialUpdate(PurchaseDTO purchaseDTO) {
        LOG.debug("Request to partially update Purchase : {}", purchaseDTO);

        requireDraft(purchaseDTO.getId());
        return purchaseRepository
            .findById(purchaseDTO.getId())
            .map(existingPurchase -> {
                PurchaseStatus status = existingPurchase.getStatus();
                Instant receivedAt = existingPurchase.getReceivedAt();
                purchaseMapper.partialUpdate(existingPurchase, purchaseDTO);
                existingPurchase.setStatus(status);
                existingPurchase.setReceivedAt(receivedAt);

                return existingPurchase;
            })
            .map(purchaseRepository::save)
            .map(purchaseMapper::toDto);
    }

    /**
     * Get all the purchases.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<PurchaseDTO> findAll(Pageable pageable) {
        LOG.debug("Request to get all Purchases");
        return purchaseRepository.findAll(pageable).map(purchaseMapper::toDto);
    }

    /**
     * Get all the purchases with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    public Page<PurchaseDTO> findAllWithEagerRelationships(Pageable pageable) {
        return purchaseRepository.findAllWithEagerRelationships(pageable).map(purchaseMapper::toDto);
    }

    /**
     * Get one purchase by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<PurchaseDTO> findOne(Long id) {
        LOG.debug("Request to get Purchase : {}", id);
        return purchaseRepository.findOneWithEagerRelationships(id).map(purchaseMapper::toDto);
    }

    /**
     * Delete the purchase by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete Purchase : {}", id);
        purchaseRepository.findById(id).ifPresent(purchase -> requireDraft(purchase.getId()));
        purchaseRepository.deleteById(id);
    }

    /** RF6: a received purchase already moved the stock, so it can no longer be edited or deleted. */
    private Purchase requireDraft(Long id) {
        Purchase purchase = purchaseRepository.findById(id).orElseThrow();
        if (purchase.getStatus() != PurchaseStatus.DRAFT) {
            throw new StockConflictException("purchasenotdraft", "Purchase " + id + " is " + purchase.getStatus() + ": only a draft can be changed.");
        }
        return purchase;
    }
}
