package com.example.dentalturnos.service;

import com.example.dentalturnos.repository.PatientRepository;
import com.example.dentalturnos.service.dto.PatientDTO;
import com.example.dentalturnos.service.mapper.PatientMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reception's patient lookup: by the start of the document number or any part of the last name.
 */
@Service
@Transactional(readOnly = true)
public class PatientSearchService {

    private static final Sort BY_NAME = Sort.by("lastName", "firstName");

    private final PatientRepository patientRepository;
    private final PatientMapper patientMapper;

    public PatientSearchService(PatientRepository patientRepository, PatientMapper patientMapper) {
        this.patientRepository = patientRepository;
        this.patientMapper = patientMapper;
    }

    public Page<PatientDTO> search(String term, Pageable pageable) {
        Pageable ordered = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), BY_NAME);
        String trimmed = term == null ? "" : term.trim();
        if (trimmed.isEmpty()) {
            return patientRepository.findAll(ordered).map(patientMapper::toDto);
        }
        return patientRepository.search(escapeLike(trimmed), ordered).map(patientMapper::toDto);
    }

    /** The user typed text, not a pattern: neutralise the LIKE wildcards. */
    static String escapeLike(String term) {
        return term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
