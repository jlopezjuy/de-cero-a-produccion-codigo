package com.example.dentalturnos.service.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/**
 * What a patient sends to book. There is no patient and no status here on purpose:
 * the patient is whoever holds the token, and a new booking is always BOOKED.
 */
public record BookAppointmentRequest(
    @NotNull Long dentistId,
    @NotNull Long officeId,
    @NotNull Instant startAt,
    @NotNull Instant endAt,
    @Size(max = 255) String reason
) {}
