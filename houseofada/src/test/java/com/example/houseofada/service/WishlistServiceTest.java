package com.example.houseofada.service;

import com.example.houseofada.model.Product;
import com.example.houseofada.model.User;
import com.example.houseofada.model.Wishlist;
import com.example.houseofada.dto.WishlistResponse;
import com.example.houseofada.repository.ProductRepository;
import com.example.houseofada.repository.UserRepository;
import com.example.houseofada.repository.WishlistRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WishlistServiceTest {

    @Mock
    private WishlistRepository wishlistRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private WishlistService wishlistService;

    private User user;
    private Product product;

    private final String email = "test@gmail.com";
    private final Long productId = 1L;

    @BeforeEach
    void setUp() {
        user = mock(User.class);
        product = mock(Product.class);
    }

    @Test
    void addToWishlist() {

        // Arrange
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(wishlistRepository.existsByUserAndProduct(user, product))
                .thenReturn(false);

        // Act
        String result = wishlistService.addToWishlist(email, productId);

        // Assert
        assertEquals("Added to wishlist!", result);

        verify(wishlistRepository, times(1))
                .save(any(Wishlist.class));
    }

    @Test
    void getWishlistItems() {

        // Arrange
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(wishlistRepository.findByUser(user))
                .thenReturn(List.of());

        // Act
        List<WishlistResponse> result =
                wishlistService.getWishlistItems(email);

        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(wishlistRepository, times(1))
                .findByUser(user);
    }

    @Test
    void removeFromWishlist() {

        // Arrange
        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        // Act
        String result =
                wishlistService.removeFromWishlist(email, productId);

        // Assert
        assertEquals("Removed from wishlist!", result);

        verify(wishlistRepository, times(1))
                .deleteByUserAndProduct(user, product);
    }
}