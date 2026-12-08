package com.example.dentalturnos.service;

import com.example.dentalturnos.domain.Dentist;
import com.example.dentalturnos.domain.enumeration.Weekday;
import com.example.dentalturnos.repository.AppointmentRepository;
import com.example.dentalturnos.repository.AvailabilitySlotRepository;
import com.example.dentalturnos.repository.DentistRepository;
import com.example.dentalturnos.repository.SpecialtyRepository;
import com.example.dentalturnos.service.FreeSlotCalculator.Busy;
import com.example.dentalturnos.service.FreeSlotCalculator.FreeSlot;
import com.example.dentalturnos.service.FreeSlotCalculator.Window;
import com.example.dentalturnos.service.dto.DentistSummaryDTO;
import com.example.dentalturnos.service.dto.FreeSlotDTO;
import com.example.dentalturnos.service.dto.SpecialtySummaryDTO;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * What a patient may choose from when booking: specialties, active dentists and the times still free.
 */
@Service
@Transactional(readOnly = true)
public class PatientCatalogService {

    private final SpecialtyRepository specialtyRepository;
    private final DentistRepository dentistRepository;
    private final AvailabilitySlotRepository availabilitySlotRepository;
    private final AppointmentRepository appointmentRepository;
    private final ZoneId clinicZone;
    private final Clock clock;

    public PatientCatalogService(
        SpecialtyRepository specialtyRepository,
        DentistRepository dentistRepository,
        AvailabilitySlotRepository availabilitySlotRepository,
        AppointmentRepository appointmentRepository,
        ZoneId clinicZone,
        Clock clock
    ) {
        this.specialtyRepository = specialtyRepository;
        this.dentistRepository = dentistRepository;
        this.availabilitySlotRepository = availabilitySlotRepository;
        this.appointmentRepository = appointmentRepository;
        this.clinicZone = clinicZone;
        this.clock = clock;
    }

    public List<SpecialtySummaryDTO> specialties() {
        return specialtyRepository
            .findAll(Sort.by("name"))
            .stream()
            .map(s -> new SpecialtySummaryDTO(s.getId(), s.getName()))
            .toList();
    }

    public List<DentistSummaryDTO> dentists(Long specialtyId) {
        return dentistRepository
            .findActive(specialtyId)
            .stream()
            .map(d -> new DentistSummaryDTO(d.getId(), d.getFirstName(), d.getLastName()))
            .toList();
    }

    /** Empty when the dentist does not exist or is not active. */
    public Optional<List<FreeSlotDTO>> freeSlots(Long dentistId, LocalDate date) {
        return activeDentist(dentistId).map(dentist -> {
            Instant dayStart = date.atStartOfDay(clinicZone).toInstant();
            Instant dayEnd = date.plusDays(1).atStartOfDay(clinicZone).toInstant();
            List<Window> windows = windows(dentistId, date);
            List<Busy> busy = new ArrayList<>();
            appointmentRepository
                .findActiveBetween(dentistId, dayStart, dayEnd)
                .forEach(a -> busy.add(new Busy(a.getStartAt(), a.getEndAt())));
            // Another dentist may be using the office: those times cannot be booked either.
            appointmentRepository
                .findActiveInOffices(windows.stream().map(Window::officeId).toList(), dayStart, dayEnd)
                .forEach(a -> busy.add(new Busy(a.getStartAt(), a.getEndAt(), a.getOffice().getId())));
            return FreeSlotCalculator.compute(date, clinicZone, windows, busy, clock.instant())
                .stream()
                .map(PatientCatalogService::toDto)
                .toList();
        });
    }

    /**
     * A booking must be exactly one of the steps the dentist offers, in the right office, and in the future.
     * Whether the step is already taken is a different question, answered by the overlap rule (409).
     */
    public void requireBookable(Long dentistId, Long officeId, Instant startAt, Instant endAt) {
        LocalDate date = startAt.atZone(clinicZone).toLocalDate();
        boolean offered =
            activeDentist(dentistId).isPresent() &&
            FreeSlotCalculator.compute(date, clinicZone, windows(dentistId, date), List.of(), clock.instant())
                .stream()
                .anyMatch(slot -> slot.startAt().equals(startAt) && slot.endAt().equals(endAt) && slot.officeId().equals(officeId));
        if (!offered) {
            throw new SlotNotAvailableException();
        }
    }

    private Optional<Dentist> activeDentist(Long id) {
        return dentistRepository.findById(id).filter(d -> Boolean.TRUE.equals(d.getActive()));
    }

    private List<Window> windows(Long dentistId, LocalDate date) {
        Weekday day = Weekday.valueOf(date.getDayOfWeek().name());
        return availabilitySlotRepository
            .findWindows(dentistId, day)
            .stream()
            .map(w -> new Window(w.getStartTime(), w.getEndTime(), w.getSlotMinutes(), w.getOffice().getId(), w.getOffice().getName()))
            .toList();
    }

    private static FreeSlotDTO toDto(FreeSlot slot) {
        return new FreeSlotDTO(slot.startAt(), slot.endAt(), slot.officeId(), slot.officeName());
    }
}
