package com.example.houseofada.service;

import com.example.houseofada.model.Product;
import com.example.houseofada.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private static final String CACHE_NAME = "products:";

    @Autowired
    private RedisTemplate<String, Object> redisTemplateObj;

    // ✅ PAGINATION WITH REDIS
    public List<Product> getPaginatedProducts(int page, int limit) {
        String cacheKey = CACHE_NAME + "page:" + page + ":limit:" + limit;

        // 1️⃣ Check Redis cache first
        List<Product> cachedProducts = (List<Product>) redisTemplateObj.opsForValue().get(cacheKey);
        if (cachedProducts != null) {
            log.info("✅ Returning cached products for key {}", cacheKey);
            return cachedProducts;
        }

        // 2️⃣ Fetch paginated products from DB
        Pageable pageable = PageRequest.of(page, limit);
        Page<Product> productPage = productRepository.findAll(pageable);
        List<Product> products = productPage.getContent();

        // 3️⃣ Cache the page in Redis for 5 minutes
        redisTemplateObj.opsForValue().set(cacheKey, products, 5, TimeUnit.MINUTES);
        log.info("📦 Cached {} products for key {}", products.size(), cacheKey);

        return products;
    }

    // ✅ Existing method (used when fetching all products without pagination)
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    // ✅ Get product by ID (already optimized)
    public Product getProductById(Long productId) {
        String cacheKey = CACHE_NAME + "id:" + productId;

        Product cachedProduct = (Product) redisTemplateObj.opsForValue().get(cacheKey);
        if (cachedProduct != null) {
            log.info("Product {} fetched from Redis", productId);
            return cachedProduct;
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        redisTemplateObj.opsForValue().set(cacheKey, product, 10, TimeUnit.MINUTES);
        log.info("Product {} saved to Redis", productId);

        return product;
    }

    // ✅ Search products (no caching — because search results vary)
    public List<Product> searchProducts(String keyword) {
        return productRepository.searchProducts(keyword);
    }

    // ✅ Add a new product (and clear cached pages)
    public Product addProduct(Product product) {
        Product savedProduct = productRepository.save(product);
        clearPaginatedCache();
        return savedProduct;
    }

    // ✅ Update product (and clear cached pages)
    public Product updateProduct(Long id, Product updatedProduct) {
        Product existingProduct = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found with id: " + id));

        existingProduct.setName(updatedProduct.getName());
        existingProduct.setDescription(updatedProduct.getDescription());
        existingProduct.setPrice(updatedProduct.getPrice());
        existingProduct.setStock(updatedProduct.getStock());
        existingProduct.setImageUrl(updatedProduct.getImageUrl());

        Product savedProduct = productRepository.save(existingProduct);
        clearPaginatedCache();
        return savedProduct;
    }

    // ✅ Delete product (and clear cached pages)
    public void deleteProduct(Long id) {
        if (!productRepository.existsById(id)) {
            throw new RuntimeException("Product not found with id: " + id);
        }
        productRepository.deleteById(id);
        clearPaginatedCache();
    }

    // 🔁 Clear cached product pages when product data changes
    private void clearPaginatedCache() {
        log.info("🧹 Clearing cached product pages...");
        redisTemplateObj.delete(redisTemplateObj.keys(CACHE_NAME + "page:*"));
    }
}
