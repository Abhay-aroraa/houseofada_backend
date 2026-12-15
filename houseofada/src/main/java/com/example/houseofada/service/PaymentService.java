package com.example.houseofada.service;

import com.example.houseofada.dto.PaymentRequest;
import com.example.houseofada.dto.PaymentVerificationRequest;
import com.razorpay.*;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;

import org.apache.commons.codec.binary.Hex;

@Service
@Slf4j
public class PaymentService {

    @Value("${razorpay.key_id}")
    private String keyId;

    @Value("${razorpay.key_secret}")
    private String keySecret;


    public Map<String, Object> createRazorpayOrder(PaymentRequest request) {
        try {
            log.info("🧾 Creating Razorpay order for amount: {}", request.getAmount());

            RazorpayClient razorpay = new RazorpayClient(keyId, keySecret);

            JSONObject options = new JSONObject();
            options.put("amount", request.getAmount() * 100); // Convert to paise
            options.put("currency", request.getCurrency());
            options.put("receipt", "txn_" + UUID.randomUUID());

            log.debug("📦 Razorpay order options: {}", options);

            Order order = razorpay.orders.create(options);

            log.info("✅ Razorpay order created successfully: {}", order);

            return Map.of(
                    "orderId", order.get("id"),
                    "amount", order.get("amount"),
                    "currency", order.get("currency"),
                    "key", keyId
            );

        } catch (Exception e) {
            log.error("❌ Error creating Razorpay order: {}", e.getMessage(), e);
            throw new RuntimeException("Error creating Razorpay order: " + e.getMessage());
        }
    }

// 👈 make sure you import this

    public boolean verifyPaymentSignature(PaymentVerificationRequest request) {
        try {
            String orderId = request.getRazorpayOrderId();
            String paymentId = request.getRazorpayPaymentId();
            String signature = request.getRazorpaySignature();

            log.info("🔐 Verifying Razorpay signature for orderId: {}", orderId);

            // ✅ Correct order of operations
            String data = orderId + "|" + paymentId;

            Mac sha256Hmac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(keySecret.getBytes(), "HmacSHA256");
            sha256Hmac.init(secretKeySpec);

            String generatedSignature = Hex.encodeHexString(sha256Hmac.doFinal(data.getBytes()));

            boolean verified = generatedSignature.equals(signature);
            log.info("🧩 Signature match result: {}", verified);

            return verified;
        } catch (Exception e) {
            log.error("❌ Error verifying Razorpay payment: {}", e.getMessage(), e);
            throw new RuntimeException("Error verifying Razorpay payment: " + e.getMessage());
        }
    }
    public double fetchPaidAmountFromRazorpay(String paymentId) {
        try {
            RazorpayClient razorpay = new RazorpayClient(keyId, keySecret);

            Payment payment = razorpay.payments.fetch(paymentId);

            // Razorpay amount is in paise (Object → Number → double)
            return ((Number) payment.get("amount")).doubleValue() / 100.0;

        } catch (Exception e) {
            log.error("❌ Failed to fetch paid amount from Razorpay", e);
            throw new RuntimeException("Unable to fetch payment amount from Razorpay");
        }
    }





}

