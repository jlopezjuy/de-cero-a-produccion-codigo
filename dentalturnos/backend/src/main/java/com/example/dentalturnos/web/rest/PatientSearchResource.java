package com.example.dentalturnos.web.rest;

import com.example.dentalturnos.service.PatientSearchService;
import com.example.dentalturnos.service.dto.PatientDTO;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.PaginationUtil;

/**
 * Patient lookup for reception. Access is restricted to ROLE_ADMIN by the /api/patients/** rule in SecurityConfiguration.
 */
@RestController
@RequestMapping("/api/patients")
public class PatientSearchResource {

    private final PatientSearchService patientSearchService;

    public PatientSearchResource(PatientSearchService patientSearchService) {
        this.patientSearchService = patientSearchService;
    }

    @GetMapping("/search")
    public ResponseEntity<List<PatientDTO>> search(@RequestParam(name = "q", defaultValue = "") String term, @ParameterObject Pageable pageable) {
        Page<PatientDTO> page = patientSearchService.search(term, pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }
}
