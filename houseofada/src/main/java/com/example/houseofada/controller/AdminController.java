package com.example.houseofada.controller;

import com.example.houseofada.dto.DispatchRequest;
import com.example.houseofada.model.Order;
import com.example.houseofada.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/admin/orders")
@CrossOrigin(origins = "*")
public class AdminController {

    @Autowired
    private OrderService orderService;

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{orderId}/dispatch")
    public ResponseEntity<?> dispatchOrder(
            @PathVariable Long orderId,
            @RequestBody DispatchRequest request
    ) {
        log.info("🚚 DISPATCH API HIT | orderId={} | courier={} | tracking={}",
                orderId, request.getCourierName(), request.getTrackingId());

       orderService.dispatchOrder(orderId, request);

        return ResponseEntity.ok(
                Map.of(
                        "success", true,
                        "message", "Order dispatched successfully"
                )
        );
    }
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{orderId}/inprocess")
    public ResponseEntity<?> inMaking(@PathVariable Long orderId){

        log.info("INMAKING API HIT | orderId={}", orderId);

        orderService.inMaking(orderId);

        return ResponseEntity.ok(
                Map.of(
                        "success", true,
                        "message", "Order moved to IN_MAKING"
                )
        );
    }


    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{orderId}/delivered")
     public  ResponseEntity<?> orderDelivered(@PathVariable Long orderId){
        log.info("Request for order delivery id is | orderId={}",orderId);
         orderService.orderDelivered(orderId);
        return ResponseEntity.ok(
                Map.of(
                        "success", true,
                        "message", "Order delivered successfully"
                )
        );
    }


    @PutMapping("/{orderId}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> cancelOrderByAdmin(
            @PathVariable Long orderId,
            Principal principal
    ) {
        log.info("ADMIN CANCEL ORDER | orderId={} | adminEmail={}",
                orderId, principal.getName());

         orderService.cancelOrderByAdmin(
                orderId,
                principal.getName()
        );

        return ResponseEntity.ok(
                Map.of(
                        "success", true,
                        "message", "Order Cancelled successfully"
                )
        );
    }




}