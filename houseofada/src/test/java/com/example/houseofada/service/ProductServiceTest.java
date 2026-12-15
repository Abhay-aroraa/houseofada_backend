package com.example.houseofada.service;

import com.example.houseofada.dto.ProductPageResponse;
import com.example.houseofada.dto.ProductResponse;
import com.example.houseofada.model.Product;
import com.example.houseofada.repository.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.*;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private WishlistRepository wishlistRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private ProductImageRepository productImageRepository;

    @InjectMocks
    private ProductService productService;

    private Product product;
    private final Long productId = 1L;

    @BeforeEach
    void setUp() {

        product = new Product();
        product.setId(productId);
        product.setName("Anarkali Suit");
        product.setDescription("Premium ethnic wear");
        product.setPrice(1500.0);
        product.setStock(20);
        product.setCategory("indian");

        product.setImageUrl("https://example.com/product.jpg");
    }


    // 1. Get latest products

    @Test
    void getLatestProducts() {

        Pageable pageable = PageRequest.of(
                0, 20,
                Sort.by("createdAt").descending()
        );

        Page<Product> productPage = new PageImpl<>(
                List.of(product), pageable, 21
        );

        when(productRepository.findAll(pageable))
                .thenReturn(productPage);

        ProductPageResponse result =
                productService.getLatestProducts(0);

        assertNotNull(result);
        assertEquals(1, result.getProducts().size());
        assertEquals("Anarkali Suit",
                result.getProducts().get(0).name());

        verify(productRepository).findAll(pageable);
    }

    // 2. Get product by ID

    @Test
    void getProductById() {

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        ProductResponse result =
                productService.getProductById(productId);

        assertNotNull(result);
        assertEquals(productId, result.id());
        assertEquals("Anarkali Suit", result.name());
        assertEquals(1500.0, result.price(), 0.001);
        assertEquals(20, result.stock());

        verify(productRepository).findById(productId);
    }

    // 3. Product not found

    @Test
    void getProductByInvalidId() {

        when(productRepository.findById(productId))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> productService.getProductById(productId)
        );

        assertEquals("Product not found",
                exception.getMessage());
    }

    // 4. Search products

    @Test
    void searchProducts() {

        when(productRepository.searchProducts("Anarkali"))
                .thenReturn(List.of(product));

        List<ProductResponse> result =
                productService.searchProducts("Anarkali");

        assertEquals(1, result.size());
        assertEquals("Anarkali Suit",
                result.get(0).name());

        verify(productRepository)
                .searchProducts("Anarkali");
    }

    // 5. Search with no matching products

    @Test
    void searchProductsWithNoResults() {

        when(productRepository.searchProducts("Unknown"))
                .thenReturn(List.of());

        List<ProductResponse> result =
                productService.searchProducts("Unknown");

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // 6. Add product

    @Test
    void addProduct() {

        when(productRepository.save(product))
                .thenReturn(product);

        Product result =
                productService.addProduct(product);

        assertNotNull(result);
        assertEquals(productId, result.getId());
        assertEquals("Anarkali Suit", result.getName());

        verify(productRepository).save(product);
    }

    // 7. Update product

    @Test
    void updateProduct() {

        Product updatedProduct = new Product();

        updatedProduct.setName("Updated Anarkali");
        updatedProduct.setDescription("New description");
        updatedProduct.setPrice(2000.0);
        updatedProduct.setStock(30);
        updatedProduct.setCategory("winter");
        updatedProduct.setImageUrl(
                "https://example.com/updated.jpg"
        );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        Product result = productService.updateProduct(
                productId, updatedProduct
        );

        assertEquals("Updated Anarkali", result.getName());
        assertEquals("New description", result.getDescription());
        assertEquals(2000.0, result.getPrice(), 0.001);
        assertEquals(30, result.getStock());
        assertEquals("winter", result.getCategory());
        assertEquals(updatedProduct.getImageUrl(),
                result.getImageUrl());

        verify(productRepository).save(product);
    }

    // 8. Delete product and its references

    @Test
    void deleteProductAndReferences() {

        productService.deleteProductAndReferences(productId);

        InOrder inOrder = inOrder(
                productImageRepository,
                cartItemRepository,
                wishlistRepository,
                orderItemRepository,
                productRepository
        );

        inOrder.verify(productImageRepository)
                .deleteByProductId(productId);

        inOrder.verify(cartItemRepository)
                .deleteByProductId(productId);

        inOrder.verify(wishlistRepository)
                .deleteByProductId(productId);

        inOrder.verify(orderItemRepository)
                .deleteByProductId(productId);

        inOrder.verify(productRepository)
                .deleteById(productId);
    }

    // 9. Get products by category

    @Test
    void getProductsByCategory() {

        when(productRepository
                .findByCategoryIgnoreCase("indian"))
                .thenReturn(List.of(product));

        List<ProductResponse> result =
                productService.getProductsByCategory("indian");

        assertEquals(1, result.size());
        assertEquals("indian", result.get(0).category());

        verify(productRepository)
                .findByCategoryIgnoreCase("indian");
    }

    // 10. Valid pagination

    @Test
    void pagination() {

        Pageable pageable = PageRequest.of(
                0, 10,
                Sort.by("price").ascending()
        );

        Page<Product> productPage = new PageImpl<>(
                List.of(product), pageable, 1
        );

        when(productRepository.findAll(pageable))
                .thenReturn(productPage);

        Page<Product> result = productService.pagination(
                0, 10, "price", "asc"
        );

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());

        verify(productRepository).findAll(pageable);
    }

    // 11. Invalid page number

    @Test
    void paginationWithInvalidPage() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> productService.pagination(
                        -1, 10, "price", "asc"
                )
        );

        assertEquals(
                "Page must be greater than or equal to 0",
                exception.getMessage()
        );

        verifyNoInteractions(productRepository);
    }

    // 12. Invalid page size

    @Test
    void paginationWithInvalidSize() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> productService.pagination(
                        0, 100, "price", "asc"
                )
        );

        assertEquals(
                "Size must be between 1 and 50",
                exception.getMessage()
        );

        verifyNoInteractions(productRepository);
    }

    // 13. Invalid sorting parameters

    @Test
    void paginationWithInvalidSorting() {

        IllegalArgumentException fieldException = assertThrows(
                IllegalArgumentException.class,
                () -> productService.pagination(
                        0, 10, "invalidField", "asc"
                )
        );

        assertEquals(
                "Invalid sort field",
                fieldException.getMessage()
        );

        IllegalArgumentException directionException = assertThrows(
                IllegalArgumentException.class,
                () -> productService.pagination(
                        0, 10, "price", "invalid"
                )
        );

        assertEquals(
                "Direction must be asc or desc",
                directionException.getMessage()
        );

        verifyNoInteractions(productRepository);
    }
}