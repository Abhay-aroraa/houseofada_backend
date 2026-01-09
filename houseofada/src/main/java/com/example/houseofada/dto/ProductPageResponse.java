package com.example.houseofada.dto;

import com.example.houseofada.model.Product;
import lombok.Data;

import java.util.List;

public class ProductPageResponse {

    private List<Product> products;
    private boolean hasNext;

    public ProductPageResponse(List<Product> products, boolean hasNext) {
        this.products = products;
        this.hasNext = hasNext;
    }

    public List<Product> getProducts() {
        return products;
    }

    public boolean isHasNext() {
        return hasNext;
    }
}
