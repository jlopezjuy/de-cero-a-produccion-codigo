package com.example.dentalturnos.service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * An administrator must always say why a patient's appointment is cancelled.
 */
public record AdminCancelAppointmentRequest(@NotBlank @Size(max = 255) String reason) {}
