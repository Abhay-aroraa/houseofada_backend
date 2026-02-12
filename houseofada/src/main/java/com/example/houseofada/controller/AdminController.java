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

//    @PutMapping("/{orderId}/inprocess")
//    public ResponseEntity<Order> inMaking(
//            @PathVariable Long orderId
//    ){
//        log.info("INMAKING  API HIT | orderId={}");
//        Order updateOrder = orderService.inMaking(orderId);
//        return ResponseEntity.ok(updateOrder);
//    }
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



    @PutMapping("/{orderId}/delivered")
     public  ResponseEntity<Order> orderDelivered(@PathVariable Long orderId){
        log.info("Request for order delivery id is | orderId={}",orderId);
        Order updateOrder = orderService.orderDelivered(orderId);
        return ResponseEntity.ok(updateOrder);
    }


    @PutMapping("/{orderId}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Order> cancelOrderByAdmin(
            @PathVariable Long orderId,
            Principal principal
    ) {
        log.info("ADMIN CANCEL ORDER | orderId={} | adminEmail={}",
                orderId, principal.getName());

        Order updatedOrder = orderService.cancelOrderByAdmin(
                orderId,
                principal.getName()
        );

        return ResponseEntity.ok(updatedOrder);
    }




}