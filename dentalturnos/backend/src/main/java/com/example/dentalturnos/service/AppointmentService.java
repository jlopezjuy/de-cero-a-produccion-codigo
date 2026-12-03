package com.example.dentalturnos.service;

import com.example.dentalturnos.domain.Appointment;
import com.example.dentalturnos.domain.Dentist;
import com.example.dentalturnos.domain.Office;
import com.example.dentalturnos.domain.Patient;
import com.example.dentalturnos.domain.enumeration.AppointmentStatus;
import com.example.dentalturnos.repository.AppointmentRepository;
import com.example.dentalturnos.service.dto.AppointmentDTO;
import com.example.dentalturnos.service.mapper.AppointmentMapper;
import jakarta.persistence.EntityManager;
import java.sql.SQLException;
import java.util.Optional;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.example.dentalturnos.domain.Appointment}.
 */
@Service
@Transactional
public class AppointmentService {

    private static final Logger LOG = LoggerFactory.getLogger(AppointmentService.class);

    /** Name of the PostgreSQL exclusion constraint created by the Liquibase changeset 20261203120000_appointment_no_overlap. */
    static final String OVERLAP_CONSTRAINT = "appointment_no_overlap";

    /** PostgreSQL SQL state for exclusion_violation. */
    private static final String EXCLUSION_VIOLATION = "23P01";

    private final AppointmentRepository appointmentRepository;

    private final AppointmentMapper appointmentMapper;

    private final EntityManager entityManager;

    public AppointmentService(AppointmentRepository appointmentRepository, AppointmentMapper appointmentMapper, EntityManager entityManager) {
        this.appointmentRepository = appointmentRepository;
        this.appointmentMapper = appointmentMapper;
        this.entityManager = entityManager;
    }

    /**
     * Save a appointment.
     *
     * @param appointmentDTO the entity to save.
     * @return the persisted entity.
     */
    public AppointmentDTO save(AppointmentDTO appointmentDTO) {
        LOG.debug("Request to save Appointment : {}", appointmentDTO);
        return reportingOverlaps(() -> {
            Appointment appointment = appointmentMapper.toEntity(appointmentDTO);
            validateTimeSlot(appointment);
            attachReferences(appointment);
            return appointmentMapper.toDto(appointmentRepository.saveAndFlush(appointment));
        });
    }

    /**
     * The mapper builds the patient, dentist and office as stubs that carry only an id. Persisting a new appointment keeps
     * those stubs, so the response would show them with every other field empty. Replacing them with managed references
     * makes the response carry the real names.
     */
    private void attachReferences(Appointment appointment) {
        if (appointment.getPatient() != null && appointment.getPatient().getId() != null) {
            appointment.setPatient(entityManager.getReference(Patient.class, appointment.getPatient().getId()));
        }
        if (appointment.getDentist() != null && appointment.getDentist().getId() != null) {
            appointment.setDentist(entityManager.getReference(Dentist.class, appointment.getDentist().getId()));
        }
        if (appointment.getOffice() != null && appointment.getOffice().getId() != null) {
            appointment.setOffice(entityManager.getReference(Office.class, appointment.getOffice().getId()));
        }
    }

    /**
     * Update a appointment.
     *
     * @param appointmentDTO the entity to save.
     * @return the persisted entity.
     */
    public AppointmentDTO update(AppointmentDTO appointmentDTO) {
        LOG.debug("Request to update Appointment : {}", appointmentDTO);
        return reportingOverlaps(() -> {
            Appointment appointment = appointmentMapper.toEntity(appointmentDTO);
            appointmentRepository
                .findById(appointmentDTO.getId())
                .ifPresent(stored -> AppointmentStatusTransitions.requireAllowed(stored.getStatus(), appointment.getStatus()));
            validateTimeSlot(appointment);
            return appointmentMapper.toDto(appointmentRepository.saveAndFlush(appointment));
        });
    }

