package com.example.ministock.repository;

import com.example.ministock.domain.Product;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Spring Data JPA repository for the Product entity.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    /** CU6: active products strictly below their minimum, the emptiest first. */
    @Query("select product from Product product where product.active = true and product.stock < product.minStock order by product.stock, product.name")
    List<Product> findLowStock();

    default Optional<Product> findOneWithEagerRelationships(Long id) {
        return this.findOneWithToOneRelationships(id);
    }

    default List<Product> findAllWithEagerRelationships() {
        return this.findAllWithToOneRelationships();
    }

    default Page<Product> findAllWithEagerRelationships(Pageable pageable) {
        return this.findAllWithToOneRelationships(pageable);
    }

    @Query(
        value = "select product from Product product left join fetch product.category left join fetch product.supplier",
        countQuery = "select count(product) from Product product"
    )
    Page<Product> findAllWithToOneRelationships(Pageable pageable);

    @Query("select product from Product product left join fetch product.category left join fetch product.supplier")
    List<Product> findAllWithToOneRelationships();

    @Query("select product from Product product left join fetch product.category left join fetch product.supplier where product.id =:id")
    Optional<Product> findOneWithToOneRelationships(@Param("id") Long id);
}
