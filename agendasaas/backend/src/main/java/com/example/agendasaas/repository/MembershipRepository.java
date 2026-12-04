package com.example.agendasaas.repository;

import com.example.agendasaas.domain.Membership;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Membership entity.
 */
@Repository
public interface MembershipRepository extends JpaRepository<Membership, Long> {
    @Query("select membership from Membership membership where membership.user.login = ?#{authentication.name}")
    List<Membership> findByUserIsCurrentUser();

    @Query("select membership from Membership membership join fetch membership.company where membership.user.login = :login and membership.active = true")
    List<Membership> findActiveByUserLogin(@Param("login") String login);

    default Optional<Membership> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<Membership> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<Membership> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select membership from Membership membership left join fetch membership.company left join fetch membership.user",
        countQuery = "select count(membership) from Membership membership"
    )
    Page<Membership> findAllWithToOneRelationships(Pageable pageable);

    @Query("select membership from Membership membership left join fetch membership.company left join fetch membership.user")
    List<Membership> findAllWithToOneRelationships();

    @Query(
        "select membership from Membership membership left join fetch membership.company left join fetch membership.user where membership.id =:id"
    )
    Optional<Membership> findOneWithToOneRelationships(@Param("id") Long id);
}
