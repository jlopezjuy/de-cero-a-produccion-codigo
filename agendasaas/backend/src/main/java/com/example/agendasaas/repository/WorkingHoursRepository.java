package com.example.agendasaas.repository;

import com.example.agendasaas.domain.WorkingHours;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the WorkingHours entity.
 */
@Repository
public interface WorkingHoursRepository extends JpaRepository<WorkingHours, Long> {
    List<WorkingHours> findByEmployeeIdAndWeekday(Long employeeId, com.example.agendasaas.domain.enumeration.Weekday weekday);

    default Optional<WorkingHours> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<WorkingHours> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<WorkingHours> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select workingHours from WorkingHours workingHours left join fetch workingHours.company left join fetch workingHours.employee",
        countQuery = "select count(workingHours) from WorkingHours workingHours"
    )
    Page<WorkingHours> findAllWithToOneRelationships(Pageable pageable);

    @Query("select workingHours from WorkingHours workingHours left join fetch workingHours.company left join fetch workingHours.employee")
    List<WorkingHours> findAllWithToOneRelationships();

    @Query(
        "select workingHours from WorkingHours workingHours left join fetch workingHours.company left join fetch workingHours.employee where workingHours.id =:id"
    )
    Optional<WorkingHours> findOneWithToOneRelationships(@Param("id") Long id);
}
