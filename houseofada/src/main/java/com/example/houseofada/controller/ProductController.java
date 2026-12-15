package com.example.houseofada.controller;

import com.example.houseofada.dto.BulkProductResponse;
import com.example.houseofada.dto.ProductPageResponse;
import com.example.houseofada.dto.ProductResponse;
import com.example.houseofada.model.Product;
import com.example.houseofada.model.ProductImage;
import com.example.houseofada.repository.ProductImageRepository;
import com.example.houseofada.repository.ProductRepository;
import com.example.houseofada.service.BulkProductService;
import com.example.houseofada.service.ImageUploadService;
import com.example.houseofada.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Slf4j
@RestController
@RequestMapping("/products")
@CrossOrigin(origins = "*")
public class ProductController {

    private final ProductService productService;
    private final ImageUploadService imageUploadService;
    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final BulkProductService bulkProductService;

    public ProductController(
            ProductService productService,
            ImageUploadService imageUploadService,
            ProductRepository productRepository,
            ProductImageRepository productImageRepository, BulkProductService bulkProductService
    ) {
        this.productService = productService;
        this.imageUploadService = imageUploadService;
        this.productRepository = productRepository;
        this.productImageRepository = productImageRepository;
        this.bulkProductService = bulkProductService;
    }

    // CATEGORY
    @GetMapping("/category")
    public List<ProductResponse> getByCategory(@RequestParam String category) {
        return productService.getProductsByCategory(category);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping(
            value = "/bulk-upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<BulkProductResponse> bulkUploadProducts(
            @RequestParam("file") MultipartFile file
    ) throws IOException {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file");
        }

        BulkProductResponse response =
                bulkProductService.uploadProducts(file);

        return ResponseEntity.ok(response);
    }

    // LATEST
    @GetMapping("/latest")
    public ProductPageResponse getLatestProducts(@RequestParam int page) {
        return productService.getLatestProducts(page);
    }


    @GetMapping("/pagination")
    public Page<Product> getPagination(
            @RequestParam int page,
            @RequestParam int size,
            @RequestParam(defaultValue = "price") String sortBy,
            @RequestParam(defaultValue = "asc") String direction
    ){
        return productService.pagination(page,size,sortBy,direction);
    }
    // BY ID
    @GetMapping("/id/{productId}")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable Long productId) {
        return ResponseEntity.ok(productService.getProductById(productId));
    }

    // UPLOAD
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/upload")
    public Product uploadProduct(
            @RequestParam String name,
            @RequestParam String description,
            @RequestParam double price,
            @RequestParam int stock,
            @RequestParam String category,
            @RequestParam MultipartFile mainImage,
            @RequestParam(required = false) List<MultipartFile> images
    ) throws IOException {

        String mainImageUrl = imageUploadService.uploadImage(mainImage);

        Product product = new Product();
        product.setName(name);
        product.setDescription(description);
        product.setPrice(price);
        product.setStock(stock);
        product.setCategory(category);
        product.setImageUrl(mainImageUrl);

        Product savedProduct = productService.addProduct(product);

        if (images != null && !images.isEmpty()) {
            List<ProductImage> gallery = images.stream()
                    .map(img -> {
                        try {
                            return ProductImage.builder()
                                    .imageUrl(imageUploadService.uploadImage(img))
                                    .product(savedProduct)
                                    .build();
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    })
                    .toList();

            productImageRepository.saveAll(gallery);

            // ✅ ADD THIS LINE
            savedProduct.setImages(gallery);
        }
        return savedProduct;
    }

    // SEARCH
    @GetMapping("/search")
    public ResponseEntity<List<ProductResponse>> searchProducts(@RequestParam String keyword) {
        return ResponseEntity.ok(productService.searchProducts(keyword));
    }

    // DELETE
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/id/{productId}")
    public void deleteProduct(@PathVariable Long productId) {
        productService.deleteProductAndReferences(productId);
    }

    // UPDATE
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/id/{productId}")
    public Product updateProduct(
            @PathVariable Long productId,
            @RequestBody Product product
    ) {
        return productService.updateProduct(productId, product);
    }
}
