package com.tatia.ecommerce.repository;

import com.tatia.ecommerce.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    // Derived query: WHERE lower(name) LIKE lower('%' || :name || '%')
    Page<Product> findByNameContainingIgnoreCase(String name, Pageable pageable);

    // Derived query: WHERE price BETWEEN :minPrice AND :maxPrice
    Page<Product> findByPriceBetween(BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable);

    @Query("""
            SELECT p FROM Product p
            JOIN p.categories c
            WHERE c.id = :categoryId AND p.price >= :minPrice
            """)
    Page<Product> findByCategoryWithMinimumPrice(@Param("categoryId") Long categoryId,
                                                 @Param("minPrice") BigDecimal minPrice,
                                                 Pageable pageable);

    /**
     * Locks the product rows until the surrounding transaction ends, so two
     * concurrent orders cannot both buy the last item in stock.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id IN :ids")
    List<Product> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);

    boolean existsByIdAndOrderItemsIsNotEmpty(Long id);
}
