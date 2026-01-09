package com.example.houseofada.dto;

import com.example.houseofada.model.OrderStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
public class OrderResponseDTO {
    private Long id;
    private String orderCode;                 // HADA-2025-000012
    private String userName;                  // 👈 add this
    private String userEmail;                 // 👈 add this
    private AddressDTO shippingAddress;       // Customer address
    private Double totalAmount;
    private OrderStatus status;
    private String paymentId;
    private LocalDateTime createdAt;
    private List<OrderItemDTO> items;
}
