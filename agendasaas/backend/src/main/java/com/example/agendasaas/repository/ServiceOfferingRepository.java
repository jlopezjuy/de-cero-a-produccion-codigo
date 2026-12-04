package com.example.agendasaas.repository;

import com.example.agendasaas.domain.ServiceOffering;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the ServiceOffering entity.
 */
@Repository
public interface ServiceOfferingRepository extends JpaRepository<ServiceOffering, Long> {
    default Optional<ServiceOffering> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<ServiceOffering> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<ServiceOffering> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select serviceOffering from ServiceOffering serviceOffering left join fetch serviceOffering.company",
        countQuery = "select count(serviceOffering) from ServiceOffering serviceOffering"
    )
    Page<ServiceOffering> findAllWithToOneRelationships(Pageable pageable);

    @Query("select serviceOffering from ServiceOffering serviceOffering left join fetch serviceOffering.company")
    List<ServiceOffering> findAllWithToOneRelationships();

    @Query(
        "select serviceOffering from ServiceOffering serviceOffering left join fetch serviceOffering.company where serviceOffering.id =:id"
    )
    Optional<ServiceOffering> findOneWithToOneRelationships(@Param("id") Long id);
}
