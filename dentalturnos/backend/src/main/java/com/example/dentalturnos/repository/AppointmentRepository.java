package com.example.dentalturnos.repository;

import com.example.dentalturnos.domain.Appointment;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Appointment entity.
 */
@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {
    Page<Appointment> findByPatientId(Long patientId, Pageable pageable);

    boolean existsByPatientId(Long patientId);

    boolean existsByDentistId(Long dentistId);

    boolean existsByOfficeId(Long officeId);

    Optional<Appointment> findByIdAndPatientId(Long id, Long patientId);

    default Optional<Appointment> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<Appointment> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<Appointment> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select appointment from Appointment appointment left join fetch appointment.patient left join fetch appointment.dentist left join fetch appointment.office",
        countQuery = "select count(appointment) from Appointment appointment"
    )
    Page<Appointment> findAllWithToOneRelationships(Pageable pageable);

    @Query(
        "select appointment from Appointment appointment left join fetch appointment.patient left join fetch appointment.dentist left join fetch appointment.office"
    )
    List<Appointment> findAllWithToOneRelationships();

    @Query(
        "select appointment from Appointment appointment left join fetch appointment.patient left join fetch appointment.dentist left join fetch appointment.office where appointment.id =:id"
    )
    Optional<Appointment> findOneWithToOneRelationships(@Param("id") Long id);

    @Query(
        """
        select a from Appointment a
        where a.dentist.id = :dentistId
          and a.status <> com.example.dentalturnos.domain.enumeration.AppointmentStatus.CANCELLED
          and a.startAt < :to and a.endAt > :from
        """
    )
    List<Appointment> findActiveBetween(@Param("dentistId") Long dentistId, @Param("from") Instant from, @Param("to") Instant to);

    @Query(
        """
        select a from Appointment a
        where a.office.id in :officeIds
          and a.status <> com.example.dentalturnos.domain.enumeration.AppointmentStatus.CANCELLED
          and a.startAt < :to and a.endAt > :from
        """
    )
    List<Appointment> findActiveInOffices(
        @Param("officeIds") Collection<Long> officeIds,
        @Param("from") Instant from,
        @Param("to") Instant to
    );

    @Query(
        """
        select count(a) > 0 from Appointment a
        where a.dentist.id = :dentistId
          and a.status <> com.example.dentalturnos.domain.enumeration.AppointmentStatus.CANCELLED
          and a.startAt < :endAt and a.endAt > :startAt
          and (:excludedId is null or a.id <> :excludedId)
        """
    )
    boolean existsOverlapping(
        @Param("dentistId") Long dentistId,
        @Param("startAt") Instant startAt,
        @Param("endAt") Instant endAt,
        @Param("excludedId") Long excludedId
    );

    @Query(
        """
        select count(a) > 0 from Appointment a
        where a.office.id = :officeId
          and a.status <> com.example.dentalturnos.domain.enumeration.AppointmentStatus.CANCELLED
          and a.startAt < :endAt and a.endAt > :startAt
          and (:excludedId is null or a.id <> :excludedId)
        """
    )
    boolean existsOverlappingInOffice(
        @Param("officeId") Long officeId,
        @Param("startAt") Instant startAt,
        @Param("endAt") Instant endAt,
        @Param("excludedId") Long excludedId
    );

    /**
     * Makes bookings wait for each other until the transaction ends. With two exclusion constraints, simultaneous
     * inserts can deadlock in PostgreSQL; one lock taken first means there is never a cycle.
     */
    @Query(value = "select cast(pg_advisory_xact_lock(hashtext('appointment-schedule')) as text)", nativeQuery = true)
    String lockSchedule();
}
