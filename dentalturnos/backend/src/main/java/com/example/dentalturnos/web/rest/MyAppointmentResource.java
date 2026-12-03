package com.example.dentalturnos.web.rest;

import com.example.dentalturnos.service.MyAppointmentService;
import com.example.dentalturnos.service.dto.AppointmentDTO;
import com.example.dentalturnos.service.dto.BookAppointmentRequest;
import com.example.dentalturnos.service.dto.CancelAppointmentRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * The patient's own appointments. Access is restricted to ROLE_PATIENT in SecurityConfiguration.
 */
@RestController
@RequestMapping("/api/me/appointments")
public class MyAppointmentResource {

    private final MyAppointmentService myAppointmentService;

    public MyAppointmentResource(MyAppointmentService myAppointmentService) {
        this.myAppointmentService = myAppointmentService;
    }

    @GetMapping("")
    public ResponseEntity<List<AppointmentDTO>> list(@ParameterObject Pageable pageable) {
        Page<AppointmentDTO> page = myAppointmentService.findMine(pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AppointmentDTO> get(@PathVariable("id") Long id) {
        return ResponseUtil.wrapOrNotFound(myAppointmentService.findMine(id));
    }

    @PostMapping("")
    public ResponseEntity<AppointmentDTO> book(@Valid @RequestBody BookAppointmentRequest request) {
        AppointmentDTO booked = myAppointmentService.book(request);
        return ResponseEntity.created(URI.create("/api/me/appointments/" + booked.getId())).body(booked);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<AppointmentDTO> cancel(@PathVariable("id") Long id, @Valid @RequestBody CancelAppointmentRequest request) {
        return ResponseUtil.wrapOrNotFound(myAppointmentService.cancelMine(id, request.reason()));
    }
}
