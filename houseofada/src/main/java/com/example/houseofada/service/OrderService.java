package com.example.houseofada.service;

import com.example.houseofada.dto.*;
import com.example.houseofada.exception.UserNotFoundException;
import com.example.houseofada.model.*;
import com.example.houseofada.product.model.Product;
import com.example.houseofada.product.service.ProductService;
import com.example.houseofada.repository.OrderItemRepository;
import com.example.houseofada.repository.OrderRepository;
import com.example.houseofada.product.repository.ProductRepository;
import com.example.houseofada.repository.UserRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.transaction.annotation.Transactional;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;


import java.time.LocalDate;
import java.util.*;

@Service
@Slf4j
public class OrderService {

    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private ProductService productService;

    @Autowired
    private OrderItemRepository orderItemRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;


    @Transactional
    @CacheEvict(value = "products", allEntries = true)
    public OrderResponseDTO createOrderAfterPayment(
            CreateOrderRequest request,
            String razorpayOrderId,
            String razorpayPaymentId
    ) {


        log.info("🔥 Starting createOrderAfterPayment()");
        log.info("📦 Incoming order request: {}", request);
        log.info("💳 Razorpay Order ID: {}, Payment ID: {}", razorpayOrderId, razorpayPaymentId);

        // 1️⃣ Validate user
        log.info("🔍 Validating user ID: {}", request.getUserId());
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new UserNotFoundException("User not found"));
        log.info("✅ User found: {} ({})", user.getName(), user.getEmail());

        // 2️⃣ Prepare Address
        log.info("📍 Creating shipping address...");
        Address address = Address.builder()
                .customerName(request.getShippingAddress().getCustomerName())
                .phone(request.getShippingAddress().getPhone())
                .addressLine(request.getShippingAddress().getAddressLine())
                .city(request.getShippingAddress().getCity())
                .pincode(request.getShippingAddress().getPincode())
                .build();
        log.info("✅ Address created: {}", address);

        // 3️⃣ Create Order (not saved yet)
        log.info("🛒 Creating new order object...");
        Order order = Order.builder()
                .user(user)
                .shippingAddress(address)
                .status("PAID")
                .orderCode(generateOrderCode())
                .razorpayOrderId(razorpayOrderId)
                .paymentId(razorpayPaymentId)
                .build();
        log.info("🆕 Order created with code: {}", order.getOrderCode());

        double totalAmount = 0;
        List<OrderItem> orderItems = new ArrayList<>();

        // 4️⃣ Loop through request items
        log.info("📦 Processing {} order items...", request.getItems().size());
        for (OrderItemRequest itemRequest : request.getItems()) {

            log.info("➡️ Processing product ID {} with qty {}",
                    itemRequest.getProductId(), itemRequest.getQuantity());

            // Lock product row
            Product product = productRepository.findProductForUpdate(itemRequest.getProductId());
            log.info("🔐 Locked product: {} | Current stock: {}", product.getName(), product.getStock());

            int purchasedQty = itemRequest.getQuantity();

            // Validate qty
            if (purchasedQty <= 0) {
                log.error("❌ Invalid qty {} for product {}", purchasedQty, product.getName());
                throw new RuntimeException("Invalid quantity for " + product.getName());
            }

            // Check stock
            if (product.getStock() < purchasedQty) {
                log.error("❌ Insufficient stock for {} | Requested: {} | Available: {}",
                        product.getName(), purchasedQty, product.getStock());
                throw new RuntimeException("Insufficient stock for " + product.getName());
            }

            // Update stock
            int newStock = product.getStock() - purchasedQty;
            product.setStock(newStock);
            productRepository.save(product);



                redisTemplate.delete("product:" + product.getId());

                Set<String> keys = redisTemplate.keys("products:*");
                if (keys != null && !keys.isEmpty()) {
                    redisTemplate.delete(keys);
                    log.info("Redis LIST cache cleared: " + keys);
                }



                log.info("🟢 Stock updated for {} | Old: {} | New: {}",
                    product.getName(), product.getStock() + purchasedQty, newStock);

            // Create Order Item
            OrderItem orderItem = OrderItem.builder()
                    .order(order)
                    .product(product)
                    .quantity(purchasedQty)
                    .price(product.getPrice() * purchasedQty)
                    .size(itemRequest.getSize())
                    .build();

            log.info("📄 Created order item: product={}, qty={}, size={}, totalPrice={}",
                    product.getName(), purchasedQty, itemRequest.getSize(), orderItem.getPrice());

            totalAmount += orderItem.getPrice();
            orderItems.add(orderItem);
        }

