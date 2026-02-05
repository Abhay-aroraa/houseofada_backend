package com.example.houseofada.dto;

public record MyOrderDTO(
        Long id,
        String orderCode,
        double totalAmount,
        String status,
        String createdAt
) {}
