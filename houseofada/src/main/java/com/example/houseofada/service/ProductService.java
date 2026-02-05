package com.example.houseofada.service;

import com.example.houseofada.dto.ProductPageResponse;
import com.example.houseofada.dto.ProductResponse;
import com.example.houseofada.model.Product;
import com.example.houseofada.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CartItemRepository cartItemRepository;
    private final WishlistRepository wishlistRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductImageRepository productImageRepository;

    private final RedisTemplate<String, String> redisTemplateObj;
    private final ObjectMapper objectMapper;

    private static final String CACHE_PREFIX = "products:page:";

    // --------------------------------------------------------------------
    // LATEST PRODUCTS (DTO + REDIS SAFE)
    public ProductPageResponse getLatestProducts(int page) {

        int limit = 20;
        String key = CACHE_PREFIX + "latest:" + page;

        try {
            String cached = redisTemplateObj.opsForValue().get(key);
            if (cached != null) {
                log.info("⚡ Returning cached latest products, page {}", page);
                return objectMapper.readValue(cached, ProductPageResponse.class);
            }

            Pageable pageable = PageRequest.of(
                    page, limit, Sort.by("createdAt").descending()
            );

            Page<Product> pageResult = productRepository.findAll(pageable);

            List<ProductResponse> products = pageResult.getContent()
                    .stream()
                    .map(this::toResponse)
                    .toList();

            ProductPageResponse response =
                    new ProductPageResponse(products, pageResult.hasNext());

            redisTemplateObj.opsForValue().set(
                    key,
                    objectMapper.writeValueAsString(response),
                    10,
                    TimeUnit.MINUTES
            );

            return response;

        } catch (Exception e) {
            log.error("❌ Failed to fetch latest products", e);
            throw new RuntimeException("Failed to fetch latest products");
        }
    }

    // --------------------------------------------------------------------
    // GET BY ID (DTO + REDIS SAFE)
    public ProductResponse getProductById(Long productId) {

        String key = "product:id:" + productId;

        try {
            String cached = redisTemplateObj.opsForValue().get(key);
            if (cached != null) {
                return objectMapper.readValue(cached, ProductResponse.class);
            }

            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            ProductResponse response = toResponse(product);

            redisTemplateObj.opsForValue().set(
                    key,
                    objectMapper.writeValueAsString(response),
                    10,
                    TimeUnit.MINUTES
            );

            return response;

        } catch (Exception e) {
            log.error("❌ Error fetching product {}", productId, e);
            throw new RuntimeException("Error fetching product");
        }
    }

    // --------------------------------------------------------------------
    // SEARCH (DTO SAFE)
    public List<ProductResponse> searchProducts(String keyword) {
        return productRepository.searchProducts(keyword)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // --------------------------------------------------------------------
    // ADD
    public Product addProduct(Product product) {
        Product saved = productRepository.save(product);
        clearPaginatedCache();
        return saved;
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

        Product saved = productRepository.save(existing);
        clearPaginatedCache();
        return saved;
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
        clearPaginatedCache();
    }

    // --------------------------------------------------------------------
    // CACHE CLEAR (SAFE)
    private void clearPaginatedCache() {
        log.info("Clearing pagination cache...");
        redisTemplateObj.delete(redisTemplateObj.keys(CACHE_PREFIX + "*"));
    }

    // --------------------------------------------------------------------
    // ENTITY → DTO
    private ProductResponse toResponse(Product p) {
        return new ProductResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                p.getPrice(),
                p.getStock(),
                p.getCategory(),
                p.getImageUrl()
        );
    }
}
