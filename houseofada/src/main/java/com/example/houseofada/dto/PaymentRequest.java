package com.example.houseofada.dto;

import lombok.Data;

@Data
public class PaymentRequest {
    private Double amount;
    private String currency = "INR";
    private Long userId;
}