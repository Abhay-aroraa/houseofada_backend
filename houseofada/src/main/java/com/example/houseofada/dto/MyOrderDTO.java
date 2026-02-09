package com.example.houseofada.dto;

import com.example.houseofada.model.OrderStatus;
import com.example.houseofada.model.RefundStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MyOrderDTO {

    private Long id;
    private Double totalAmount;
    private OrderStatus status;
    private LocalDateTime createdAt;
    private String orderCode;

    private String paymentId;
    private Double paidAmount;

    private RefundStatus refundStatus;
    private String refundId;

    private String courierName;
    private String trackingId;

    private List<OrderItemDTO> items;
}

