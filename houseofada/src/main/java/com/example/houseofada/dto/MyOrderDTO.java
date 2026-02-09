package com.example.houseofada.dto;

import java.util.List;

public record MyOrderDTO(

        Long id,
        String orderCode,
        double totalAmount,
        String status,
        String createdAt,

        String paymentId,

        String refundStatus,
        String refundId,
        Double paidAmount,

        String courierName,
        String trackingId,

        List<OrderItemDTO> items

) {}
