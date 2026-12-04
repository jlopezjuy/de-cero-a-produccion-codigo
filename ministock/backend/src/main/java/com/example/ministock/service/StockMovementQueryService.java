package com.example.ministock.service;

import com.example.ministock.domain.*; // for static metamodels
import com.example.ministock.domain.StockMovement;
import com.example.ministock.repository.StockMovementRepository;
import com.example.ministock.service.criteria.StockMovementCriteria;
import com.example.ministock.service.dto.StockMovementDTO;
import com.example.ministock.service.mapper.StockMovementMapper;
import jakarta.persistence.criteria.JoinType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tech.jhipster.service.QueryService;

/**
 * Service for executing complex queries for {@link StockMovement} entities in the database.
 * The main input is a {@link StockMovementCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link Page} of {@link StockMovementDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class StockMovementQueryService extends QueryService<StockMovement> {

    private static final Logger LOG = LoggerFactory.getLogger(StockMovementQueryService.class);

    private final StockMovementRepository stockMovementRepository;

    private final StockMovementMapper stockMovementMapper;

    public StockMovementQueryService(StockMovementRepository stockMovementRepository, StockMovementMapper stockMovementMapper) {
        this.stockMovementRepository = stockMovementRepository;
        this.stockMovementMapper = stockMovementMapper;
    }

    /**
     * Return a {@link Page} of {@link StockMovementDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @param page The page, which should be returned.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public Page<StockMovementDTO> findByCriteria(StockMovementCriteria criteria, Pageable page) {
        LOG.debug("find by criteria : {}, page: {}", criteria, page);
        final Specification<StockMovement> specification = createSpecification(criteria);
        return stockMovementRepository.findAll(specification, page).map(stockMovementMapper::toDto);
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(StockMovementCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<StockMovement> specification = createSpecification(criteria);
        return stockMovementRepository.count(specification);
    }

    /**
     * Function to convert {@link StockMovementCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<StockMovement> createSpecification(StockMovementCriteria criteria) {
        Specification<StockMovement> specification = Specification.unrestricted();
        specification = specification.and((root, query, builder) -> {
            if (Long.class != query.getResultType()) {
                root.fetch(StockMovement_.product, JoinType.LEFT);
                root.fetch(StockMovement_.createdBy, JoinType.LEFT);
            }
            return null;
        });
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), StockMovement_.id),
                    buildSpecification(criteria.getType(), StockMovement_.type),
                    buildRangeSpecification(criteria.getQuantity(), StockMovement_.quantity),
                    buildRangeSpecification(criteria.getStockAfter(), StockMovement_.stockAfter),
                    buildRangeSpecification(criteria.getOccurredAt(), StockMovement_.occurredAt),
                    buildStringSpecification(criteria.getNote(), StockMovement_.note),
                    buildSpecification(criteria.getProductId(), root -> root.join(StockMovement_.product, JoinType.LEFT).get(Product_.id)),
                    buildSpecification(criteria.getCreatedById(), root -> root.join(StockMovement_.createdBy, JoinType.LEFT).get(User_.id))
                )
            );
        }
        return specification;
    }
}
