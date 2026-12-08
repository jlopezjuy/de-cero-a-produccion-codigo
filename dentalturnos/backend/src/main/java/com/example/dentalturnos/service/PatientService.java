package com.example.dentalturnos.service;

import com.example.dentalturnos.domain.Patient;
import com.example.dentalturnos.repository.AppointmentRepository;
import com.example.dentalturnos.repository.PatientRepository;
import com.example.dentalturnos.service.dto.PatientDTO;
import com.example.dentalturnos.service.mapper.PatientMapper;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.example.dentalturnos.domain.Patient}.
 */
@Service
@Transactional
public class PatientService {

    private static final Logger LOG = LoggerFactory.getLogger(PatientService.class);

    private final PatientRepository patientRepository;

    private final PatientMapper patientMapper;

    private final AppointmentRepository appointmentRepository;

    public PatientService(
        PatientRepository patientRepository,
        PatientMapper patientMapper,
        AppointmentRepository appointmentRepository
    ) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.patientMapper = patientMapper;
    }

    /**
     * Save a patient.
     *
     * @param patientDTO the entity to save.
     * @return the persisted entity.
     */
    public PatientDTO save(PatientDTO patientDTO) {
        LOG.debug("Request to save Patient : {}", patientDTO);
        requireFreeDocumentNumber(patientDTO);
        Patient patient = patientMapper.toEntity(patientDTO);
        patient = patientRepository.save(patient);
        return patientMapper.toDto(patient);
    }

    /**
     * Update a patient.
     *
     * @param patientDTO the entity to save.
     * @return the persisted entity.
     */
    public PatientDTO update(PatientDTO patientDTO) {
        LOG.debug("Request to update Patient : {}", patientDTO);
        requireFreeDocumentNumber(patientDTO);
        Patient patient = patientMapper.toEntity(patientDTO);
        patient = patientRepository.save(patient);
        return patientMapper.toDto(patient);
    }

    /**
     * Partially update a patient.
     *
     * @param patientDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<PatientDTO> partialUpdate(PatientDTO patientDTO) {
        LOG.debug("Request to partially update Patient : {}", patientDTO);
        requireFreeDocumentNumber(patientDTO);

        return patientRepository
            .findById(patientDTO.getId())
            .map(existingPatient -> {
                patientMapper.partialUpdate(existingPatient, patientDTO);

                return existingPatient;
            })
            .map(patientRepository::save)
            .map(patientMapper::toDto);
    }

    /**
     * Get all the patients.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<PatientDTO> findAll(Pageable pageable) {
        LOG.debug("Request to get all Patients");
        return patientRepository.findAll(pageable).map(patientMapper::toDto);
    }

    /**
     * Get all the patients with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    public Page<PatientDTO> findAllWithEagerRelationships(Pageable pageable) {
        return patientRepository.findAllWithEagerRelationships(pageable).map(patientMapper::toDto);
    }

    /**
     * Get one patient by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<PatientDTO> findOne(Long id) {
        LOG.debug("Request to get Patient : {}", id);
        return patientRepository.findOneWithEagerRelationships(id).map(patientMapper::toDto);
    }

    /**
     * Delete the patient by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete Patient : {}", id);
        if (appointmentRepository.existsByPatientId(id)) {
            throw new PatientConflictException("A patient with appointments cannot be deleted.");
        }
        patientRepository.deleteById(id);
    }

    /** Checked before writing: when the database rejects it, the number ends up in its log and in ours. */
    private void requireFreeDocumentNumber(PatientDTO patient) {
        String number = patient.getDocumentNumber();
        if (number == null) {
            return;
        }
        boolean taken = patient.getId() == null
            ? patientRepository.existsByDocumentNumber(number)
            : patientRepository.existsByDocumentNumberAndIdNot(number, patient.getId());
        if (taken) {
            throw new PatientConflictException("Another patient already has that document number.");
        }
    }
}
