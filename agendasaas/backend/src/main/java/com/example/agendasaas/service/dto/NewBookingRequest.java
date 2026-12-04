package com.example.agendasaas.service.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** A customer asking for a slot. Customer, branch, end time and status are decided by the server. */
public record NewBookingRequest(@NotNull Long professionalId, @NotNull Long serviceId, @NotNull Instant startAt) {}
