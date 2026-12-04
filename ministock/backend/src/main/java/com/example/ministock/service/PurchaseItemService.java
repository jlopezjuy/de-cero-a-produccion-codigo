package com.example.ministock.service;

import com.example.ministock.domain.PurchaseItem;
import com.example.ministock.domain.enumeration.PurchaseStatus;
import com.example.ministock.repository.ProductRepository;
import com.example.ministock.repository.PurchaseRepository;
import com.example.ministock.repository.PurchaseItemRepository;
import com.example.ministock.service.dto.PurchaseItemDTO;
import com.example.ministock.service.mapper.PurchaseItemMapper;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.example.ministock.domain.PurchaseItem}.
 */
@Service
@Transactional
public class PurchaseItemService {

    private static final Logger LOG = LoggerFactory.getLogger(PurchaseItemService.class);

    private final PurchaseItemRepository purchaseItemRepository;

    private final PurchaseItemMapper purchaseItemMapper;

    private final PurchaseRepository purchaseRepository;

    private final ProductRepository productRepository;

    public PurchaseItemService(
        PurchaseItemRepository purchaseItemRepository,
        PurchaseItemMapper purchaseItemMapper,
        PurchaseRepository purchaseRepository,
        ProductRepository productRepository
    ) {
        this.productRepository = productRepository;
        this.purchaseRepository = purchaseRepository;
        this.purchaseItemRepository = purchaseItemRepository;
        this.purchaseItemMapper = purchaseItemMapper;
    }

    /**
     * Save a purchaseItem.
     *
     * @param purchaseItemDTO the entity to save.
     * @return the persisted entity.
     */
    public PurchaseItemDTO save(PurchaseItemDTO purchaseItemDTO) {
        LOG.debug("Request to save PurchaseItem : {}", purchaseItemDTO);
        requireDraft(purchaseItemDTO.getPurchase().getId());
        PurchaseItem purchaseItem = purchaseItemMapper.toEntity(purchaseItemDTO);
        purchaseItem.setProduct(productRepository.getReferenceById(purchaseItemDTO.getProduct().getId()));
        purchaseItem = purchaseItemRepository.save(purchaseItem);
        return purchaseItemMapper.toDto(purchaseItem);
    }

    /**
     * Update a purchaseItem.
     *
     * @param purchaseItemDTO the entity to save.
     * @return the persisted entity.
     */
    public PurchaseItemDTO update(PurchaseItemDTO purchaseItemDTO) {
        LOG.debug("Request to update PurchaseItem : {}", purchaseItemDTO);
        // RF6: both the purchase the item is in and the one it is moving to must still be drafts.
        requireDraft(purchaseItemRepository.findById(purchaseItemDTO.getId()).orElseThrow().getPurchase().getId());
        requireDraft(purchaseItemDTO.getPurchase().getId());
        PurchaseItem purchaseItem = purchaseItemMapper.toEntity(purchaseItemDTO);
        purchaseItem.setProduct(productRepository.getReferenceById(purchaseItemDTO.getProduct().getId()));
        purchaseItem = purchaseItemRepository.save(purchaseItem);
        return purchaseItemMapper.toDto(purchaseItem);
    }

    /**
     * Partially update a purchaseItem.
     *
     * @param purchaseItemDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<PurchaseItemDTO> partialUpdate(PurchaseItemDTO purchaseItemDTO) {
        LOG.debug("Request to partially update PurchaseItem : {}", purchaseItemDTO);

        return purchaseItemRepository
            .findById(purchaseItemDTO.getId())
            .map(existingPurchaseItem -> {
                requireDraft(existingPurchaseItem.getPurchase().getId());
                purchaseItemMapper.partialUpdate(existingPurchaseItem, purchaseItemDTO);

                return existingPurchaseItem;
            })
            .map(purchaseItemRepository::save)
            .map(purchaseItemMapper::toDto);
    }

    /**
     * Get all the purchaseItems.
     *
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public List<PurchaseItemDTO> findAll() {
        LOG.debug("Request to get all PurchaseItems");
        return purchaseItemRepository.findAll().stream().map(purchaseItemMapper::toDto).collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get all the purchaseItems with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    public List<PurchaseItemDTO> findAllWithEagerRelationships() {
        return purchaseItemRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(purchaseItemMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get one purchaseItem by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<PurchaseItemDTO> findOne(Long id) {
        LOG.debug("Request to get PurchaseItem : {}", id);
        return purchaseItemRepository.findOneWithEagerRelationships(id).map(purchaseItemMapper::toDto);
    }

    /**
     * Delete the purchaseItem by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete PurchaseItem : {}", id);
        purchaseItemRepository.findById(id).ifPresent(item -> requireDraft(item.getPurchase().getId()));
        purchaseItemRepository.deleteById(id);
    }

    /** RF6: a received purchase already moved the stock, so its items are frozen. */
    private void requireDraft(Long purchaseId) {
        purchaseRepository
            .findById(purchaseId)
            .filter(purchase -> purchase.getStatus() != PurchaseStatus.DRAFT)
            .ifPresent(purchase -> {
                throw new StockConflictException("purchasenotdraft", "Purchase " + purchaseId + " is " + purchase.getStatus() + ": its items cannot change.");
            });
    }
}
