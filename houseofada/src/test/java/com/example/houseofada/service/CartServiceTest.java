package com.example.houseofada.service;

import com.example.houseofada.dto.CartDto;
import com.example.houseofada.exception.UserNotFoundException;
import com.example.houseofada.model.Cart;
import com.example.houseofada.model.CartItem;
import com.example.houseofada.model.Product;
import com.example.houseofada.model.User;
import com.example.houseofada.repository.CartItemRepository;
import com.example.houseofada.repository.CartRepository;
import com.example.houseofada.repository.ProductRepository;
import com.example.houseofada.repository.UserRepository;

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
class CartServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @InjectMocks
    private CartService cartService;

    private User user;
    private Product product;
    private Cart cart;
    private CartItem cartItem;

    private final Long userId = 1L;
    private final Long productId = 10L;
    private final String size = "M";

    @BeforeEach
    void setUp() {

        user = new User();
        user.setId(userId);

        product = new Product();
        product.setId(productId);
        product.setName("Test Product");
        product.setPrice(500.0);

        cart = new Cart();
        cart.setId(1L);
        cart.setUser(user);
        cart.setTotalItems(0);
        cart.setTotalPrice(0.0);

        cartItem = new CartItem();
        cartItem.setCart(cart);
        cartItem.setProduct(product);
        cartItem.setSize(size);
        cartItem.setQuantity(2);
        cartItem.setPrice(500.0);
        cartItem.setTotalPrice(1000.0);
    }

    // 1. Add new product to cart

    @Test
    void addItem() {

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(cartRepository.findByUser(user))
                .thenReturn(Optional.of(cart));

        when(cartItemRepository.findByCartAndProductAndSize(
                cart, product, size))
                .thenReturn(Optional.empty());

        when(cartItemRepository.save(any(CartItem.class)))
                .thenAnswer(invocation -> {
                    CartItem item = invocation.getArgument(0);
                    cart.getCartItems().add(item);
                    return item;
                });

        when(cartItemRepository.findByCart(cart))
                .thenAnswer(invocation ->
                        List.copyOf(cart.getCartItems()));

        when(cartRepository.save(cart))
                .thenReturn(cart);

        CartDto result =
                cartService.addItem(userId, productId, size, 2);

        assertNotNull(result);
        assertEquals(2, cart.getTotalItems());
        assertEquals(1000.0, cart.getTotalPrice(), 0.001);
        assertEquals(1, cart.getCartItems().size());

        CartItem savedItem = cart.getCartItems()
                .iterator().next();

        assertEquals(2, savedItem.getQuantity());
        assertEquals(size, savedItem.getSize());
        assertEquals(1000.0, savedItem.getTotalPrice(), 0.001);

        verify(cartItemRepository).save(any(CartItem.class));
        verify(cartRepository).save(cart);
    }

    // 2. Add existing product to cart

    @Test
    void addExistingItem() {

        cart.getCartItems().add(cartItem);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(cartRepository.findByUser(user))
                .thenReturn(Optional.of(cart));

        when(cartItemRepository.findByCartAndProductAndSize(
                cart, product, size))
                .thenReturn(Optional.of(cartItem));

        when(cartItemRepository.findByCart(cart))
                .thenReturn(List.of(cartItem));

        when(cartRepository.save(cart))
                .thenReturn(cart);

        CartDto result =
                cartService.addItem(userId, productId, size, 3);

        assertNotNull(result);
        assertEquals(5, cartItem.getQuantity());
        assertEquals(5, cart.getTotalItems());
        assertEquals(2500.0, cart.getTotalPrice(), 0.001);
        assertEquals(1, cart.getCartItems().size());

        verify(cartItemRepository).save(cartItem);
    }

    // 3. Get user cart

    @Test
    void getUserCart() {

        cart.getCartItems().add(cartItem);
        cart.setTotalItems(2);
        cart.setTotalPrice(1000.0);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(cartRepository.findByUser(user))
                .thenReturn(Optional.of(cart));

        CartDto result = cartService.getUserCart(userId);

        assertNotNull(result);
        assertEquals(2, result.getTotalItems());
        assertEquals(1000.0, result.getTotalPrice(), 0.001);
        assertEquals(1, result.getItems().size());

        verify(cartRepository).findByUser(user);
    }

    // 4. Update product quantity

    @Test
    void updateQuantity() {

        cart.getCartItems().add(cartItem);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(cartRepository.findByUser(user))
                .thenReturn(Optional.of(cart));

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(cartItemRepository.findByCartAndProductAndSize(
                cart, product, size))
                .thenReturn(Optional.of(cartItem));

        when(cartItemRepository.findByCart(cart))
                .thenReturn(List.of(cartItem));

        when(cartRepository.save(cart))
                .thenReturn(cart);

        CartDto result = cartService.updateQuantity(
                userId, productId, size, 4);

        assertNotNull(result);
        assertEquals(4, cartItem.getQuantity());
        assertEquals(2000.0, cartItem.getTotalPrice(), 0.001);
        assertEquals(4, cart.getTotalItems());
        assertEquals(2000.0, cart.getTotalPrice(), 0.001);

        verify(cartItemRepository).save(cartItem);
        verify(cartRepository).save(cart);
    }

    // 5. Remove product from cart

    @Test
    void removeItem() {

        cart.getCartItems().add(cartItem);
        cart.setTotalItems(2);
        cart.setTotalPrice(1000.0);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(cartRepository.findByUser(user))
                .thenReturn(Optional.of(cart));

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(cartItemRepository.findByCartAndProductAndSize(
                cart, product, size))
                .thenReturn(Optional.of(cartItem));

        when(cartItemRepository.findByCart(cart))
                .thenReturn(List.of());

        when(cartRepository.save(cart))
                .thenReturn(cart);

        CartDto result =
                cartService.removeItem(userId, productId, size);

        assertNotNull(result);
        assertTrue(cart.getCartItems().isEmpty());
        assertEquals(0, cart.getTotalItems());
        assertEquals(0.0, cart.getTotalPrice(), 0.001);

        verify(cartItemRepository).delete(cartItem);
        verify(cartRepository).save(cart);
    }

    // 6. Clear entire cart

    @Test
    void clearCart() {

        cart.getCartItems().add(cartItem);
        cart.setTotalItems(2);
        cart.setTotalPrice(1000.0);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(cartRepository.findByUser(user))
                .thenReturn(Optional.of(cart));

        cartService.clearCart(userId);

        assertTrue(cart.getCartItems().isEmpty());
        assertEquals(0, cart.getTotalItems());
        assertEquals(0.0, cart.getTotalPrice(), 0.001);

        verify(cartItemRepository).deleteAll(anyIterable());
        verify(cartRepository).save(cart);
    }

    // 7. Invalid user

    @Test
    void getCartWithInvalidUser() {

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        assertThrows(
                UserNotFoundException.class,
                () -> cartService.getUserCart(userId)
        );

        verifyNoInteractions(cartRepository);
    }

    // 8. Invalid product

    @Test
    void addInvalidProduct() {

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(productRepository.findById(productId))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> cartService.addItem(
                        userId, productId, size, 2)
        );

        assertEquals(
                "Product not found with id: " + productId,
                exception.getMessage()
        );

        verifyNoInteractions(cartItemRepository);
        verifyNoInteractions(cartRepository);
    }
}