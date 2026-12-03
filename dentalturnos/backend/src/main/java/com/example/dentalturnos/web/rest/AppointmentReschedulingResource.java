package com.example.dentalturnos.web.rest;

import com.example.dentalturnos.service.AppointmentReschedulingService;
import com.example.dentalturnos.service.dto.AppointmentDTO;
import com.example.dentalturnos.service.dto.RescheduleAppointmentRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Rescheduling by the clinic. Access is restricted to ROLE_ADMIN by the /api/appointments/** rule in SecurityConfiguration.
 */
@RestController
@RequestMapping("/api/appointments")
public class AppointmentReschedulingResource {

    private final AppointmentReschedulingService reschedulingService;

    public AppointmentReschedulingResource(AppointmentReschedulingService reschedulingService) {
        this.reschedulingService = reschedulingService;
    }

    @PostMapping("/{id}/reschedule")
    public ResponseEntity<AppointmentDTO> reschedule(@PathVariable("id") Long id, @Valid @RequestBody RescheduleAppointmentRequest request) {
        return reschedulingService
            .reschedule(id, request)
            .map(created -> ResponseEntity.status(HttpStatus.CREATED).body(created))
            .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
