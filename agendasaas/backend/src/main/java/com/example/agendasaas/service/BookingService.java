package com.example.agendasaas.service;

import com.example.agendasaas.domain.Booking;
import com.example.agendasaas.domain.enumeration.BookingStatus;
import com.example.agendasaas.domain.Customer;
import com.example.agendasaas.domain.ServiceOffering;
import com.example.agendasaas.domain.Employee;
import com.example.agendasaas.domain.Branch;
import com.example.agendasaas.repository.BookingRepository;
import com.example.agendasaas.service.dto.BookingDTO;
import com.example.agendasaas.service.mapper.BookingMapper;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link com.example.agendasaas.domain.Booking}.
 */
@Service
@Transactional
public class BookingService {

    private static final Logger LOG = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository bookingRepository;

    private final BookingMapper bookingMapper;

    private final TenantGuard guard;

    public BookingService(TenantGuard guard, BookingRepository bookingRepository, BookingMapper bookingMapper) {
        this.bookingRepository = bookingRepository;
        this.bookingMapper = bookingMapper;
        this.guard = guard;
    }

    private void checkTenant(com.example.agendasaas.service.dto.BookingDTO dto) {
        guard.companyFor(dto.getCompany());
        guard.requireOwn(Branch.class, dto.getBranch() == null ? null : dto.getBranch().getId(), "booking", "branch");
        guard.requireOwn(Employee.class, dto.getEmployee() == null ? null : dto.getEmployee().getId(), "booking", "employee");
        guard.requireOwn(ServiceOffering.class, dto.getService() == null ? null : dto.getService().getId(), "booking", "service");
        guard.requireOwn(Customer.class, dto.getCustomer() == null ? null : dto.getCustomer().getId(), "booking", "customer");
    }


    private void rejectOverlap(Booking booking) {
        if (booking.getStartAt() != null && booking.getEndAt() != null && booking.getEndAt().isBefore(booking.getStartAt())) {
            throw new InvalidTimeRangeException();
        }
        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getEmployee() == null) {
            return;
        }
        if (bookingRepository.existsOverlapping(booking.getEmployee().getId(), booking.getStartAt(), booking.getEndAt(), booking.getId())) {
            throw new BookingOverlapException();
        }
    }

    /** The check above gives the clear error; the constraint catches two requests that pass it at the same time. */
    private <T> T reportingOverlaps(java.util.function.Supplier<T> action) {
        try {
            return action.get();
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            for (Throwable cause = e; cause != null; cause = cause.getCause()) {
                if (cause instanceof java.sql.SQLException sql && "23P01".equals(sql.getSQLState())) {
                    throw new BookingOverlapException();
                }
            }
            throw e;
        }
    }

    /** Persists a booking built by the server (not by a DTO): same overlap rules and the same 409 when two requests race. */
    public Booking create(Booking booking) {
        return reportingOverlaps(() -> {
            rejectOverlap(booking);
            return bookingRepository.saveAndFlush(booking);
        });
    }

    /**
     * Save a booking.
     *
     * @param bookingDTO the entity to save.
     * @return the persisted entity.
     */
    public BookingDTO save(BookingDTO bookingDTO) {
        LOG.debug("Request to save Booking : {}", bookingDTO);
        checkTenant(bookingDTO);
        return reportingOverlaps(() -> {
            Booking booking = bookingMapper.toEntity(bookingDTO);
            booking.setCompany(guard.companyReference(guard.companyFor(bookingDTO.getCompany())));
            rejectOverlap(booking);
            return bookingMapper.toDto(bookingRepository.saveAndFlush(booking));
        });
    }

    /**
     * Update a booking.
     *
     * @param bookingDTO the entity to save.
     * @return the persisted entity.
     */
    public BookingDTO update(BookingDTO bookingDTO) {
        LOG.debug("Request to update Booking : {}", bookingDTO);
        checkTenant(bookingDTO);
        return reportingOverlaps(() -> {
            Booking booking = bookingMapper.toEntity(bookingDTO);
            booking.setCompany(guard.companyReference(guard.companyFor(bookingDTO.getCompany())));
            rejectOverlap(booking);
            return bookingMapper.toDto(bookingRepository.saveAndFlush(booking));
        });
    }

    /**
     * Partially update a booking.
     *
     * @param bookingDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<BookingDTO> partialUpdate(BookingDTO bookingDTO) {
        LOG.debug("Request to partially update Booking : {}", bookingDTO);

        checkTenant(bookingDTO);
        return bookingRepository
            .findById(bookingDTO.getId())
            .map(existingBooking -> {
                bookingMapper.partialUpdate(existingBooking, bookingDTO);
                rejectOverlap(existingBooking);

                return existingBooking;
            })
            .map(bookingRepository::save)
            .map(bookingMapper::toDto);
    }

    /**
     * Get all the bookings with eager load of many-to-many relationships.
     *
     * @return the list of entities.
     */
    public Page<BookingDTO> findAllWithEagerRelationships(Pageable pageable) {
        return bookingRepository.findAllWithEagerRelationships(pageable).map(bookingMapper::toDto);
    }

    /**
     * Get one booking by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<BookingDTO> findOne(Long id) {
        LOG.debug("Request to get Booking : {}", id);
        return bookingRepository.findOneWithEagerRelationships(id).map(bookingMapper::toDto);
    }

    /**
     * Delete the booking by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        LOG.debug("Request to delete Booking : {}", id);
        bookingRepository.deleteById(id);
    }
}
