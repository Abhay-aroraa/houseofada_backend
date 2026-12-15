package com.example.houseofada.dto;


import java.util.List;


public record ProductResponse(
        Long id,
        String name,
        String description,
        double price,
        int stock,
        String category,
        String imageUrl,
        List<String> images
) {}

