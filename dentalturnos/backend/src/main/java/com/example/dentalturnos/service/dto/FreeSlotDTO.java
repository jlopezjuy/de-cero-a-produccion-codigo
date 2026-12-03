package com.example.dentalturnos.service.dto;

import java.time.Instant;

/** A time a patient can book. The office comes from the dentist's availability window. */
public record FreeSlotDTO(Instant startAt, Instant endAt, Long officeId, String officeName) {}
