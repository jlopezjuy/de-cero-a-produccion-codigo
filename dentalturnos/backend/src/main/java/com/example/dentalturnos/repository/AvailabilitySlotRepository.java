package com.example.dentalturnos.repository;

import com.example.dentalturnos.domain.AvailabilitySlot;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the AvailabilitySlot entity.
 */
@Repository
public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot, Long> {
    boolean existsByDentistId(Long dentistId);

    boolean existsByOfficeId(Long officeId);

    @Query("select s from AvailabilitySlot s join fetch s.office where s.dentist.id = :dentistId and s.dayOfWeek = :day")
    List<AvailabilitySlot> findWindows(@Param("dentistId") Long dentistId, @Param("day") com.example.dentalturnos.domain.enumeration.Weekday day);

    default Optional<AvailabilitySlot> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<AvailabilitySlot> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<AvailabilitySlot> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select availabilitySlot from AvailabilitySlot availabilitySlot left join fetch availabilitySlot.dentist left join fetch availabilitySlot.office",
        countQuery = "select count(availabilitySlot) from AvailabilitySlot availabilitySlot"
    )
    Page<AvailabilitySlot> findAllWithToOneRelationships(Pageable pageable);

    @Query(
        "select availabilitySlot from AvailabilitySlot availabilitySlot left join fetch availabilitySlot.dentist left join fetch availabilitySlot.office"
    )
    List<AvailabilitySlot> findAllWithToOneRelationships();

    @Query(
        "select availabilitySlot from AvailabilitySlot availabilitySlot left join fetch availabilitySlot.dentist left join fetch availabilitySlot.office where availabilitySlot.id =:id"
    )
    Optional<AvailabilitySlot> findOneWithToOneRelationships(@Param("id") Long id);
}
