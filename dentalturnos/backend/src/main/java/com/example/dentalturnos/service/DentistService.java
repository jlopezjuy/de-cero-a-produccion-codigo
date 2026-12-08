package com.example.dentalturnos.service;

import com.example.dentalturnos.domain.Dentist;
import com.example.dentalturnos.repository.AppointmentRepository;
import com.example.dentalturnos.repository.AvailabilitySlotRepository;
import com.example.dentalturnos.repository.DentistRepository;
import com.example.dentalturnos.service.dto.DentistDTO;
import com.example.dentalturnos.service.mapper.DentistMapper;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.example.dentalturnos.domain.Dentist}.
 */
@Service
@Transactional
public class DentistService {

    private static final Logger LOG = LoggerFactory.getLogger(DentistService.class);

    private final DentistRepository dentistRepository;

    private final DentistMapper dentistMapper;

    private final AppointmentRepository appointmentRepository;

    private final AvailabilitySlotRepository availabilitySlotRepository;

    public DentistService(
        DentistRepository dentistRepository,
        DentistMapper dentistMapper,
        AppointmentRepository appointmentRepository,
        AvailabilitySlotRepository availabilitySlotRepository
    ) {
        this.appointmentRepository = appointmentRepository;
        this.availabilitySlotRepository = availabilitySlotRepository;
        this.dentistRepository = dentistRepository;
        this.dentistMapper = dentistMapper;
    }

    /**
     * Save a dentist.
     *
     * @param dentistDTO the entity to save.
     * @return the persisted entity.
     */
    public DentistDTO save(DentistDTO dentistDTO) {
        LOG.debug("Request to save Dentist : {}", dentistDTO);
        Dentist dentist = dentistMapper.toEntity(dentistDTO);
        dentist = dentistRepository.save(dentist);
        return dentistMapper.toDto(dentist);
    }

    /**
     * Update a dentist.
     *
     * @param dentistDTO the entity to save.
     * @return the persisted entity.
     */
    public DentistDTO update(DentistDTO dentistDTO) {
        LOG.debug("Request to update Dentist : {}", dentistDTO);
        Dentist dentist = dentistMapper.toEntity(dentistDTO);
        dentist = dentistRepository.save(dentist);
        return dentistMapper.toDto(dentist);
    }

    /**
     * Partially update a dentist.
     *
     * @param dentistDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<DentistDTO> partialUpdate(DentistDTO dentistDTO) {
        LOG.debug("Request to partially update Dentist : {}", dentistDTO);

        return dentistRepository
            .findById(dentistDTO.getId())
            .map(existingDentist -> {
                dentistMapper.partialUpdate(existingDentist, dentistDTO);

                return existingDentist;
            })
            .map(dentistRepository::save)
            .map(dentistMapper::toDto);
    }

    /**
     * Get all the dentists.
     *
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public List<DentistDTO> findAll() {
        LOG.debug("Request to get all Dentists");
        return dentistRepository.findAll().stream().map(dentistMapper::toDto).collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get all the dentists with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    public List<DentistDTO> findAllWithEagerRelationships() {
        return dentistRepository
            .findAllWithEagerRelationships()
            .stream()
            .map(dentistMapper::toDto)
            .collect(Collectors.toCollection(LinkedList::new));
    }

    /**
     * Get one dentist by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<DentistDTO> findOne(Long id) {
        LOG.debug("Request to get Dentist : {}", id);
        return dentistRepository.findOneWithEagerRelationships(id).map(dentistMapper::toDto);
    }

    /**
     * Delete the dentist by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete Dentist : {}", id);
        if (appointmentRepository.existsByDentistId(id) || availabilitySlotRepository.existsByDentistId(id)) {
            throw new RecordInUseException("A dentist with appointments or an agenda cannot be deleted.");
        }
        dentistRepository.deleteById(id);
    }
}
