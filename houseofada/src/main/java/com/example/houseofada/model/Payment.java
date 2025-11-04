package com.example.houseofada.model;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

@Entity
public class Payment {
    @Id
    @GeneratedValue
    private Long id;
    private String razorpayOrderId;
    private String razorpayPaymentId;
    private String signature;
    private Double amount;
    private String status; // PENDING, SUCCESS, FAILED
    private LocalDateTime createdAt;
}
