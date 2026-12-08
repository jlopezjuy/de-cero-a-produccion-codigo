package com.example.dentalturnos.repository;

import com.example.dentalturnos.domain.Dentist;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Dentist entity.
 *
 * When extending this class, extend DentistRepositoryWithBagRelationships too.
 * For more information refer to https://github.com/jhipster/generator-jhipster/issues/17990.
 */
@Repository
public interface DentistRepository extends DentistRepositoryWithBagRelationships, JpaRepository<Dentist, Long> {
    boolean existsBySpecialtiesesId(Long specialtyId);

    @Query(
        """
        select distinct d from Dentist d left join d.specialtieses sp
        where d.active = true and (:specialtyId is null or sp.id = :specialtyId)
        order by d.lastName, d.firstName
        """
    )
    List<Dentist> findActive(@Param("specialtyId") Long specialtyId);

    default Optional<Dentist> findOneWithEagerRelationships(Long id) {
        return this.fetchBagRelationships(this.findById(id));
    }

    default List<Dentist> findAllWithEagerRelationships() {
        return this.fetchBagRelationships(this.findAll());
    }

    default Page<Dentist> findAllWithEagerRelationships(Pageable pageable) {
        return this.fetchBagRelationships(this.findAll(pageable));
    }
}
