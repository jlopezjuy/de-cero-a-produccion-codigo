package com.example.agendasaas.repository;

import com.example.agendasaas.domain.Booking;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Booking entity.
 */
@Repository
public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {
    default Optional<Booking> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<Booking> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<Booking> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select booking from Booking booking left join fetch booking.company left join fetch booking.branch left join fetch booking.employee left join fetch booking.service left join fetch booking.customer",
        countQuery = "select count(booking) from Booking booking"
    )
    Page<Booking> findAllWithToOneRelationships(Pageable pageable);

    @Query(
        "select booking from Booking booking left join fetch booking.company left join fetch booking.branch left join fetch booking.employee left join fetch booking.service left join fetch booking.customer"
    )
    List<Booking> findAllWithToOneRelationships();

    @Query(
        "select booking from Booking booking left join fetch booking.company left join fetch booking.branch left join fetch booking.employee left join fetch booking.service left join fetch booking.customer where booking.id =:id"
    )
    Optional<Booking> findOneWithToOneRelationships(@Param("id") Long id);

    /** True when the employee has another active booking that overlaps [startAt, endAt). Same rule as the booking_no_overlap constraint. */
    @Query(
        """
        select count(b) > 0 from Booking b
        where b.employee.id = :employeeId
          and b.status <> com.example.agendasaas.domain.enumeration.BookingStatus.CANCELLED
          and b.startAt < :endAt and b.endAt > :startAt
          and (:excludedId is null or b.id <> :excludedId)
        """
    )
    boolean existsOverlapping(
        @Param("employeeId") Long employeeId,
        @Param("startAt") java.time.Instant startAt,
        @Param("endAt") java.time.Instant endAt,
        @Param("excludedId") Long excludedId
    );

    /** Active bookings of the employee that touch [from, to): what the availability of a day subtracts. */
    @Query(
        """
        select b from Booking b
        where b.employee.id = :employeeId
          and b.status <> com.example.agendasaas.domain.enumeration.BookingStatus.CANCELLED
          and b.startAt < :to and b.endAt > :from
        """
    )
    List<Booking> findActiveBetween(@Param("employeeId") Long employeeId, @Param("from") java.time.Instant from, @Param("to") java.time.Instant to);

    /** The bookings of one customer, newest first, with what a list needs already loaded. */
    @Query(
        """
        select b from Booking b
        join fetch b.employee join fetch b.service join fetch b.branch
        where b.customer.id = :customerId
        order by b.startAt desc
        """
    )
    List<Booking> findOfCustomer(@Param("customerId") Long customerId);
}
