package com.example.dentalturnos.service;

import com.example.dentalturnos.domain.Specialty;
import com.example.dentalturnos.repository.DentistRepository;
import com.example.dentalturnos.repository.SpecialtyRepository;
import com.example.dentalturnos.service.dto.SpecialtyDTO;
import com.example.dentalturnos.service.mapper.SpecialtyMapper;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.example.dentalturnos.domain.Specialty}.
 */
@Service
@Transactional
public class SpecialtyService {

    private static final Logger LOG = LoggerFactory.getLogger(SpecialtyService.class);

    private final SpecialtyRepository specialtyRepository;

    private final SpecialtyMapper specialtyMapper;

    private final DentistRepository dentistRepository;

    public SpecialtyService(
        SpecialtyRepository specialtyRepository,
        SpecialtyMapper specialtyMapper,
        DentistRepository dentistRepository
    ) {
        this.dentistRepository = dentistRepository;
        this.specialtyRepository = specialtyRepository;
        this.specialtyMapper = specialtyMapper;
    }

    /**
     * Save a specialty.
     *
     * @param specialtyDTO the entity to save.
     * @return the persisted entity.
     */
    public SpecialtyDTO save(SpecialtyDTO specialtyDTO) {
        LOG.debug("Request to save Specialty : {}", specialtyDTO);
        Specialty specialty = specialtyMapper.toEntity(specialtyDTO);
        specialty = specialtyRepository.save(specialty);
        return specialtyMapper.toDto(specialty);
    }

    /**
     * Update a specialty.
     *
     * @param specialtyDTO the entity to save.
     * @return the persisted entity.
     */
    public SpecialtyDTO update(SpecialtyDTO specialtyDTO) {
        LOG.debug("Request to update Specialty : {}", specialtyDTO);
        Specialty specialty = specialtyMapper.toEntity(specialtyDTO);
        specialty = specialtyRepository.save(specialty);
        return specialtyMapper.toDto(specialty);
    }

    /**
     * Partially update a specialty.
     *
     * @param specialtyDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<SpecialtyDTO> partialUpdate(SpecialtyDTO specialtyDTO) {
        LOG.debug("Request to partially update Specialty : {}", specialtyDTO);

        return specialtyRepository
            .findById(specialtyDTO.getId())
            .map(existingSpecialty -> {
                specialtyMapper.partialUpdate(existingSpecialty, specialtyDTO);

                return existingSpecialty;
            })
            .map(specialtyRepository::save)
            .map(specialtyMapper::toDto);
    }

    /**
     * Get all the specialties.
     *
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public List<SpecialtyDTO> findAll() {
        LOG.debug("Request to get all Specialties");
        return specialtyRepository.findAll().stream().map(specialtyMapper::toDto).collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get one specialty by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<SpecialtyDTO> findOne(Long id) {
        LOG.debug("Request to get Specialty : {}", id);
        return specialtyRepository.findById(id).map(specialtyMapper::toDto);
    }

    /**
     * Delete the specialty by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete Specialty : {}", id);
        if (dentistRepository.existsBySpecialtiesesId(id)) {
            throw new RecordInUseException("A specialty that a dentist has cannot be deleted.");
        }
        specialtyRepository.deleteById(id);
    }
}
