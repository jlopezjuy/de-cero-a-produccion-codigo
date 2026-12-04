package com.example.ministock.web.rest;

import com.example.ministock.repository.SaleItemRepository;
import com.example.ministock.service.SaleItemService;
import com.example.ministock.service.dto.SaleItemDTO;
import com.example.ministock.web.rest.errors.BadRequestAlertException;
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
 * REST controller for managing {@link com.example.ministock.domain.SaleItem}.
 */
@RestController
@RequestMapping("/api/sale-items")
public class SaleItemResource {

    private static final Logger LOG = LoggerFactory.getLogger(SaleItemResource.class);

    private static final String ENTITY_NAME = "saleItem";

    @Value("${jhipster.clientApp.name:ministock}")
    private String applicationName;

    private final SaleItemService saleItemService;

    private final SaleItemRepository saleItemRepository;

    public SaleItemResource(SaleItemService saleItemService, SaleItemRepository saleItemRepository) {
        this.saleItemService = saleItemService;
        this.saleItemRepository = saleItemRepository;
    }

    /**
     * {@code POST  /sale-items} : Create a new saleItem.
     *
     * @param saleItemDTO the saleItemDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new saleItemDTO, or with status {@code 400 (Bad Request)} if the saleItem already has an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<SaleItemDTO> createSaleItem(@Valid @RequestBody SaleItemDTO saleItemDTO) throws URISyntaxException {
        LOG.debug("REST request to save SaleItem : {}", saleItemDTO);
        if (saleItemDTO.getId() != null) {
            throw new BadRequestAlertException("A new saleItem cannot already have an ID", ENTITY_NAME, "idexists");
        }
        saleItemDTO = saleItemService.save(saleItemDTO);
        return ResponseEntity.created(new URI("/api/sale-items/" + saleItemDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, saleItemDTO.getId().toString()))
            .body(saleItemDTO);
    }

    /**
     * {@code PUT  /sale-items/:id} : Updates an existing saleItem.
     *
     * @param id the id of the saleItemDTO to save.
     * @param saleItemDTO the saleItemDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated saleItemDTO,
     * or with status {@code 400 (Bad Request)} if the saleItemDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the saleItemDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<SaleItemDTO> updateSaleItem(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody SaleItemDTO saleItemDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update SaleItem : {}, {}", id, saleItemDTO);
        if (saleItemDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, saleItemDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!saleItemRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        saleItemDTO = saleItemService.update(saleItemDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, saleItemDTO.getId().toString()))
            .body(saleItemDTO);
    }

    /**
     * {@code PATCH  /sale-items/:id} : Partial updates given fields of an existing saleItem, field will ignore if it is null
     *
     * @param id the id of the saleItemDTO to save.
     * @param saleItemDTO the saleItemDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated saleItemDTO,
     * or with status {@code 400 (Bad Request)} if the saleItemDTO is not valid,
     * or with status {@code 404 (Not Found)} if the saleItemDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the saleItemDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<SaleItemDTO> partialUpdateSaleItem(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody SaleItemDTO saleItemDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partially update SaleItem : {}, {}", id, saleItemDTO);
        if (saleItemDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, saleItemDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!saleItemRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<SaleItemDTO> result = saleItemService.partialUpdate(saleItemDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, saleItemDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /sale-items} : get all the Sale Items.
     *
     * @param eagerload flag to eager load entities from relationships (This is applicable for many-to-many).
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of Sale Items in body.
     */
    @GetMapping("")
    public List<SaleItemDTO> getAllSaleItems(@RequestParam(name = "eagerload", required = false, defaultValue = "true") boolean eagerload) {
        LOG.debug("REST request to get all SaleItems");
        if (eagerload) {
            return saleItemService.findAllWithEagerRelationships();
        } else {
            return saleItemService.findAll();
        }
    }

    /**
     * {@code GET  /sale-items/:id} : get the "id" saleItem.
     *
     * @param id the id of the saleItemDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the saleItemDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<SaleItemDTO> getSaleItem(@PathVariable("id") Long id) {
        LOG.debug("REST request to get SaleItem : {}", id);
        Optional<SaleItemDTO> saleItemDTO = saleItemService.findOne(id);
        return ResponseUtil.wrapOrNotFound(saleItemDTO);
    }

    /**
     * {@code DELETE  /sale-items/:id} : delete the "id" saleItem.
     *
     * @param id the id of the saleItemDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSaleItem(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete SaleItem : {}", id);
        saleItemService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }
}
