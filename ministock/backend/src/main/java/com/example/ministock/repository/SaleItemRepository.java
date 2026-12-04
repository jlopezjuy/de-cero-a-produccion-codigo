package com.example.ministock.repository;

import com.example.ministock.domain.SaleItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the SaleItem entity.
 */
@Repository
public interface SaleItemRepository extends JpaRepository<SaleItem, Long> {
    List<SaleItem> findBySaleId(Long saleId);

    default Optional<SaleItem> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<SaleItem> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<SaleItem> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select saleItem from SaleItem saleItem left join fetch saleItem.product",
        countQuery = "select count(saleItem) from SaleItem saleItem"
    )
    Page<SaleItem> findAllWithToOneRelationships(Pageable pageable);

    @Query("select saleItem from SaleItem saleItem left join fetch saleItem.product")
    List<SaleItem> findAllWithToOneRelationships();

    @Query("select saleItem from SaleItem saleItem left join fetch saleItem.product where saleItem.id =:id")
    Optional<SaleItem> findOneWithToOneRelationships(@Param("id") Long id);
}
