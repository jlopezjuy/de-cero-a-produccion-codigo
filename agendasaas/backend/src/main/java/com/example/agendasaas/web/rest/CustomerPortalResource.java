package com.example.agendasaas.web.rest;

import com.example.agendasaas.service.CustomerPortalService;
import com.example.agendasaas.service.dto.CatalogDTO;
import com.example.agendasaas.service.dto.MyBookingDTO;
import com.example.agendasaas.service.dto.NewBookingRequest;
import jakarta.validation.Valid;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** CU4 and CU5: what a customer does in their own company. Only ROLE_CUSTOMER reaches it (rule in SecurityConfiguration). */
@RestController
@RequestMapping("/api/me")
public class CustomerPortalResource {

    private final CustomerPortalService portal;

    public CustomerPortalResource(CustomerPortalService portal) {
        this.portal = portal;
    }

    @GetMapping("/catalog")
    public CatalogDTO catalog() {
        return portal.catalog();
    }

    /** Free starts (ISO instants) of a professional for a service on a day of the company's calendar. */
    @GetMapping("/availability")
    public List<Instant> availability(
        @RequestParam Long serviceId,
        @RequestParam Long professionalId,
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return portal.availability(serviceId, professionalId, date);
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    public MyBookingDTO book(@Valid @RequestBody NewBookingRequest request) {
        return portal.book(request);
    }

    @GetMapping("/bookings")
    public List<MyBookingDTO> mine() {
        return portal.mine();
    }

    @PostMapping("/bookings/{id}/cancel")
    public MyBookingDTO cancel(@PathVariable Long id) {
        return portal.cancel(id);
    }
}
