package com.example.houseofada.service;

import com.example.houseofada.dto.ProductPageResponse;
import com.example.houseofada.model.Product;
import com.example.houseofada.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.data.redis.core.RedisTemplate;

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

    private final RedisTemplate<String, String> redisTemplateObj; // ONLY THIS TEMPLATE
    private final ObjectMapper objectMapper;

    private static final String CACHE_PREFIX = "products:page:";

    // ------------------------------------------------------------------------
    // PAGINATION + REDIS CACHE (JSON SAFE)
    public ProductPageResponse getLatestProducts(int page) {

        int limit = 20;
        String key = CACHE_PREFIX + "latest:page:" + page;

        try {
            // 1️⃣ Redis check
            String cached = redisTemplateObj.opsForValue().get(key);
            if (cached != null) {
                log.info("⚡ Returning cached latest products, page {}", page);
                return objectMapper.readValue(cached, ProductPageResponse.class);
            }

            // 2️⃣ Pageable
            Pageable pageable = PageRequest.of(
                    page,
                    limit,
                    Sort.by("createdAt").descending()
            );

            // 3️⃣ DB fetch (IMPORTANT CHANGE)
            Page<Product> pageResult =
                    productRepository.findAll(pageable);

            ProductPageResponse response =
                    new ProductPageResponse(
                            pageResult.getContent(),
                            pageResult.hasNext()
                    );

            // 4️⃣ Cache FULL response
            redisTemplateObj.opsForValue()
                    .set(
                            key,
                            objectMapper.writeValueAsString(response),
                            10,
                            TimeUnit.MINUTES
                    );

            return response;

        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch latest products", e);
        }
    }



    // GET ALL PRODUCTS
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    // GET BY ID
    public Product getProductById(Long productId) {

        String key = "product:id:" + productId;

        try {
            String cachedJson = redisTemplateObj.opsForValue().get(key);

            if (cachedJson != null) {
                return objectMapper.readValue(cachedJson, Product.class);
            }

            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new RuntimeException("Product not found"));

            redisTemplateObj.opsForValue().set(
                    key,
                    objectMapper.writeValueAsString(product),
                    10,
                    TimeUnit.MINUTES
            );

            return product;

        } catch (Exception e) {
            throw new RuntimeException("Error fetching product", e);
        }
    }

    // SEARCH
    public List<Product> searchProducts(String keyword) {
        return productRepository.searchProducts(keyword);
    }

    // ADD
    public Product addProduct(Product product) {
        Product saved = productRepository.save(product);
        clearPaginatedCache();
        return saved;
    }

    // UPDATE
    public Product updateProduct(Long id, Product updatedProduct) {

        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        existing.setName(updatedProduct.getName());
        existing.setDescription(updatedProduct.getDescription());
        existing.setPrice(updatedProduct.getPrice());
        existing.setStock(updatedProduct.getStock());
        existing.setImageUrl(updatedProduct.getImageUrl());

        Product saved = productRepository.save(existing);
        clearPaginatedCache();
        return saved;
    }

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

    // CLEAR PAGINATION CACHE
    private void clearPaginatedCache() {
        log.info("Clearing pagination cache...");
        for (String key : redisTemplateObj.keys(CACHE_PREFIX + "*")) {
            redisTemplateObj.delete(key);
        }
    }
}
