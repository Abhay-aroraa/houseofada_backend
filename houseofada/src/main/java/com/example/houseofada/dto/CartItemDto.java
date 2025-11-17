package com.example.houseofada.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartItemDto {
    private Long productId;
    private String name;              // Product name
    private String imageUrl;   // ✅ Support multiple images
    private Integer quantity;         // Number of units
    private Double price;             // Price per unit
    private Double totalPrice;        // quantity * price
    private String size;              // Selected size (S, M, L, etc.)
}
