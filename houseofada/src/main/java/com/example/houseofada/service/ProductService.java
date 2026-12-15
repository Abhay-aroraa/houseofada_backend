package com.example.houseofada.service;

import com.example.houseofada.dto.ProductPageResponse;
import com.example.houseofada.dto.ProductResponse;
import com.example.houseofada.model.Product;
import com.example.houseofada.model.ProductImage;
import com.example.houseofada.repository.*;

import jakarta.transaction.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;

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


    // ---------------------------------------------------------
    // LATEST PRODUCTS - REDIS CACHE
    // ---------------------------------------------------------

    @Cacheable(
            value = "latestProducts",
            key = "#page"
    )
    public ProductPageResponse getLatestProducts(int page) {

        log.info("CACHE MISS: Fetching latest products from MySQL, page: {}", page);

        int limit = 20;

        Pageable pageable = PageRequest.of(
                page,
                limit,
                Sort.by("createdAt").descending()
        );

        Page<Product> pageResult =
                productRepository.findAll(pageable);

        List<ProductResponse> products = pageResult
                .getContent()
                .stream()
                .map(this::toResponse)
                .toList();

        return new ProductPageResponse(
                products,
                pageResult.hasNext()
        );
    }


    // ---------------------------------------------------------
    // GET PRODUCT BY ID - REDIS CACHE
    // ---------------------------------------------------------

    @Cacheable(
            value = "productById",
            key = "#productId"
    )
    public ProductResponse getProductById(Long productId) {

        log.info("CACHE MISS: Fetching product {} from MySQL", productId);

        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new RuntimeException("Product not found")
                );

        return toResponse(product);
    }


    // ---------------------------------------------------------
    // SEARCH PRODUCTS - DATABASE
    // ---------------------------------------------------------

    public List<ProductResponse> searchProducts(String keyword) {

        return productRepository.searchProducts(keyword)
                .stream()
                .map(this::toResponse)
                .toList();
    }


    // ---------------------------------------------------------
    // ADD PRODUCT + CACHE EVICTION
    // ---------------------------------------------------------

    @Caching(evict = {

            @CacheEvict(
                    value = "latestProducts",
                    allEntries = true
            ),

            @CacheEvict(
                    value = "productsByCategory",
                    allEntries = true
            )
    })
    public Product addProduct(Product product) {

        Product savedProduct = productRepository.save(product);

        log.info("Product added: {}", savedProduct.getId());

        return savedProduct;
    }


    // ---------------------------------------------------------
    // UPDATE PRODUCT + CACHE EVICTION
    // ---------------------------------------------------------

    @Caching(evict = {

            @CacheEvict(
                    value = "productById",
                    key = "#id"
            ),

            @CacheEvict(
                    value = "latestProducts",
                    allEntries = true
            ),

            @CacheEvict(
                    value = "productsByCategory",
                    allEntries = true
            )
    })
    public Product updateProduct(Long id, Product updatedProduct) {

        Product existing = productRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Product not found")
                );

        existing.setName(updatedProduct.getName());
        existing.setDescription(updatedProduct.getDescription());
        existing.setPrice(updatedProduct.getPrice());
        existing.setStock(updatedProduct.getStock());
        existing.setImageUrl(updatedProduct.getImageUrl());
        existing.setCategory(updatedProduct.getCategory());

        Product savedProduct = productRepository.save(existing);

        log.info("Product updated: {}", id);

        return savedProduct;
    }


    // ---------------------------------------------------------
    // DELETE PRODUCT + REFERENCES + CACHE EVICTION
    // ---------------------------------------------------------

    @Transactional
    @Caching(evict = {

            @CacheEvict(
                    value = "productById",
                    key = "#productId"
            ),

            @CacheEvict(
                    value = "latestProducts",
                    allEntries = true
            ),

            @CacheEvict(
                    value = "productsByCategory",
                    allEntries = true
            )
    })
    public void deleteProductAndReferences(Long productId) {

        log.info("Deleting product and all references: {}", productId);

        productImageRepository.deleteByProductId(productId);

        cartItemRepository.deleteByProductId(productId);

        wishlistRepository.deleteByProductId(productId);

        orderItemRepository.deleteByProductId(productId);

        productRepository.deleteById(productId);

        log.info("Product deleted: {}", productId);
    }


    // ---------------------------------------------------------
    // GET PRODUCTS BY CATEGORY - REDIS CACHE
    // ---------------------------------------------------------

    @Cacheable(
            value = "productsByCategory",
            key = "#category.toLowerCase()"
    )
    public List<ProductResponse> getProductsByCategory(String category) {

        log.info("CACHE MISS: Fetching category {} from MySQL", category);

        return productRepository.findByCategoryIgnoreCase(category)
                .stream()
                .map(this::toResponse)
                .toList();
    }


    // ---------------------------------------------------------
    // PAGINATION - DATABASE
    // ---------------------------------------------------------

    public Page<Product> pagination(
            int page,
            int size,
            String sortBy,
            String direction
    ) {

        Sort sort;

        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page must be greater than or equal to 0"
            );
        }

        if (size < 1 || size > 50) {
            throw new IllegalArgumentException(
                    "Size must be between 1 and 50"
            );
        }

        if (!sortBy.equals("price") && !sortBy.equals("name")) {
            throw new IllegalArgumentException(
                    "Invalid sort field"
            );
        }

        if (direction.equalsIgnoreCase("asc")) {

            sort = Sort.by(sortBy).ascending();

        } else if (direction.equalsIgnoreCase("desc")) {

            sort = Sort.by(sortBy).descending();

        } else {

            throw new IllegalArgumentException(
                    "Direction must be asc or desc"
            );
        }

        Pageable pageable = PageRequest.of(page, size, sort);

        return productRepository.findAll(pageable);
    }


    // ---------------------------------------------------------
    // PRODUCT ENTITY TO DTO
    // ---------------------------------------------------------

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
                imageUrls
        );
    }
}