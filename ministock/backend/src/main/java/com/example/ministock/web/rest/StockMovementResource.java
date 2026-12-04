package com.example.ministock.web.rest;

import com.example.ministock.service.StockMovementQueryService;
import com.example.ministock.service.StockMovementService;
import com.example.ministock.service.criteria.StockMovementCriteria;
import com.example.ministock.service.dto.StockMovementDTO;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tech.jhipster.web.util.PaginationUtil;
import tech.jhipster.web.util.ResponseUtil;

/**
 * REST controller for managing {@link com.example.ministock.domain.StockMovement}.
 */
@RestController
@RequestMapping("/api/stock-movements")
public class StockMovementResource {

    private static final Logger LOG = LoggerFactory.getLogger(StockMovementResource.class);

    private final StockMovementService stockMovementService;

    private final StockMovementQueryService stockMovementQueryService;

    public StockMovementResource(StockMovementService stockMovementService, StockMovementQueryService stockMovementQueryService) {
        this.stockMovementService = stockMovementService;
        this.stockMovementQueryService = stockMovementQueryService;
    }

    /**
     * {@code GET  /stock-movements} : get all the Stock Movements.
     *
     * @param pageable the pagination information.
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the list of Stock Movements in body.
     */
    @GetMapping("")
    public ResponseEntity<List<StockMovementDTO>> getAllStockMovements(
        StockMovementCriteria criteria,
        @org.springdoc.core.annotations.ParameterObject Pageable pageable
    ) {
        LOG.debug("REST request to get StockMovements by criteria: {}", criteria);

        Page<StockMovementDTO> page = stockMovementQueryService.findByCriteria(criteria, pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(ServletUriComponentsBuilder.fromCurrentRequest(), page);
        return ResponseEntity.ok().headers(headers).body(page.getContent());
    }

    /**
     * {@code GET  /stock-movements/count} : count all the stockMovements.
     *
     * @param criteria the criteria which the requested entities should match.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and the count in body.
     */
    @GetMapping("/count")
    public ResponseEntity<Long> countStockMovements(StockMovementCriteria criteria) {
        LOG.debug("REST request to count StockMovements by criteria: {}", criteria);
        return ResponseEntity.ok().body(stockMovementQueryService.countByCriteria(criteria));
    }

    /**
     * {@code GET  /stock-movements/:id} : get the "id" stockMovement.
     *
     * @param id the id of the stockMovementDTO to retrieve.
     * @return the {@link ResponseEntity} with status {@code 200 (OK)} and with body the stockMovementDTO, or with status {@code 404 (Not Found)}.
     */
    @GetMapping("/{id}")
    public ResponseEntity<StockMovementDTO> getStockMovement(@PathVariable("id") Long id) {
        LOG.debug("REST request to get StockMovement : {}", id);
        Optional<StockMovementDTO> stockMovementDTO = stockMovementService.findOne(id);
        return ResponseUtil.wrapOrNotFound(stockMovementDTO);
    }
}
