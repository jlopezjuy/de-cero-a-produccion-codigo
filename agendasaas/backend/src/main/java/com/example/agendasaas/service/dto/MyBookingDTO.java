package com.example.agendasaas.service.dto;

import com.example.agendasaas.domain.enumeration.BookingStatus;
import java.time.Instant;

/** A booking as its customer sees it: names, not ids of other rows. */
public record MyBookingDTO(
    Long id,
    Instant startAt,
    Instant endAt,
    BookingStatus status,
    String serviceName,
    String professionalName,
    String branchName
) {}
