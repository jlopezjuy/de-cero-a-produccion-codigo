package com.example.dentalturnos.service.dto;

import jakarta.validation.constraints.Size;

/**
 * Why an appointment is being cancelled. Optional for patients, required for administrators (checked by the endpoint).
 */
public record CancelAppointmentRequest(@Size(max = 255) String reason) {}
