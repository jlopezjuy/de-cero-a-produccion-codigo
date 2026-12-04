package com.example.ministock.service;

import com.example.ministock.domain.PurchaseItem;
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

    public PurchaseItemService(PurchaseItemRepository purchaseItemRepository, PurchaseItemMapper purchaseItemMapper) {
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
        PurchaseItem purchaseItem = purchaseItemMapper.toEntity(purchaseItemDTO);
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
        PurchaseItem purchaseItem = purchaseItemMapper.toEntity(purchaseItemDTO);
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
        purchaseItemRepository.deleteById(id);
    }
}
