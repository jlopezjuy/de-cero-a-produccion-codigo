package com.example.ministock.repository;

import com.example.ministock.domain.PurchaseItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the PurchaseItem entity.
 */
@Repository
public interface PurchaseItemRepository extends JpaRepository<PurchaseItem, Long> {
    List<PurchaseItem> findByPurchaseId(Long purchaseId);

    default Optional<PurchaseItem> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<PurchaseItem> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<PurchaseItem> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select purchaseItem from PurchaseItem purchaseItem left join fetch purchaseItem.product",
        countQuery = "select count(purchaseItem) from PurchaseItem purchaseItem"
    )
    Page<PurchaseItem> findAllWithToOneRelationships(Pageable pageable);

    @Query("select purchaseItem from PurchaseItem purchaseItem left join fetch purchaseItem.product")
    List<PurchaseItem> findAllWithToOneRelationships();

    @Query("select purchaseItem from PurchaseItem purchaseItem left join fetch purchaseItem.product where purchaseItem.id =:id")
    Optional<PurchaseItem> findOneWithToOneRelationships(@Param("id") Long id);
}
