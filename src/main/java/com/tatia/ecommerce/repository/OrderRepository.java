package com.tatia.ecommerce.repository;

import com.tatia.ecommerce.dto.CustomerSpendingResponse;
import com.tatia.ecommerce.entity.Order;
import com.tatia.ecommerce.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Page<Order> findByUserId(Long userId, Pageable pageable);

    boolean existsByUserId(Long userId);

    @Query("""
            SELECT new com.tatia.ecommerce.dto.CustomerSpendingResponse(u.id, u.name, u.email, COUNT(o), SUM(o.totalPrice))
            FROM Order o
            JOIN o.user u
            WHERE o.status <> :excludedStatus
            GROUP BY u.id, u.name, u.email
            ORDER BY SUM(o.totalPrice) DESC
            """)
    List<CustomerSpendingResponse> calculateTotalSpendingPerCustomer(@Param("excludedStatus") OrderStatus excludedStatus);
}
