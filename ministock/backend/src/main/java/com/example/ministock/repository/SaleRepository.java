package com.example.ministock.repository;

import com.example.ministock.domain.Sale;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Sale entity.
 */
@Repository
public interface SaleRepository extends JpaRepository<Sale, Long>, JpaSpecificationExecutor<Sale> {
    @Query(
        "select sale.paymentMethod, count(sale), coalesce(sum(sale.total), 0) from Sale sale " +
        "where sale.status = com.example.ministock.domain.enumeration.SaleStatus.COMPLETED and sale.soldAt >= :from and sale.soldAt < :to " +
        "group by sale.paymentMethod order by sale.paymentMethod"
    )
    List<Object[]> totalsByPaymentMethod(@Param("from") java.time.Instant from, @Param("to") java.time.Instant to);

    @Query(
        "select sale.seller.login, count(sale), coalesce(sum(sale.total), 0) from Sale sale " +
        "where sale.status = com.example.ministock.domain.enumeration.SaleStatus.COMPLETED and sale.soldAt >= :from and sale.soldAt < :to " +
        "group by sale.seller.login order by sale.seller.login"
    )
    List<Object[]> totalsBySeller(@Param("from") java.time.Instant from, @Param("to") java.time.Instant to);

    @Query("select sale from Sale sale where sale.seller.login = ?#{authentication.name}")
    List<Sale> findBySellerIsCurrentUser();

    default Optional<Sale> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<Sale> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<Sale> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select sale from Sale sale left join fetch sale.customer left join fetch sale.seller",
        countQuery = "select count(sale) from Sale sale"
    )
    Page<Sale> findAllWithToOneRelationships(Pageable pageable);

    @Query("select sale from Sale sale left join fetch sale.customer left join fetch sale.seller")
    List<Sale> findAllWithToOneRelationships();

    @Query("select sale from Sale sale left join fetch sale.customer left join fetch sale.seller where sale.id =:id")
    Optional<Sale> findOneWithToOneRelationships(@Param("id") Long id);
}
