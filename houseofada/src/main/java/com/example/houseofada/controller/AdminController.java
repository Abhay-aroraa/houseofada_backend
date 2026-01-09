package com.example.houseofada.controller;

import com.example.houseofada.dto.DispatchRequest;
import com.example.houseofada.model.Order;
import com.example.houseofada.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/admin/orders")
@CrossOrigin(origins = "*")
public class AdminController {

    @Autowired
    private OrderService orderService;

    @PutMapping("/{orderId}/dispatch")
    public ResponseEntity<Order> dispatchOrder(
            @PathVariable Long orderId,
            @RequestBody DispatchRequest request
    ) {
        log.info("🚚 DISPATCH API HIT | orderId={} | courier={} | tracking={}",
                orderId, request.getCourierName(), request.getTrackingId());

        Order updatedOrder = orderService.dispatchOrder(orderId, request);

        return ResponseEntity.ok(updatedOrder); // ✅ JSON
    }

}