package com.example.houseofada.dto;

import java.util.List;

public class ProductPageResponse {

    private List<ProductResponse> products; // ✅ DTO, not Entity
    private boolean hasNext;

    public ProductPageResponse(List<ProductResponse> products, boolean hasNext) {
        this.products = products;
        this.hasNext = hasNext;
    }

    public List<ProductResponse> getProducts() {
        return products;
    }

    public boolean isHasNext() {
        return hasNext;
    }
}
