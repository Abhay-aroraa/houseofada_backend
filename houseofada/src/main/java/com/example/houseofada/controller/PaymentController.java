package com.example.houseofada.controller;

import com.example.houseofada.dto.OrderResponseDTO;
import com.example.houseofada.dto.PaymentRequest;
import com.example.houseofada.dto.PaymentVerificationRequest;
import com.example.houseofada.model.Order;
import com.example.houseofada.service.OrderService;
import com.example.houseofada.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;
    private final OrderService orderService; // ✅ Inject order service

    @PostMapping("/create")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> createOrder(@RequestBody PaymentRequest request) {
        log.info("🎯 Received payment create request: {}", request);

        try {
            Map<String, Object> razorOrder = paymentService.createRazorpayOrder(request);
            log.info("✅ Razorpay order created successfully: {}", razorOrder);
            return ResponseEntity.ok(razorOrder);
        } catch (Exception e) {
            log.error("❌ Error creating Razorpay order: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/verify")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> verifyPayment(@RequestBody PaymentVerificationRequest request) {
        log.info("🔍 Verifying payment: {}", request);

        try {
            boolean verified = paymentService.verifyPaymentSignature(request);

            if (!verified) {
                log.warn("⚠️ Payment verification failed for order: {}", request.getRazorpayOrderId());
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(Map.of("verified", false, "message", "Payment verification failed"));
            }

            // ✅ If verified, create the actual order
            log.info("✅ Payment verified. Creating order for the user: {}", request.getOrderRequest().getUserId());
            OrderResponseDTO savedOrder = orderService.createOrderAfterPayment(
                    request.getOrderRequest(),
                    request.getRazorpayOrderId(),
                    request.getRazorpayPaymentId()
            );
            // STEP 2️⃣ Fetch Order entity using razorpayOrderId
            Order order = orderService
                    .getOrderByRazorpayOrderId(request.getRazorpayOrderId())
                    .orElseThrow(() -> new RuntimeException("Order not found after payment"));



            // 🔥 Fetch exact paid amount from Razorpay
            double paidAmount = paymentService
                    .fetchPaidAmountFromRazorpay(request.getRazorpayPaymentId());

            order.setPaidAmount(paidAmount);
            orderService.save(order);



            log.info("🧾 Order created successfully with ID: {}", savedOrder.getId());

            return ResponseEntity.ok(Map.of(
                    "verified", true,
                    "message", "Payment verified and order saved",
                    "orderId", savedOrder.getId()
            ));

        } catch (Exception e) {
            log.error("❌ Error during payment verification: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", e.getMessage()));
        }
    }

}
