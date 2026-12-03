package com.example.dentalturnos.service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * Reception moves an appointment. Dentist and office are optional: when absent, the original ones are kept.
 * See specs/001-reschedule-appointment/contracts/reschedule-appointment.md.
 */
public record RescheduleAppointmentRequest(
    @NotNull Instant startAt,
    @NotNull Instant endAt,
    Long dentistId,
    Long officeId,
    @NotBlank @Size(max = 255) String reason
) {}
