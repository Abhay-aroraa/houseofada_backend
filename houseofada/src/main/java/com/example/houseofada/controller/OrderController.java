package com.example.houseofada.controller;

import com.example.houseofada.dto.AdminOrderDTO;
import com.example.houseofada.dto.MyOrderDTO;
import com.example.houseofada.model.Order;
import com.example.houseofada.repository.OrderRepository;
import com.example.houseofada.security.JwtUtil;
import com.example.houseofada.service.InvoiceService;
import com.example.houseofada.service.OrderService;
import com.example.houseofada.service.PaymentService;
import com.example.houseofada.service.RefundService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayInputStream;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/orders")
@Slf4j
public class OrderController {

    @Autowired
    private OrderService orderService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private  RefundService refundService;

    @Autowired
    private InvoiceService invoiceService;


    // Get all orders of logged-in user
    @GetMapping("/myorders")
    public ResponseEntity<?> getMyOrders(@RequestHeader("Authorization") String token) {
        try {
            String email = jwtUtil.extractEmail(token.substring(7));

            List<MyOrderDTO> orders = orderService.getMyOrders(email);

            log.info("Fetched {} orders for {}", orders.size(), email);

            return ResponseEntity.ok(orders);

        } catch (Exception e) {
            log.error("Error fetching user orders", e);
            return ResponseEntity.status(401)
                    .body("Unauthorized or invalid token");
        }
    }

    @GetMapping("/order-code")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getByOrderCode(@RequestParam String code) {
        List<Order> orders = orderRepository.findByOrderCode(code);
        if (orders.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("No order found with code: " + code);
        }
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/admin/all")
    public ResponseEntity<?> getAllOrdersForAdmin(@RequestHeader("Authorization") String token) {
        try {
            String role = jwtUtil.extractRole(token.substring(7));
            if (!role.equals("ADMIN")) {
                return ResponseEntity.status(403).body("Access denied");
            }

            List<AdminOrderDTO> orders = orderService.getAllOrdersForAdmin();
            return ResponseEntity.ok(orders);
        } catch (Exception e) {
            return ResponseEntity.status(401).body("Unauthorized or invalid token");
        }
    }

    // Get specific order by ID
    @GetMapping("/{id}")
    public ResponseEntity<?> getOrderById(@RequestHeader("Authorization") String token,
                                          @PathVariable Long id) {
        try {
            String email = jwtUtil.extractEmail(token.substring(7));
            return orderService.getOrderById(id, email)
                    .<ResponseEntity<?>>map(ResponseEntity::ok)
                    .orElseGet(() -> ResponseEntity.status(404)
                            .body("Order not found or access denied"));
        } catch (Exception e) {
            log.error("Error fetching order details: {}", e.getMessage());
            return ResponseEntity.status(401).body("Unauthorized or invalid token");
        }
    }
    @GetMapping("/invoice/{orderId}")
    public ResponseEntity<?> downloadInvoice(@PathVariable Long orderId) {

        log.info("📄 Invoice API HIT — Order ID: {}", orderId);

        try {
            log.info("📄 Invoice API HIT — Order ID: {}", orderId);
            Optional<Order> orderOpt = orderService.getById(orderId);
            log.info("📄 Invoice API HIT — Order ID: {}", orderId);
            if (orderOpt.isEmpty()) {
                log.error("❌ Order not found for ID: {}", orderId);
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body("Order not found");
            }

            log.info("✅ Order found. Generating invoice for: {}", orderOpt.get().getUser().getEmail());

            ByteArrayInputStream pdf = invoiceService.generateInvoice(orderOpt);

            log.info("✅ Invoice PDF generated successfully for Order ID {}", orderId);

            HttpHeaders headers = new HttpHeaders();
            headers.add("Content-Disposition", "attachment; filename=invoice_" + orderId + ".pdf");

            return ResponseEntity.ok()
                    .headers(headers)
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(new InputStreamResource(pdf));

        } catch (Exception e) {

            log.error("🔥 ERROR while generating invoice for ID {}: {}", orderId, e.getMessage());
            e.printStackTrace();

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Invoice generation failed: " + e.getMessage());
        }
    }




    @PutMapping("/{orderId}/cancel")
    public ResponseEntity<?> cancelOrder(
            @PathVariable Long orderId,
            Principal principal
    ) {
        Order order = orderService.cancelOrder(orderId, principal.getName());

        refundService.initiateRefund(order);

        return ResponseEntity.ok(Map.of(
                "message", "Order cancelled successfully. Refund initiated."
        ));
    }




}