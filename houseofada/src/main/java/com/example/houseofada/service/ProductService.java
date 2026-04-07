package com.example.houseofada.service;

import com.example.houseofada.dto.ProductPageResponse;
import com.example.houseofada.dto.ProductResponse;
import com.example.houseofada.model.Product;
import com.example.houseofada.model.ProductImage;
import com.example.houseofada.repository.*;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;
    private final WishlistRepository wishlistRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductImageRepository productImageRepository;

    // --------------------------------------------------------------------
    // LATEST PRODUCTS (DB ONLY, DTO SAFE)
    public ProductPageResponse getLatestProducts(int page) {

        int limit = 20;

        Pageable pageable = PageRequest.of(
                page, limit, Sort.by("createdAt").descending()
        );

        Page<Product> pageResult = productRepository.findAll(pageable);

        List<ProductResponse> products = pageResult.getContent()
                .stream()
                .map(this::toResponse)
                .toList();

        log.info("Fetched {} latest products (page {})", products.size(), page);

        return new ProductPageResponse(products, pageResult.hasNext());
    }

    // --------------------------------------------------------------------
    // GET BY ID (DB ONLY)
    public ProductResponse getProductById(Long productId) {

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        return toResponse(product);
    }

    // --------------------------------------------------------------------
    // SEARCH
    public List<ProductResponse> searchProducts(String keyword) {
        return productRepository.searchProducts(keyword)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // --------------------------------------------------------------------
    // ADD
    public Product addProduct(Product product) {
        return productRepository.save(product);
    }

    // --------------------------------------------------------------------
    // UPDATE
    public Product updateProduct(Long id, Product updatedProduct) {

        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        existing.setName(updatedProduct.getName());
        existing.setDescription(updatedProduct.getDescription());
        existing.setPrice(updatedProduct.getPrice());
        existing.setStock(updatedProduct.getStock());
        existing.setImageUrl(updatedProduct.getImageUrl());
        existing.setCategory(updatedProduct.getCategory());

        return productRepository.save(existing);
    }

    // --------------------------------------------------------------------
    // DELETE PRODUCT + REFERENCES
    @Transactional
    public void deleteProductAndReferences(Long productId) {

        log.info("Deleting product and all references: {}", productId);

        productImageRepository.deleteByProductId(productId);
        cartItemRepository.deleteByProductId(productId);
        wishlistRepository.deleteByProductId(productId);
        orderItemRepository.deleteByProductId(productId);

        productRepository.deleteById(productId);
    }

    // --------------------------------------------------------------------
    // ENTITY → DTO
    private ProductResponse toResponse(Product p) {

        List<String> imageUrls = p.getImages() != null
                ? p.getImages()
                .stream()
                .map(ProductImage::getImageUrl)
                .toList()
                : List.of();

        return new ProductResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getPrice(),
                p.getStock(),
                p.getCategory(),
                p.getImageUrl(),
                imageUrls   // ✅ correct mapping
        );
    }

    public List<ProductResponse> getProductsByCategory(String category) {
        return productRepository.findByCategoryIgnoreCase(category)
                .stream()
                .map(this::toResponse)
                .toList();
    }
}
