package com.example.houseofada.service;

import com.example.houseofada.model.Order;
import com.example.houseofada.model.RefundStatus;
import com.example.houseofada.repository.OrderRepository;
import com.razorpay.Payment;
import com.razorpay.RazorpayException;
import com.razorpay.Refund;
import com.razorpay.RazorpayClient;

import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class RefundService {

    @Autowired
    private OrderRepository orderRepository;


    @Value("${razorpay.key_id}")
    private String keyId;

    @Value("${razorpay.key_secret}")
    private String keySecret;

    public void initiateRefund(Order order) {


        try {
            log.info("💸 Initiating refund for orderId={}", order.getId());


                log.info("🚀 Refund STARTED");
                log.info("🧾 OrderId={}", order.getId());
                log.info("💳 paymentId={}", order.getPaymentId());
                log.info("💰 paidAmount={}", order.getPaidAmount());

                if (order.getPaymentId() == null) {
                    throw new RuntimeException("Payment ID is NULL");
                }

                if (order.getPaidAmount() == null || order.getPaidAmount() <= 0) {
                    throw new RuntimeException("Paid amount invalid");
                }


            RazorpayClient razorpay = new RazorpayClient(keyId, keySecret);

            int refundAmountPaise =
                    (int) Math.round(order.getPaidAmount() * 100);

            log.info(
                    "🔍 Refund Debug → paymentId={}, paidAmount={}, refundAmountPaise={}",
                    order.getPaymentId(),
                    order.getPaidAmount(),
                    refundAmountPaise
            );

            JSONObject options = new JSONObject();
            options.put("amount", refundAmountPaise);

            // ✅ THIS IS CORRECT FOR razorpay-java-1.4.3
            Refund refund =
                    razorpay.payments.refund(order.getPaymentId(), options);

            log.info("✅ Refund successful → refundId={}", (Object) refund.get("id"));

            order.setRefundId(refund.get("id"));
            order.setRefundStatus(RefundStatus.SUCCESS);

            orderRepository.save(order);


        } catch (RazorpayException e) {

            log.error("❌ Razorpay refund failed", e);

            order.setRefundStatus(RefundStatus.FAILED);

            throw new RuntimeException(
                    "Refund failed: " + e.getMessage()
            );
        }
    }
}

