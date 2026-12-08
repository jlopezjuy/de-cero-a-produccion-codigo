package com.example.dentalturnos.service;

import com.example.dentalturnos.domain.Appointment;
import com.example.dentalturnos.domain.enumeration.AppointmentStatus;
import com.example.dentalturnos.repository.AppointmentRepository;
import com.example.dentalturnos.repository.DentistRepository;
import com.example.dentalturnos.repository.OfficeRepository;
import com.example.dentalturnos.repository.PatientRepository;
import com.example.dentalturnos.service.dto.AppointmentDTO;
import com.example.dentalturnos.service.mapper.AppointmentMapper;
import java.sql.SQLException;
import java.util.Optional;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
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

    /** The same rule for the office, created by the Liquibase changeset 20261208120000_appointment_office_and_version. */
    static final String OFFICE_OVERLAP_CONSTRAINT = "appointment_office_no_overlap";

    /** PostgreSQL SQL state for exclusion_violation. */
    private static final String EXCLUSION_VIOLATION = "23P01";

    private final AppointmentRepository appointmentRepository;

    private final AppointmentMapper appointmentMapper;

    private final PatientRepository patientRepository;

    private final DentistRepository dentistRepository;

    private final OfficeRepository officeRepository;

    public AppointmentService(
        AppointmentRepository appointmentRepository,
        AppointmentMapper appointmentMapper,
        PatientRepository patientRepository,
        DentistRepository dentistRepository,
        OfficeRepository officeRepository
    ) {
        this.appointmentRepository = appointmentRepository;
        this.appointmentMapper = appointmentMapper;
        this.patientRepository = patientRepository;
        this.dentistRepository = dentistRepository;
        this.officeRepository = officeRepository;
    }

    /** For operations that change several appointments: take the booking lock before the first write. */
    public void lockSchedule() {
        appointmentRepository.lockSchedule();
    }

    /**
     * Save a appointment.
     *
     * @param appointmentDTO the entity to save.
     * @return the persisted entity.
     */
    public AppointmentDTO save(AppointmentDTO appointmentDTO) {
        LOG.debug("Request to save Appointment : {}", appointmentDTO);
        appointmentRepository.lockSchedule();
        return reportingOverlaps(() -> {
            if (appointmentDTO.getStatus() != AppointmentStatus.BOOKED) {
                throw new InvalidAppointmentException("A new appointment must be BOOKED.", "invalidinitialstatus");
            }
            Appointment appointment = appointmentMapper.toEntity(appointmentDTO);
            attachReferences(appointment, appointmentDTO);
            validateTimeSlot(appointment);
            return appointmentMapper.toDto(appointmentRepository.saveAndFlush(appointment));
        });
    }

    /**
     * Update a appointment.
     *
     * @param appointmentDTO the entity to save.
     * @return the persisted entity.
     */
    public AppointmentDTO update(AppointmentDTO appointmentDTO) {
        LOG.debug("Request to update Appointment : {}", appointmentDTO);
        appointmentRepository.lockSchedule();
        return reportingOverlaps(() -> {
            Appointment appointment = appointmentMapper.toEntity(appointmentDTO);
            attachReferences(appointment, appointmentDTO);
            appointmentRepository.findById(appointmentDTO.getId()).ifPresent(stored -> {
                AppointmentStatusTransitions.requireAllowed(stored.getStatus(), appointment.getStatus());
                requireOpen(stored.getStatus());
                requireCancelReason(appointment);
                // The DTO has no version: keep the one just read, so a concurrent change makes this save fail.
                appointment.setVersion(stored.getVersion());
            });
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
        appointmentRepository.lockSchedule();

        return reportingOverlaps(() ->
            appointmentRepository
                .findById(appointmentDTO.getId())
                .map(existingAppointment -> {
                    AppointmentStatus previousStatus = existingAppointment.getStatus();
                    // The mapper would write the new id inside the stored patient, dentist or office instead of
                    // pointing to another one, so references are applied apart.
                    attachReferences(existingAppointment, appointmentDTO);
                    appointmentDTO.setPatient(null);
                    appointmentDTO.setDentist(null);
                    appointmentDTO.setOffice(null);
                    appointmentMapper.partialUpdate(existingAppointment, appointmentDTO);
                    AppointmentStatusTransitions.requireAllowed(previousStatus, existingAppointment.getStatus());
                    requireOpen(previousStatus);
                    requireCancelReason(existingAppointment);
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
        return appointmentRepository.findById(id).map(appointment -> {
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
        appointmentRepository.findById(id).ifPresent(stored -> requireOpen(stored.getStatus()));
        appointmentRepository.deleteById(id);
    }

    /**
     * The service check catches the common case with a clear error. When two requests pass it at the same time, or when
     * a query flushes a change before the check finishes, PostgreSQL rejects the row: report that as the same conflict.
     */
    private <T> T reportingOverlaps(Supplier<T> action) {
        try {
            return action.get();
        } catch (DataIntegrityViolationException e) {
            if (violates(e, OVERLAP_CONSTRAINT)) {
                throw AppointmentOverlapException.forDentist();
            }
            if (violates(e, OFFICE_OVERLAP_CONSTRAINT)) {
                throw AppointmentOverlapException.forOffice();
            }
            throw e;
        }
    }

    private static boolean violates(Throwable error, String constraint) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            // Hibernate does not extract the constraint name for PostgreSQL exclusion violations, so read the SQL state and message.
            if (
                cause instanceof SQLException sql &&
                EXCLUSION_VIOLATION.equals(sql.getSQLState()) &&
                sql.getMessage() != null &&
                sql.getMessage().contains('"' + constraint + '"')
            ) {
                return true;
            }
        }
        return false;
    }

    /** Cancelling through the generated CRUD follows the same rule as the cancel endpoint. */
    private static void requireCancelReason(Appointment appointment) {
        if (
            appointment.getStatus() == AppointmentStatus.CANCELLED &&
            (appointment.getCancelReason() == null || appointment.getCancelReason().isBlank())
        ) {
            throw new InvalidAppointmentException("A cancellation needs a reason.", "cancelreasonrequired");
        }
    }

    private static void requireOpen(AppointmentStatus stored) {
        if (stored == AppointmentStatus.COMPLETED || stored == AppointmentStatus.NO_SHOW) {
            throw new ClosedAppointmentException(stored);
        }
    }

    /** Replaces the references sent by the client with the stored rows, so an unknown id is a 400 and not a 500. */
    private void attachReferences(Appointment appointment, AppointmentDTO dto) {
        if (dto.getPatient() != null) {
            appointment.setPatient(existing(patientRepository, dto.getPatient().getId(), "patient"));
        }
        if (dto.getDentist() != null) {
            appointment.setDentist(existing(dentistRepository, dto.getDentist().getId(), "dentist"));
        }
        if (dto.getOffice() != null) {
            appointment.setOffice(existing(officeRepository, dto.getOffice().getId(), "office"));
        }
    }

    private static <T> T existing(JpaRepository<T, Long> repository, Long id, String name) {
        return Optional.ofNullable(id)
            .flatMap(repository::findById)
            .orElseThrow(() -> new InvalidAppointmentException("The " + name + " does not exist.", "unknownreference"));
    }

    private void validateTimeSlot(Appointment appointment) {
        if (!appointment.getEndAt().isAfter(appointment.getStartAt())) {
            throw new InvalidTimeRangeException("End time must be after start time");
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            return;
        }
        if (
            appointment.getDentist() != null &&
            appointmentRepository.existsOverlapping(
                appointment.getDentist().getId(),
                appointment.getStartAt(),
                appointment.getEndAt(),
                appointment.getId()
            )
        ) {
            throw AppointmentOverlapException.forDentist();
        }
        if (
            appointment.getOffice() != null &&
            appointmentRepository.existsOverlappingInOffice(
                appointment.getOffice().getId(),
                appointment.getStartAt(),
                appointment.getEndAt(),
                appointment.getId()
            )
        ) {
            throw AppointmentOverlapException.forOffice();
        }
    }
}
