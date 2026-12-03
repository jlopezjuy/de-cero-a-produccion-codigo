package com.example.dentalturnos.web.rest;

import com.example.dentalturnos.service.AppointmentService;
import com.example.dentalturnos.service.dto.AdminCancelAppointmentRequest;
import com.example.dentalturnos.service.dto.AppointmentDTO;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tech.jhipster.web.util.ResponseUtil;

/**
 * Cancellation by the clinic. No 24-hour rule (that is for patients), but a reason is mandatory.
 * Access is restricted to ROLE_ADMIN by the /api/appointments/** rule in SecurityConfiguration.
 */
@RestController
@RequestMapping("/api/appointments")
public class AppointmentCancellationResource {

    private final AppointmentService appointmentService;

    public AppointmentCancellationResource(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<AppointmentDTO> cancel(@PathVariable("id") Long id, @Valid @RequestBody AdminCancelAppointmentRequest request) {
        return ResponseUtil.wrapOrNotFound(appointmentService.cancel(id, request.reason()));
    }
}
