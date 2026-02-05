package com.example.houseofada.dto;



public record ProductResponse(
        Long id,
        String name,
        String description,
        double price,
        int stock,
        String category,
        String imageUrl
) {}

