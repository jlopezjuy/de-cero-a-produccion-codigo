package com.example.ministock.web.rest;

import com.example.ministock.repository.PurchaseItemRepository;
import com.example.ministock.service.PurchaseItemService;
import com.example.ministock.service.dto.PurchaseItemDTO;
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
 * REST controller for managing {@link com.example.ministock.domain.PurchaseItem}.
 */
@RestController
@RequestMapping("/api/purchase-items")
public class PurchaseItemResource {

    private static final Logger LOG = LoggerFactory.getLogger(PurchaseItemResource.class);

    private static final String ENTITY_NAME = "purchaseItem";

    @Value("${jhipster.clientApp.name:ministock}")
    private String applicationName;

    private final PurchaseItemService purchaseItemService;

    private final PurchaseItemRepository purchaseItemRepository;

    public PurchaseItemResource(PurchaseItemService purchaseItemService, PurchaseItemRepository purchaseItemRepository) {
        this.purchaseItemService = purchaseItemService;
        this.purchaseItemRepository = purchaseItemRepository;
    }

    /**
     * {@code POST  /purchase-items} : Create a new purchaseItem.
     *
     * @param purchaseItemDTO the purchaseItemDTO to create.
     * @return the {@link ResponseEntity} with status {@code 201 (Created)} and with body the new purchaseItemDTO, or with status {@code 400 (Bad Request)} if the purchaseItem already has an ID.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PostMapping("")
    public ResponseEntity<PurchaseItemDTO> createPurchaseItem(@Valid @RequestBody PurchaseItemDTO purchaseItemDTO)
        throws URISyntaxException {
        LOG.debug("REST request to save PurchaseItem : {}", purchaseItemDTO);
        if (purchaseItemDTO.getId() != null) {
            throw new BadRequestAlertException("A new purchaseItem cannot already have an ID", ENTITY_NAME, "idexists");
        }
        purchaseItemDTO = purchaseItemService.save(purchaseItemDTO);
        return ResponseEntity.created(new URI("/api/purchase-items/" + purchaseItemDTO.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(applicationName, true, ENTITY_NAME, purchaseItemDTO.getId().toString()))
            .body(purchaseItemDTO);
    }

    /**
     * {@code PUT  /purchase-items/:id} : Updates an existing purchaseItem.
     *
     * @param id the id of the purchaseItemDTO to save.
     * @param purchaseItemDTO the purchaseItemDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated purchaseItemDTO,
     * or with status {@code 400 (Bad Request)} if the purchaseItemDTO is not valid,
     * or with status {@code 500 (Internal Server Error)} if the purchaseItemDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PutMapping("/{id}")
    public ResponseEntity<PurchaseItemDTO> updatePurchaseItem(
        @PathVariable(value = "id", required = false) final Long id,
        @Valid @RequestBody PurchaseItemDTO purchaseItemDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to update PurchaseItem : {}, {}", id, purchaseItemDTO);
        if (purchaseItemDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, purchaseItemDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!purchaseItemRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        purchaseItemDTO = purchaseItemService.update(purchaseItemDTO);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, purchaseItemDTO.getId().toString()))
            .body(purchaseItemDTO);
    }

    /**
     * {@code PATCH  /purchase-items/:id} : Partial updates given fields of an existing purchaseItem, field will ignore if it is null
     *
     * @param id the id of the purchaseItemDTO to save.
     * @param purchaseItemDTO the purchaseItemDTO to update.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the updated purchaseItemDTO,
     * or with status {@code 400 (Bad Request)} if the purchaseItemDTO is not valid,
     * or with status {@code 404 (Not Found)} if the purchaseItemDTO is not found,
     * or with status {@code 500 (Internal Server Error)} if the purchaseItemDTO couldn't be updated.
     * @throws URISyntaxException if the Location URI syntax is incorrect.
     */
    @PatchMapping(value = "/{id}", consumes = { "application/json", "application/merge-patch+json" })
    public ResponseEntity<PurchaseItemDTO> partialUpdatePurchaseItem(
        @PathVariable(value = "id", required = false) final Long id,
        @NotNull @RequestBody PurchaseItemDTO purchaseItemDTO
    ) throws URISyntaxException {
        LOG.debug("REST request to partially update PurchaseItem : {}, {}", id, purchaseItemDTO);
        if (purchaseItemDTO.getId() == null) {
            throw new BadRequestAlertException("Invalid id", ENTITY_NAME, "idnull");
        }
        if (!Objects.equals(id, purchaseItemDTO.getId())) {
            throw new BadRequestAlertException("Invalid ID", ENTITY_NAME, "idinvalid");
        }

        if (!purchaseItemRepository.existsById(id)) {
            throw new BadRequestAlertException("Entity not found", ENTITY_NAME, "idnotfound");
        }

        Optional<PurchaseItemDTO> result = purchaseItemService.partialUpdate(purchaseItemDTO);

        return ResponseUtil.wrapOrNotFound(
            result,
            HeaderUtil.createEntityUpdateAlert(applicationName, true, ENTITY_NAME, purchaseItemDTO.getId().toString())
        );
    }

    /**
     * {@code GET  /purchase-items} : get all the Purchase Items.
     *
     * @param eagerload flag to eager load entities from relationships (This is applicable for many-to-many).
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of Purchase Items in body.
     */
    @GetMapping("")
    public List<PurchaseItemDTO> getAllPurchaseItems(
        @RequestParam(name = "eagerload", required = false, defaultValue = "true") boolean eagerload
    ) {
        LOG.debug("REST request to get all PurchaseItems");
        if (eagerload) {
            return purchaseItemService.findAllWithEagerRelationships();
        } else {
            return purchaseItemService.findAll();
        }
    }

    /**
     * {@code GET  /purchase-items/:id} : get the "id" purchaseItem.
     *
     * @param id the id of the purchaseItemDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the purchaseItemDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<PurchaseItemDTO> getPurchaseItem(@PathVariable("id") Long id) {
        LOG.debug("REST request to get PurchaseItem : {}", id);
        Optional<PurchaseItemDTO> purchaseItemDTO = purchaseItemService.findOne(id);
        return ResponseUtil.wrapOrNotFound(purchaseItemDTO);
    }

    /**
     * {@code DELETE  /purchase-items/:id} : delete the "id" purchaseItem.
     *
     * @param id the id of the purchaseItemDTO to delete.
     * @return the {@link ResponseEntity} with status {@code 204 (NO_CONTENT)}.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePurchaseItem(@PathVariable("id") Long id) {
        LOG.debug("REST request to delete PurchaseItem : {}", id);
        purchaseItemService.delete(id);
        return ResponseEntity.noContent()
            .headers(HeaderUtil.createEntityDeletionAlert(applicationName, true, ENTITY_NAME, id.toString()))
            .build();
    }
}
