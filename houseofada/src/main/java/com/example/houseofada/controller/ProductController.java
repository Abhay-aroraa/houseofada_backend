package com.example.houseofada.controller;

import com.example.houseofada.model.Product;
import com.example.houseofada.repository.ProductRepository;
import com.example.houseofada.service.ImageUploadService;
import com.example.houseofada.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;



@Slf4j
@RestController
@RequestMapping("/products")
@CrossOrigin(origins = "*")
public class ProductController {

    private final ProductService productService;
    private final ImageUploadService imageUploadService;
    private  final ProductRepository productRepository;

    public ProductController(ProductService productService, ImageUploadService imageUploadService, ProductRepository productRepository) {
        this.productService = productService;
        this.imageUploadService = imageUploadService;
        this.productRepository = productRepository;
    }
    @GetMapping("/category")
    public List<Product> getByCategory(@RequestParam String category) {
        return productRepository.findByCategoryIgnoreCase(category);
    }



    @GetMapping("/list")
    public ResponseEntity<List<Product>> getAllProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int limit,
            @RequestParam(defaultValue = "none") String sort
    ) {
        List<Product> products = productService.getPaginatedProducts(page, limit, sort);
        return ResponseEntity.ok(products);
    }



    @GetMapping("/id/{productId}")
    public ResponseEntity<Product> getProductById(@PathVariable Long productId) {
        log.info("Fetching product by id: {}", productId);
        try {
            Product product = productService.getProductById(productId);
            return ResponseEntity.ok(product);
        } catch (RuntimeException e) {
            log.error("Product not found: {}", e.getMessage());
            return ResponseEntity.status(404).body(null);
        }
    }


    // POST: Add a new product
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/upload")
    public Product uploadProduct(
            @RequestParam("name") String name,
            @RequestParam("description") String description,
            @RequestParam("price") double price,
            @RequestParam("file") MultipartFile file,
            @RequestParam("stock") int stock,
            @RequestParam("category") String category)


    {

        log.info("Uploading new product with image: {}", name);
        try {

            String imageUrl = imageUploadService.uploadImage(file); // Cloudinary upload
            Product product = new Product();
            product.setName(name);
            product.setDescription(description);
            product.setPrice(price);
            product.setImageUrl(imageUrl);
            product.setStock(stock);
            product.setCategory(category);
            return productService.addProduct(product);
        } catch (Exception e) {
            log.error("Error uploading product: {}", e.getMessage());
            throw new RuntimeException("Failed to upload product image");
        }
    }

    @GetMapping("/search")
    public ResponseEntity<?> searchProducts(@RequestParam String keyword) {
        log.info("🔍 Received search request for keyword: {}", keyword);

        try {
            List<Product> products = productRepository.searchProducts(keyword);
            log.info("✅ Found {} products matching keyword '{}'", products.size(), keyword);

            if (products.isEmpty()) {
                return ResponseEntity.ok("No products found for keyword: " + keyword);
            }

            return ResponseEntity.ok(products);
        } catch (Exception e) {
            log.error("❌ Error occurred while searching products with keyword '{}'", keyword, e);
            return ResponseEntity.internalServerError().body("An error occurred while searching products.");
        }
    }


    // DELETE: Delete product by ID
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/id/{productId}")
    public void deleteProduct(@PathVariable Long productId) {
        log.info("Request to delete product with ID: {}", productId);
        productService.deleteProductAndReferences(productId);
        log.info("Product deleted successfully: {}", productId);
    }

    // PUT: Update product by ID
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/id/{productId}")
    public Product updateProduct(@PathVariable Long productId, @RequestBody Product product) {
        log.info("Request to update product with ID: {}", productId);
        Product updatedProduct = productService.updateProduct(productId, product);
        log.info("Product updated successfully: {}", updatedProduct.getId());
        return updatedProduct;
    }
}