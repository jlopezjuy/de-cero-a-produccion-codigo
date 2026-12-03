package com.example.dentalturnos.web.rest;

import com.example.dentalturnos.service.PatientCatalogService;
import com.example.dentalturnos.service.dto.DentistSummaryDTO;
import com.example.dentalturnos.service.dto.FreeSlotDTO;
import com.example.dentalturnos.service.dto.SpecialtySummaryDTO;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tech.jhipster.web.util.ResponseUtil;

/**
 * Read-only catalog for patients choosing an appointment. Restricted to ROLE_PATIENT by the /api/me/** rule.
 */
@RestController
@RequestMapping("/api/me")
public class PatientCatalogResource {

    private final PatientCatalogService catalog;

    public PatientCatalogResource(PatientCatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/specialties")
    public List<SpecialtySummaryDTO> specialties() {
        return catalog.specialties();
    }

    @GetMapping("/dentists")
    public List<DentistSummaryDTO> dentists(@RequestParam(name = "specialtyId", required = false) Long specialtyId) {
        return catalog.dentists(specialtyId);
    }

    @GetMapping("/dentists/{id}/free-slots")
    public ResponseEntity<List<FreeSlotDTO>> freeSlots(
        @PathVariable("id") Long id,
        @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return ResponseUtil.wrapOrNotFound(catalog.freeSlots(id, date));
    }
}