        // 5️⃣ Finalize Order
        order.setTotalAmount(totalAmount);
        order.setItems(orderItems);
        log.info("💰 Total order amount: {}", totalAmount);

        // 6️⃣ Save Order
        log.info("💾 Saving final order...");
        Order savedOrder = orderRepository.save(order);
        log.info("✅ Order saved successfully with ID {}", savedOrder.getId());

        // 7️⃣ Convert Order Items → DTO
        List<OrderItemDTO> itemsDTO = savedOrder.getItems().stream()
                .map(item -> new OrderItemDTO(
                        item.getId(),
                        item.getProduct().getName(),
                        item.getProduct().getDescription(),
                        item.getProduct().getImageUrl(),
                        item.getProduct().getPrice(),
                        item.getQuantity(),
                        item.getPrice(),
                        item.getSize()
                )).toList();

        log.info("📝 Mapped {} items to DTO", itemsDTO.size());

        // 8️⃣ Address DTO
        AddressDTO addressDTO = new AddressDTO(
                savedOrder.getShippingAddress().getId(),
                savedOrder.getShippingAddress().getCustomerName(),
                savedOrder.getShippingAddress().getPhone(),
                savedOrder.getShippingAddress().getAddressLine(),
                savedOrder.getShippingAddress().getCity(),
                savedOrder.getShippingAddress().getPincode()
        );

        log.info("📬 Address DTO created: {}", addressDTO);

        // 9️⃣ Final Response DTO
        OrderResponseDTO response = new OrderResponseDTO(
                savedOrder.getId(),
                savedOrder.getOrderCode(),
                savedOrder.getUser().getName(),
                savedOrder.getUser().getEmail(),
                addressDTO,
                savedOrder.getTotalAmount(),
                savedOrder.getStatus(),
                savedOrder.getPaymentId(),
                savedOrder.getCreatedAt(),
                itemsDTO
        );

        log.info("🎉 Final OrderResponseDTO prepared successfully!");
        log.info("🔚 Ending createOrderAfterPayment()");

        return response;
    }



    private String generateOrderCode() {
        long count = orderRepository.count() + 1;
        return String.format("HADA%d%06d", LocalDate.now().getYear(), count);
    }



    public List<AdminOrderDTO> getAllOrdersForAdmin() {
        List<Order> orders = orderRepository.findAll();

        return orders.stream().map(order -> {
            List<AdminOrderDTO.OrderItemDTO> items = order.getItems().stream()
                    .map(item -> AdminOrderDTO.OrderItemDTO.builder()
                            .productName(item.getProduct().getName())
                            .imageUrl(item.getProduct().getImageUrl())
                            .quantity(item.getQuantity())
                            .price(item.getPrice())

                            .build())
                    .toList();

            return AdminOrderDTO.builder()
                    .id(order.getId())
                    .totalAmount(order.getTotalAmount())
                    .status(order.getStatus())
                    .paymentId(order.getPaymentId())
                    .createdAt(order.getCreatedAt())
                    .userName(order.getUser().getName())
                    .userEmail(order.getUser().getEmail())
                    .items(items)
                    .build();
        }).toList();
    }


    public List<Order> getMyOrders(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        log.info("Fetching orders for user: {}", email);
        if (user.getRole().equals("ADMIN")) {
            log.info("Admin fetching all orders");
            return orderRepository.findAll();
        } else {
            log.info("User fetching own orders: {}", email);
            return orderRepository.findByUser(user);
        }
    }


    public Optional<Order> getOrderById(Long id, String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        Optional<Order> order = orderRepository.findById(id);
        if (order.isPresent()) {
            return order;
        }
        log.warn("Unauthorized access for order {} by {}", id, email);
        return Optional.empty();
    }

    public Optional<Order> getById(Long id) {
        return orderRepository.findById(id);
    }

}