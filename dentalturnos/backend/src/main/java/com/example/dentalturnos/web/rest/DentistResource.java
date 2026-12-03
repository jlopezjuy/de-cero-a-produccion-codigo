package com.example.dentalturnos.web.rest;

import com.example.dentalturnos.repository.DentistRepository;
import com.example.dentalturnos.service.DentistService;
import com.example.dentalturnos.service.dto.DentistDTO;
import com.example.dentalturnos.web.rest.errors.BadRequestAlertException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tech.jhipster.web.util.HeaderUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link com.example.dentalturnos.domain.Dentist}.
 */
@RestController
@RequestMapping("/api/dentists")
public class DentistResource {

    private static final Logger LOG = LoggerFactory.getLogger(DentistResource.class);

    private static final String ENTITY_NAME = "dentist";

    @Value("${jhipster.clientApp.name:dentalturnos}")
    private String applicationName;

    private final DentistService dentistService;

    private final DentistRepository dentistRepository;

    public DentistResource(DentistService dentistService, DentistRepository dentistRepository) {
        this.dentistService = dentistService;
        this.dentistRepository = dentistRepository;
    }

    /**
     * {@code POST  /dentists} : Create a new dentist.
     *
     * @param dentistDTO the dentistDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new dentistDTO, or with status {@code 400 (Bad Request)} if the dentist already has an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<DentistDTO> createDentist(@Valid @RequestBody DentistDTO dentistDTO) throws URISyntaxException {
        LOG.debug("REST request to save Dentist : {}", dentistDTO);
        if (dentistDTO.getId() != null) {
            throw new BadRequestAlertException("A new dentist cannot already have an ID", ENTITY_NAME, "idexists");
        }
        dentistDTO = dentistService.save(dentistDTO);
        return ResponseEntity.created(new URI("/api/dentists/" + dentistDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, dentistDTO.getId().toString()))
            .body(dentistDTO);
    }

    /**
     * {@code PUT  /dentists/:id} : Updates an existing dentist.
     *
     * @param id the id of the dentistDTO to save.
     * @param dentistDTO the dentistDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated dentistDTO,
     * or with status {@code 400 (Bad Request)} if the dentistDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the dentistDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<DentistDTO> updateDentist(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody DentistDTO dentistDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update Dentist : {}, {}", id, dentistDTO);
        if (dentistDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, dentistDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!dentistRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        dentistDTO = dentistService.update(dentistDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, dentistDTO.getId().toString()))
            .body(dentistDTO);
    }

    /**
     * {@code PATCH  /dentists/:id} : Partial updates given fields of an existing dentist, field will ignore if it is null
     *
     * @param id the id of the dentistDTO to save.
     * @param dentistDTO the dentistDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated dentistDTO,
     * or with status {@code 400 (Bad Request)} if the dentistDTO is not valid,
     * or with status {@code 404 (Not Found)} if the dentistDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the dentistDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<DentistDTO> partialUpdateDentist(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody DentistDTO dentistDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partially update Dentist : {}, {}", id, dentistDTO);
        if (dentistDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, dentistDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!dentistRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<DentistDTO> result = dentistService.partialUpdate(dentistDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, dentistDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /dentists} : get all the Dentists.
     *
     * @param eagerload flag to eager load entities from relationships (This is applicable for many-to-many).
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of Dentists in body.
     */
    @GetMapping("")
    public List<DentistDTO> getAllDentists(@RequestParam(name = "eagerload", required = false, defaultValue = "true") boolean eagerload) {
        LOG.debug("REST request to get all Dentists");
        if (eagerload) {
            return dentistService.findAllWithEagerRelationships();
        } else {
            return dentistService.findAll();
        }
    }

    /**
     * {@code GET  /dentists/:id} : get the "id" dentist.
     *
     * @param id the id of the dentistDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the dentistDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<DentistDTO> getDentist(@PathVariable("id") Long id) {
        LOG.debug("REST request to get Dentist : {}", id);
        Optional<DentistDTO> dentistDTO = dentistService.findOne(id);
        return ResponseUtil.wrapOrNotFound(dentistDTO);
    }

    /**
     * {@code DELETE  /dentists/:id} : delete the "id" dentist.
     *
     * @param id the id of the dentistDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDentist(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete Dentist : {}", id);
        dentistService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }
}
