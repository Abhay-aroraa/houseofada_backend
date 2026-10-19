package com.example.houseofada.repository;

import com.example.houseofada.model.Order;
import com.example.houseofada.model.OrderStatus;
import com.example.houseofada.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUser(User user);

    @Query("""
            SELECT o FROM Order o
            JOIN FETCH o.user
            WHERE LOWER(o.orderCode) LIKE LOWER(CONCAT('%', :code, '%'))
            ORDER BY o.createdAt DESC
            """)
    List<Order> findByOrderCodeContainingIgnoreCaseWithUser(@Param("code") String code);


    Optional<Order> findByRazorpayOrderId(String razorpayOrderId);

    @Query("""
                SELECT o FROM Order o
                LEFT JOIN FETCH o.shippingAddress
                LEFT JOIN FETCH o.items i
                LEFT JOIN FETCH i.product
                LEFT JOIN FETCH o.user
                WHERE o.id = :id
            """)
    Optional<Order> findByIdWithDetails(@Param("id") Long id);

    @Query("""
       SELECT o FROM Order o
       LEFT JOIN FETCH o.items i
       LEFT JOIN FETCH i.product
       LEFT JOIN FETCH o.user
       LEFT JOIN FETCH o.shippingAddress
       WHERE o.id = :id
       """)
    Optional<Order> findByIdWithDetail(Long id);

    long countByShippingAddressIdAndStatusNotIn(
            Long addressId,
            List<OrderStatus> statuses
    );
}