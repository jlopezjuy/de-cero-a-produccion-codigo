package com.example.dentalturnos.service;

import com.example.dentalturnos.domain.enumeration.AppointmentStatus;
import com.example.dentalturnos.repository.DentistRepository;
import com.example.dentalturnos.repository.OfficeRepository;
import com.example.dentalturnos.service.dto.AppointmentDTO;
import com.example.dentalturnos.service.dto.DentistDTO;
import com.example.dentalturnos.service.dto.OfficeDTO;
import com.example.dentalturnos.service.dto.RescheduleAppointmentRequest;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * RF7: rescheduling is cancelling the original appointment and creating a new one, in a single transaction.
 * <p>
 * The original is cancelled first, so the time it held is free for the new one (research R1). Both steps are existing
 * {@link AppointmentService} methods that join this transaction: a failure in the second rolls back the first (R2).
 * Specification: specs/001-reschedule-appointment.
 */
@Service
@Transactional
public class AppointmentReschedulingService {

    private final AppointmentService appointmentService;
    private final DentistRepository dentistRepository;
    private final OfficeRepository officeRepository;

    public AppointmentReschedulingService(
        AppointmentService appointmentService,
        DentistRepository dentistRepository,
        OfficeRepository officeRepository
    ) {
        this.appointmentService = appointmentService;
        this.dentistRepository = dentistRepository;
        this.officeRepository = officeRepository;
    }

    /**
     * @return the new appointment, or empty when the original does not exist.
     */
    public Optional<AppointmentDTO> reschedule(Long id, RescheduleAppointmentRequest request) {
        appointmentService.lockSchedule();
        return appointmentService
            .findOne(id)
            .map(original -> {
                Long dentistId = request.dentistId() != null ? request.dentistId() : original.getDentist().getId();
                Long officeId = request.officeId() != null ? request.officeId() : original.getOffice().getId();
                requireExisting(dentistId, officeId);
                // AppointmentStatusTransitions treats "same status" as allowed, so cancel() accepts an appointment that is
                // already cancelled. Rescheduling one would create a second appointment from nothing (FR-006).
                if (original.getStatus() == AppointmentStatus.CANCELLED) {
                    throw new InvalidStatusTransitionException(AppointmentStatus.CANCELLED, AppointmentStatus.CANCELLED);
                }

                appointmentService.cancel(id, request.reason());

                AppointmentDTO replacement = new AppointmentDTO();
                replacement.setStartAt(request.startAt());
                replacement.setEndAt(request.endAt());
                replacement.setStatus(AppointmentStatus.BOOKED);
                replacement.setReason(original.getReason());
                replacement.setPatient(original.getPatient());
                replacement.setDentist(dentistRef(dentistId));
                replacement.setOffice(officeRef(officeId));

                Long newId = appointmentService.save(replacement).getId();
                return appointmentService.findOne(newId).orElseThrow();
            });
    }

    private void requireExisting(Long dentistId, Long officeId) {
        if (!dentistRepository.existsById(dentistId)) {
            throw new UnknownBookingReferenceException("dentist", dentistId);
        }
        if (!officeRepository.existsById(officeId)) {
            throw new UnknownBookingReferenceException("office", officeId);
        }
    }

    private static DentistDTO dentistRef(Long id) {
        DentistDTO ref = new DentistDTO();
        ref.setId(id);
        return ref;
    }

    private static OfficeDTO officeRef(Long id) {
        OfficeDTO ref = new OfficeDTO();
        ref.setId(id);
        return ref;
    }
}
