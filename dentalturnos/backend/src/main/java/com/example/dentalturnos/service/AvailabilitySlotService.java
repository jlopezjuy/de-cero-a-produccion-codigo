package com.example.dentalturnos.service;

import com.example.dentalturnos.domain.AvailabilitySlot;
import com.example.dentalturnos.repository.AvailabilitySlotRepository;
import com.example.dentalturnos.service.dto.AvailabilitySlotDTO;
import com.example.dentalturnos.service.mapper.AvailabilitySlotMapper;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.example.dentalturnos.domain.AvailabilitySlot}.
 */
@Service
@Transactional
public class AvailabilitySlotService {

    private static final Logger LOG = LoggerFactory.getLogger(AvailabilitySlotService.class);

    private final AvailabilitySlotRepository availabilitySlotRepository;

    private final AvailabilitySlotMapper availabilitySlotMapper;

    public AvailabilitySlotService(AvailabilitySlotRepository availabilitySlotRepository, AvailabilitySlotMapper availabilitySlotMapper) {
        this.availabilitySlotRepository = availabilitySlotRepository;
        this.availabilitySlotMapper = availabilitySlotMapper;
    }

    /**
     * Save a availabilitySlot.
     *
     * @param availabilitySlotDTO the entity to save.
     * @return the persisted entity.
     */
    public AvailabilitySlotDTO save(AvailabilitySlotDTO availabilitySlotDTO) {
        LOG.debug("Request to save AvailabilitySlot : {}", availabilitySlotDTO);
        AvailabilitySlot availabilitySlot = availabilitySlotMapper.toEntity(availabilitySlotDTO);
        requireEndAfterStart(availabilitySlot);
        availabilitySlot = availabilitySlotRepository.save(availabilitySlot);
        return availabilitySlotMapper.toDto(availabilitySlot);
    }

    /**
     * Update a availabilitySlot.
     *
     * @param availabilitySlotDTO the entity to save.
     * @return the persisted entity.
     */
    public AvailabilitySlotDTO update(AvailabilitySlotDTO availabilitySlotDTO) {
        LOG.debug("Request to update AvailabilitySlot : {}", availabilitySlotDTO);
        AvailabilitySlot availabilitySlot = availabilitySlotMapper.toEntity(availabilitySlotDTO);
        requireEndAfterStart(availabilitySlot);
        availabilitySlot = availabilitySlotRepository.save(availabilitySlot);
        return availabilitySlotMapper.toDto(availabilitySlot);
    }

    /**
     * Partially update a availabilitySlot.
     *
     * @param availabilitySlotDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<AvailabilitySlotDTO> partialUpdate(AvailabilitySlotDTO availabilitySlotDTO) {
        LOG.debug("Request to partially update AvailabilitySlot : {}", availabilitySlotDTO);

        return availabilitySlotRepository
            .findById(availabilitySlotDTO.getId())
            .map(existingAvailabilitySlot -> {
                availabilitySlotMapper.partialUpdate(existingAvailabilitySlot, availabilitySlotDTO);
                requireEndAfterStart(existingAvailabilitySlot);

                return existingAvailabilitySlot;
            })
            .map(availabilitySlotRepository::save)
            .map(availabilitySlotMapper::toDto);
    }

    /**
     * Get all the availabilitySlots.
     *
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public List<AvailabilitySlotDTO> findAll() {
        LOG.debug("Request to get all AvailabilitySlots");
        return availabilitySlotRepository
            .findAll()
            .stream()
            .map(availabilitySlotMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get all the availabilitySlots with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    public List<AvailabilitySlotDTO> findAllWithEagerRelationships() {
        return availabilitySlotRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(availabilitySlotMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get one availabilitySlot by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<AvailabilitySlotDTO> findOne(Long id) {
        LOG.debug("Request to get AvailabilitySlot : {}", id);
        return availabilitySlotRepository.findOneWithEagerRelationships(id).map(availabilitySlotMapper::toDto);
    }

    /**
     * Delete the availabilitySlot by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete AvailabilitySlot : {}", id);
        availabilitySlotRepository.deleteById(id);
    }

    /** The JDL cannot compare two fields, so the rule lives here. A slot needs a positive duration. */
    private static void requireEndAfterStart(AvailabilitySlot slot) {
        if (!slot.getEndTime().isAfter(slot.getStartTime())) {
            throw new InvalidTimeRangeException("End time must be after start time");
        }
    }
}
