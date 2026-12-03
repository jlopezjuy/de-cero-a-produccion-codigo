package com.example.dentalturnos.service;

import com.example.dentalturnos.domain.Patient;
import com.example.dentalturnos.domain.enumeration.AppointmentStatus;
import com.example.dentalturnos.repository.AppointmentRepository;
import com.example.dentalturnos.repository.DentistRepository;
import com.example.dentalturnos.repository.OfficeRepository;
import com.example.dentalturnos.repository.PatientRepository;
import com.example.dentalturnos.security.SecurityUtils;
import com.example.dentalturnos.service.dto.AppointmentDTO;
import com.example.dentalturnos.service.dto.BookAppointmentRequest;
import com.example.dentalturnos.service.dto.DentistDTO;
import com.example.dentalturnos.service.dto.OfficeDTO;
import com.example.dentalturnos.service.dto.PatientDTO;
import com.example.dentalturnos.service.mapper.AppointmentMapper;
import java.time.Clock;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Appointments as seen by the signed-in patient. The patient is always derived from the token, never from the request,
 * and an appointment that belongs to somebody else is indistinguishable from one that does not exist.
 */
@Service
@Transactional
public class MyAppointmentService {

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final DentistRepository dentistRepository;
    private final OfficeRepository officeRepository;
    private final AppointmentService appointmentService;
    private final AppointmentMapper appointmentMapper;
    private final Clock clock;
    private final PatientCatalogService catalog;

    public MyAppointmentService(
        PatientRepository patientRepository,
        AppointmentRepository appointmentRepository,
        DentistRepository dentistRepository,
        OfficeRepository officeRepository,
        AppointmentService appointmentService,
        AppointmentMapper appointmentMapper,
        Clock clock,
        PatientCatalogService catalog
    ) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.dentistRepository = dentistRepository;
        this.officeRepository = officeRepository;
        this.appointmentService = appointmentService;
        this.appointmentMapper = appointmentMapper;
        this.clock = clock;
        this.catalog = catalog;
    }

    @Transactional(readOnly = true)
    public Page<AppointmentDTO> findMine(Pageable pageable) {
        return currentPatient()
            .map(patient -> appointmentRepository.findByPatientId(patient.getId(), pageable).map(appointmentMapper::toDto))
            .orElseGet(() -> Page.empty(pageable));
    }

    @Transactional(readOnly = true)
    public Optional<AppointmentDTO> findMine(Long id) {
        return currentPatient()
            .flatMap(patient -> appointmentRepository.findByIdAndPatientId(id, patient.getId()))
            .map(appointmentMapper::toDto);
    }

    public AppointmentDTO book(BookAppointmentRequest request) {
        Patient patient = currentPatient().orElseThrow(() -> new AccessDeniedException("This account has no patient profile."));
        if (!dentistRepository.existsById(request.dentistId())) {
            throw new UnknownBookingReferenceException("dentist", request.dentistId());
        }
        if (!officeRepository.existsById(request.officeId())) {
            throw new UnknownBookingReferenceException("office", request.officeId());
        }
        catalog.requireBookable(request.dentistId(), request.officeId(), request.startAt(), request.endAt());

        AppointmentDTO dto = new AppointmentDTO();
        dto.setStartAt(request.startAt());
        dto.setEndAt(request.endAt());
        dto.setStatus(AppointmentStatus.BOOKED);
        dto.setReason(request.reason());
        dto.setPatient(patientRef(patient));
        dto.setDentist(dentistRef(request.dentistId()));
        dto.setOffice(officeRef(request.officeId()));

        Long id = appointmentService.save(dto).getId();
        return appointmentService.findOne(id).orElseThrow();
    }

    /** RF5: a patient may cancel their own appointment only with 24 hours of notice. */
    public Optional<AppointmentDTO> cancelMine(Long id, String reason) {
        return currentPatient()
            .flatMap(patient -> appointmentRepository.findByIdAndPatientId(id, patient.getId()))
            .flatMap(appointment -> {
                CancellationPolicy.requirePatientMayCancel(appointment.getStartAt(), clock.instant());
                return appointmentService.cancel(id, reason);
            });
    }

    private Optional<Patient> currentPatient() {
        return SecurityUtils.getCurrentUserLogin().flatMap(patientRepository::findOneByUserLogin);
    }

    private static PatientDTO patientRef(Patient patient) {
        PatientDTO ref = new PatientDTO();
        ref.setId(patient.getId());
        return ref;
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
