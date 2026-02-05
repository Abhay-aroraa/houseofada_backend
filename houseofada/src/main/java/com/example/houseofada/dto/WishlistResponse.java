package com.example.houseofada.dto;

public record WishlistResponse(
        Long wishlistId,
        Long productId,
        String productName,
        String imageUrl, Double price
) {}
