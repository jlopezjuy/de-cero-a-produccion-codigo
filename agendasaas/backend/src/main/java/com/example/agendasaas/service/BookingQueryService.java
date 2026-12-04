package com.example.agendasaas.service;

import com.example.agendasaas.domain.*; // for static metamodels
import com.example.agendasaas.domain.Booking;
import com.example.agendasaas.repository.BookingRepository;
import com.example.agendasaas.service.criteria.BookingCriteria;
import com.example.agendasaas.service.dto.BookingDTO;
import com.example.agendasaas.service.mapper.BookingMapper;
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
 * Service for executing complex queries for {@link Booking} entities in the database.
 * The main input is a {@link BookingCriteria} which gets converted to {@link Specification},
 * in a way that all the filters must apply.
 * It returns a {@link Page} of {@link BookingDTO} which fulfills the criteria.
 */
@Service
@Transactional(readOnly = true)
public class BookingQueryService extends QueryService<Booking> {

    private static final Logger LOG = LoggerFactory.getLogger(BookingQueryService.class);

    private final BookingRepository bookingRepository;

    private final BookingMapper bookingMapper;

    public BookingQueryService(BookingRepository bookingRepository, BookingMapper bookingMapper) {
        this.bookingRepository = bookingRepository;
        this.bookingMapper = bookingMapper;
    }

    /**
     * Return a {@link Page} of {@link BookingDTO} which matches the criteria from the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @param page The page, which should be returned.
     * @return the matching entities.
     */
    @Transactional(readOnly = true)
    public Page<BookingDTO> findByCriteria(BookingCriteria criteria, Pageable page) {
        LOG.debug("find by criteria : {}, page: {}", criteria, page);
        final Specification<Booking> specification = createSpecification(criteria);
        return bookingRepository.findAll(specification, page).map(bookingMapper::toDto);
    }

    /**
     * Return the number of matching entities in the database.
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the number of matching entities.
     */
    @Transactional(readOnly = true)
    public long countByCriteria(BookingCriteria criteria) {
        LOG.debug("count by criteria : {}", criteria);
        final Specification<Booking> specification = createSpecification(criteria);
        return bookingRepository.count(specification);
    }

    /**
     * Function to convert {@link BookingCriteria} to a {@link Specification}
     * @param criteria The object which holds all the filters, which the entities should match.
     * @return the matching {@link Specification} of the entity.
     */
    protected Specification<Booking> createSpecification(BookingCriteria criteria) {
        Specification<Booking> specification = Specification.unrestricted();
        specification = specification.and((root, query, builder) -> {
            if (Long.class != query.getResultType()) {
                root.fetch(Booking_.company, JoinType.LEFT);
                root.fetch(Booking_.branch, JoinType.LEFT);
                root.fetch(Booking_.employee, JoinType.LEFT);
                root.fetch(Booking_.service, JoinType.LEFT);
                root.fetch(Booking_.customer, JoinType.LEFT);
            }
            return null;
        });
        if (criteria != null) {
            // This has to be called first, because the distinct method returns null
            specification = specification.and(
                Specification.allOf(
                    Boolean.TRUE.equals(criteria.getDistinct()) ? distinct(criteria.getDistinct()) : Specification.unrestricted(),
                    buildRangeSpecification(criteria.getId(), Booking_.id),
                    buildRangeSpecification(criteria.getStartAt(), Booking_.startAt),
                    buildRangeSpecification(criteria.getEndAt(), Booking_.endAt),
                    buildSpecification(criteria.getStatus(), Booking_.status),
                    buildStringSpecification(criteria.getNotes(), Booking_.notes),
                    buildSpecification(criteria.getCompanyId(), root -> root.join(Booking_.company, JoinType.LEFT).get(Company_.id)),
                    buildSpecification(criteria.getBranchId(), root -> root.join(Booking_.branch, JoinType.LEFT).get(Branch_.id)),
                    buildSpecification(criteria.getEmployeeId(), root -> root.join(Booking_.employee, JoinType.LEFT).get(Employee_.id)),
                    buildSpecification(criteria.getServiceId(), root ->
                        root.join(Booking_.service, JoinType.LEFT).get(ServiceOffering_.id)
                    ),
                    buildSpecification(criteria.getCustomerId(), root -> root.join(Booking_.customer, JoinType.LEFT).get(Customer_.id))
                )
            );
        }
        return specification;
    }
}
