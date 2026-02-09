package com.example.houseofada.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemDTO {

    private Long id;
    private String productName;
    private String productDescription;
    private String productImageUrl;
    private Double productPrice;
    private Integer quantity;
    private Double price;
    private String size;
}