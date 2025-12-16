package com.example.houseofada.product.service;

import com.example.houseofada.product.exception.ProductNotFoundException;
import com.example.houseofada.product.model.Product;
import com.example.houseofada.product.model.ProductImage;
import com.example.houseofada.product.repository.ProductImageRepository;
import com.example.houseofada.product.repository.ProductRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final ImageUploadService imageUploadService;
    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper;

    private static final String CACHE_PREFIX = "products:page:";

    // ✅ PAGINATION
    public List<Product> getPaginatedProducts(int page, int limit, String sort) {

        String key = CACHE_PREFIX + page + ":limit:" + limit + ":sort:" + sort;

        try {
            String cached = redisTemplate.opsForValue().get(key);
            if (cached != null) {
                return objectMapper.readValue(
                        cached,
                        objectMapper.getTypeFactory()
                                .constructCollectionType(List.class, Product.class)
                );
            }

            Pageable pageable = switch (sort) {
                case "asc" -> PageRequest.of(page, limit, Sort.by("price").ascending());
                case "desc" -> PageRequest.of(page, limit, Sort.by("price").descending());
                default -> PageRequest.of(page, limit);
            };

            List<Product> products = productRepository.findAll(pageable).getContent();

            redisTemplate.opsForValue().set(
                    key,
                    objectMapper.writeValueAsString(products),
                    10, TimeUnit.MINUTES
            );

            return products;

        } catch (Exception e) {
            throw new RuntimeException("Pagination failed", e);
        }
    }

    // ✅ GET BY ID
    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));
    }

    // ✅ SEARCH
    public List<Product> searchProducts(String keyword) {
        return productRepository.searchProducts(keyword);
    }

    // ✅ CATEGORY
    public List<Product> getByCategory(String category) {
        return productRepository.findByCategoryIgnoreCase(category);
    }

    // ✅ ADD
    public Product addProduct(Product product) {
        Product saved = productRepository.save(product);
        clearCache();
        return saved;
    }

    // ✅ UPLOAD (IMAGE + PRODUCT)
    @Transactional
    public Product uploadProduct(String name, String description, double price,
                                 int stock, String category,
                                 MultipartFile mainImage,
                                 List<MultipartFile> images) {

        try {
            String mainUrl = imageUploadService.uploadImage(mainImage);

            Product product = new Product();
            product.setName(name);
            product.setDescription(description);
            product.setPrice(price);
            product.setStock(stock);
            product.setCategory(category);
            product.setImageUrl(mainUrl);

            Product saved = productRepository.save(product);

            List<ProductImage> gallery = images.stream().map(img -> {
                try {
                    return ProductImage.builder()
                            .imageUrl(imageUploadService.uploadImage(img))
                            .product(saved)
                            .build();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }).toList();

            productImageRepository.saveAll(gallery);
            saved.setImages(gallery);

            clearCache();
            return saved;

        } catch (Exception e) {
            throw new RuntimeException("Upload failed", e);
        }
    }

    // ✅ UPDATE
    public Product updateProduct(Long id, Product data) {
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException("Product not found"));

        existing.setName(data.getName());
        existing.setDescription(data.getDescription());
        existing.setPrice(data.getPrice());
        existing.setStock(data.getStock());
        existing.setImageUrl(data.getImageUrl());

        Product saved = productRepository.save(existing);
        clearCache();
        return saved;
    }

    // ✅ DELETE
    @Transactional
    public void deleteProduct(Long id) {
        productImageRepository.deleteByProductId(id);
        productRepository.deleteById(id);
        clearCache();
    }

    // ✅ CACHE CLEAR
    private void clearCache() {
        redisTemplate.keys(CACHE_PREFIX + "*")
                .forEach(redisTemplate::delete);
    }
}
