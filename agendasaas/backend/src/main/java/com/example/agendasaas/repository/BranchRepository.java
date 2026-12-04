package com.example.agendasaas.repository;

import com.example.agendasaas.domain.Branch;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Branch entity.
 */
@Repository
public interface BranchRepository extends JpaRepository<Branch, Long> {
    default Optional<Branch> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<Branch> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<Branch> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select branch from Branch branch left join fetch branch.company",
        countQuery = "select count(branch) from Branch branch"
    )
    Page<Branch> findAllWithToOneRelationships(Pageable pageable);

    @Query("select branch from Branch branch left join fetch branch.company")
    List<Branch> findAllWithToOneRelationships();

    @Query("select branch from Branch branch left join fetch branch.company where branch.id =:id")
    Optional<Branch> findOneWithToOneRelationships(@Param("id") Long id);
}
