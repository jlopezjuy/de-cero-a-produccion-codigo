package com.example.ministock.service;

import com.example.ministock.domain.SaleItem;
import com.example.ministock.repository.SaleItemRepository;
import com.example.ministock.service.dto.SaleItemDTO;
import com.example.ministock.service.mapper.SaleItemMapper;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.example.ministock.domain.SaleItem}.
 */
@Service
@Transactional
public class SaleItemService {

    private static final Logger LOG = LoggerFactory.getLogger(SaleItemService.class);

    private final SaleItemRepository saleItemRepository;

    private final SaleItemMapper saleItemMapper;

    public SaleItemService(SaleItemRepository saleItemRepository, SaleItemMapper saleItemMapper) {
        this.saleItemRepository = saleItemRepository;
        this.saleItemMapper = saleItemMapper;
    }

    /**
     * Save a saleItem.
     *
     * @param saleItemDTO the entity to save.
     * @return the persisted entity.
     */
    public SaleItemDTO save(SaleItemDTO saleItemDTO) {
        LOG.debug("Request to save SaleItem : {}", saleItemDTO);
        SaleItem saleItem = saleItemMapper.toEntity(saleItemDTO);
        saleItem = saleItemRepository.save(saleItem);
        return saleItemMapper.toDto(saleItem);
    }

    /**
     * Update a saleItem.
     *
     * @param saleItemDTO the entity to save.
     * @return the persisted entity.
     */
    public SaleItemDTO update(SaleItemDTO saleItemDTO) {
        LOG.debug("Request to update SaleItem : {}", saleItemDTO);
        SaleItem saleItem = saleItemMapper.toEntity(saleItemDTO);
        saleItem = saleItemRepository.save(saleItem);
        return saleItemMapper.toDto(saleItem);
    }

    /**
     * Partially update a saleItem.
     *
     * @param saleItemDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<SaleItemDTO> partialUpdate(SaleItemDTO saleItemDTO) {
        LOG.debug("Request to partially update SaleItem : {}", saleItemDTO);

        return saleItemRepository
            .findById(saleItemDTO.getId())
            .map(existingSaleItem -> {
                saleItemMapper.partialUpdate(existingSaleItem, saleItemDTO);

                return existingSaleItem;
            })
            .map(saleItemRepository::save)
            .map(saleItemMapper::toDto);
    }

    /**
     * Get all the saleItems.
     *
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public List<SaleItemDTO> findAll() {
        LOG.debug("Request to get all SaleItems");
        return saleItemRepository.findAll().stream().map(saleItemMapper::toDto).collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get all the saleItems with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    public List<SaleItemDTO> findAllWithEagerRelationships() {
        return saleItemRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(saleItemMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get one saleItem by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<SaleItemDTO> findOne(Long id) {
        LOG.debug("Request to get SaleItem : {}", id);
        return saleItemRepository.findOneWithEagerRelationships(id).map(saleItemMapper::toDto);
    }

    /**
     * Delete the saleItem by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete SaleItem : {}", id);
        saleItemRepository.deleteById(id);
    }
}
