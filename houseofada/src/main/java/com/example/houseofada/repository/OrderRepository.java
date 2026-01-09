package com.example.houseofada.repository;

import com.example.houseofada.model.Order;
import com.example.houseofada.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUser(User user);
    List<Order> findByOrderCode(String code);
    Optional<Order> findByRazorpayOrderId(String razorpayOrderId);


}