    /**
     * Partially update a appointment.
     *
     * @param appointmentDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<AppointmentDTO> partialUpdate(AppointmentDTO appointmentDTO) {
        LOG.debug("Request to partially update Appointment : {}", appointmentDTO);

        return reportingOverlaps(() ->
            appointmentRepository
                .findById(appointmentDTO.getId())
                .map(existingAppointment -> {
                    AppointmentStatus previousStatus = existingAppointment.getStatus();
                    appointmentMapper.partialUpdate(existingAppointment, appointmentDTO);
                    AppointmentStatusTransitions.requireAllowed(previousStatus, existingAppointment.getStatus());
                    validateTimeSlot(existingAppointment);

                    return existingAppointment;
                })
                .map(appointmentRepository::saveAndFlush)
                .map(appointmentMapper::toDto)
        );
    }

    /**
     * Cancel an appointment and record why. Follows the same status rules as any other change (RF6).
     *
     * @param id the id of the appointment.
     * @param reason why it is cancelled.
     * @return the cancelled appointment, or empty when it does not exist.
     */
    public Optional<AppointmentDTO> cancel(Long id, String reason) {
        LOG.debug("Request to cancel Appointment : {}", id);
        return appointmentRepository
            .findById(id)
            .map(appointment -> {
                AppointmentStatusTransitions.requireAllowed(appointment.getStatus(), AppointmentStatus.CANCELLED);
                appointment.setStatus(AppointmentStatus.CANCELLED);
                appointment.setCancelReason(reason);
                return appointmentMapper.toDto(appointmentRepository.saveAndFlush(appointment));
            });
    }

    /**
     * Get all the appointments with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    public Page<AppointmentDTO> findAllWithEagerRelationships(Pageable pageable) {
        return appointmentRepository.findAllWithEagerRelationships(pageable).map(appointmentMapper::toDto);
    }

    /**
     * Get one appointment by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<AppointmentDTO> findOne(Long id) {
        LOG.debug("Request to get Appointment : {}", id);
        return appointmentRepository.findOneWithEagerRelationships(id).map(appointmentMapper::toDto);
    }

    /**
     * Delete the appointment by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete Appointment : {}", id);
        appointmentRepository.deleteById(id);
    }

    /**
     * Rejects the appointment when the dentist already has an active one in the same time range.
     * The database enforces the same rule (constraint appointment_no_overlap); this check
     * returns a clear 409 response before reaching it.
     */
    /**
     * The service check catches the common case with a clear error. When two requests pass it at the same time, or when
     * a query flushes a change before the check finishes, PostgreSQL rejects the row: report that as the same conflict.
     */
    private <T> T reportingOverlaps(Supplier<T> action) {
        try {
            return action.get();
        } catch (DataIntegrityViolationException e) {
            if (violatesOverlapConstraint(e)) {
                throw new AppointmentOverlapException();
            }
            throw e;
        }
    }

    private static boolean violatesOverlapConstraint(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            // Hibernate does not extract the constraint name for PostgreSQL exclusion violations, so read the SQL state and message.
            if (
                cause instanceof SQLException sql &&
                EXCLUSION_VIOLATION.equals(sql.getSQLState()) &&
                sql.getMessage() != null &&
                sql.getMessage().contains('"' + OVERLAP_CONSTRAINT + '"')
            ) {
                return true;
            }
        }
        return false;
    }

    private void validateTimeSlot(Appointment appointment) {
        if (appointment.getEndAt().isBefore(appointment.getStartAt())) {
            throw new InvalidTimeRangeException();
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED || appointment.getDentist() == null) {
            return;
        }
        boolean overlaps = appointmentRepository.existsOverlapping(
            appointment.getDentist().getId(),
            appointment.getStartAt(),
            appointment.getEndAt(),
            appointment.getId()
        );
        if (overlaps) {
            throw new AppointmentOverlapException();
        }
    }
}
