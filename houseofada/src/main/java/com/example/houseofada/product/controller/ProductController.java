package com.example.houseofada.product.controller;

import com.example.houseofada.product.model.Product;
import com.example.houseofada.product.service.ImageUploadService;
import com.example.houseofada.product.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/products")
@CrossOrigin(origins = "*")
public class ProductController {

    private final ProductService productService;
    private final ImageUploadService imageUploadService;

    // ✅ FIXED CONSTRUCTOR (ONLY SERVICES)
    public ProductController(ProductService productService,
                             ImageUploadService imageUploadService) {
        this.productService = productService;
        this.imageUploadService = imageUploadService;
    }

    @GetMapping("/category")
    public List<Product> getByCategory(@RequestParam String category) {
        return productService.getByCategory(category);
    }

    @GetMapping("/list")
    public ResponseEntity<List<Product>> getAllProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int limit,
            @RequestParam(defaultValue = "none") String sort
    ) {
        return ResponseEntity.ok(
                productService.getPaginatedProducts(page, limit, sort)
        );
    }

    @GetMapping("/id/{productId}")
    public Product getProductById(@PathVariable Long productId) {
        return productService.getProductById(productId);
    }

    // ✅ TEMPORARILY KEEP SIMPLE (NO IMAGE LOGIC CHANGE)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/upload")
    public Product uploadProduct(
            @RequestParam("name") String name,
            @RequestParam("description") String description,
            @RequestParam("price") double price,
            @RequestParam("stock") int stock,
            @RequestParam("category") String category,
            @RequestParam("mainImage") MultipartFile mainImage,
            @RequestParam("images") List<MultipartFile> images
    ) {
        return productService.uploadProduct(
                name, description, price, stock, category, mainImage, images
        );
    }

    @GetMapping("/search")
    public List<Product> searchProducts(@RequestParam String keyword) {
        return productService.searchProducts(keyword);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/id/{productId}")
    public void deleteProduct(@PathVariable Long productId) {
        productService.deleteProduct(productId);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/id/{productId}")
    public Product updateProduct(
            @PathVariable Long productId,
            @RequestBody Product product
    ) {
        return productService.updateProduct(productId, product);
    }
}
