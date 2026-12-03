package com.example.dentalturnos.service.dto;

/** A dentist as a patient sees them: no licence number, no internal flags. */
public record DentistSummaryDTO(Long id, String firstName, String lastName) {}
