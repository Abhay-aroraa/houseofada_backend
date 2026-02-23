package com.example.houseofada.service;

import com.example.houseofada.dto.*;
import com.example.houseofada.exception.OrderCancellationNotAllowedException;
import com.example.houseofada.exception.OrderNotFoundException;
import com.example.houseofada.exception.UnauthorizedOrderActionException;
import com.example.houseofada.exception.UserNotFoundException;
import com.example.houseofada.model.*;
import com.example.houseofada.repository.*;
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
    private AddressRepository addressRepository;


    @Autowired
    private RefundService refundService;


    @Transactional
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
                .user(user) // optional but recommended
                .build();

        Address savedAddress = addressRepository.save(address);

        log.info("✅ Address saved with ID: {}", savedAddress.getId());

        log.info("✅ Address created: {}", address);


        log.info("🛒 Creating new order object...");
        Order order = Order.builder()
                .user(user)
                .shippingAddress(savedAddress)
                .status(OrderStatus.CONFIRMED)
                .orderCode(generateOrderCode())
                .razorpayOrderId(razorpayOrderId)
                .paymentId(razorpayPaymentId)
                .build();
        log.info("🆕 Order created with code: {}", order.getOrderCode());

        double totalAmount = 0;
        List<OrderItem> orderItems = new ArrayList<>();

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

    public Optional<Order> getOrderByRazorpayOrderId(String razorpayOrderId) {
        return orderRepository.findByRazorpayOrderId(razorpayOrderId);
    }

    public Order save(Order order) {
        return orderRepository.save(order);
    }


    private String generateOrderCode() {

        String year = String.valueOf(LocalDate.now().getYear());

        String randomPart = UUID.randomUUID()
                .toString()
                .substring(0, 6)
                .toUpperCase();

        return "ADA" + year + randomPart;
    }


    @Transactional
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
            ShippingAddressDTO shippingAddressDTO = null;

            Address address = order.getShippingAddress();
            if (address != null) {
                shippingAddressDTO = ShippingAddressDTO.builder()
                        .customerName(address.getCustomerName())
                        .phone(address.getPhone())
                        .addressLine(address.getAddressLine())
                        .city(address.getCity())
                        .pincode(address.getPincode())
                        .build();
            }

            return AdminOrderDTO.builder()
                    .id(order.getId())
                    .orderCode(order.getOrderCode())
                    .totalAmount(order.getTotalAmount())
                    .status(String.valueOf(order.getStatus()))
                    .paymentId(order.getPaymentId())
                    .createdAt(order.getCreatedAt())
                    .userName(order.getUser().getName())
                    .userEmail(order.getUser().getEmail())
                    .shippingAddress(shippingAddressDTO)
                    .items(items)
                    .build();
        }).toList();
    }





    @Transactional
    public Optional<AdminOrderDTO> getOrderByIdForAdmin(Long id) {

        Optional<Order> orderOpt = orderRepository.findByIdWithDetails(id);

        if (orderOpt.isEmpty()) {
            return Optional.empty();
        }

        Order order = orderOpt.get();

        // map items
        List<AdminOrderDTO.OrderItemDTO> items =
                order.getItems().stream()
                        .map(item -> AdminOrderDTO.OrderItemDTO.builder()
                                .productName(item.getProduct().getName())
                                .imageUrl(item.getProduct().getImageUrl())
                                .quantity(item.getQuantity())
                                .price(item.getPrice())
                                .build())
                        .toList();

        // ✅ map Address → ShippingAddressDTO
        ShippingAddressDTO shippingAddressDTO = null;

        Address address = order.getShippingAddress();

        if (address != null) {
            shippingAddressDTO = ShippingAddressDTO.builder()
                    .customerName(address.getCustomerName())
                    .phone(address.getPhone())
                    .addressLine(address.getAddressLine())
                    .city(address.getCity())
                    .pincode(address.getPincode())
                    .build();
        }

        // build dto
        AdminOrderDTO dto = AdminOrderDTO.builder()
                .id(order.getId())
                .orderCode(order.getOrderCode())
                .totalAmount(order.getTotalAmount())
                .status(order.getStatus().name())
                .paymentId(order.getPaymentId())
                .createdAt(order.getCreatedAt())
                .userName(order.getUser().getName())
                .userEmail(order.getUser().getEmail())
                .shippingAddress(shippingAddressDTO)
                .items(items)
                .build();

        return Optional.of(dto);
    }




    @Transactional(readOnly = true)
    public List<MyOrderDTO> getMyOrders(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Order> orders = user.getRole().equals("ADMIN")
                ? orderRepository.findAll()
                : orderRepository.findByUser(user);

        return orders.stream()
                .map(order -> MyOrderDTO.builder()
                        .id(order.getId())
                        .totalAmount(order.getTotalAmount())
                        .status(order.getStatus())
                        .createdAt(order.getCreatedAt())
                        .orderCode(order.getOrderCode())
                        .paymentId(order.getPaymentId())
                        .paidAmount(order.getPaidAmount())
                        .refundStatus(order.getRefundStatus())
                        .refundId(order.getRefundId())
                        .courierName(order.getCourierName())
                        .trackingId(order.getTrackingId())

                        .items(
                                order.getItems().stream()
                                        .map(item -> OrderItemDTO.builder()
                                                .id(item.getId())
                                                .productName(item.getProduct().getName())
                                                .productDescription(item.getProduct().getDescription())
                                                .productImageUrl(item.getProduct().getImageUrl())
                                                .productPrice(item.getProduct().getPrice())
                                                .quantity(item.getQuantity())
                                                .price(item.getPrice())
                                                .size(item.getSize())
                                                .build()
                                        )
                                        .toList()
                        )

                        .build()
                )
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<Order> getById(Long id) {
        return orderRepository.findByIdWithDetails(id);
    }



    @Transactional
    public void cancelOrder(Long orderId, String email) {
        log.info("🚨 CANCEL API HIT | orderId={} | email={}", orderId, email);


        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User not found"));

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));

        if (!order.getUser().getId().equals(user.getId())) {
            throw new UnauthorizedOrderActionException(
                    "You are not allowed to cancel this order"
            );
        }

        if (order.getStatus().ordinal() >= OrderStatus.DISPATCHED.ordinal()) {
            throw new OrderCancellationNotAllowedException(
                    "Order cannot be cancelled once packed"
            );
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setRefundStatus(RefundStatus.PENDING);


        for (OrderItem item : order.getItems()) {
            Product product = productRepository.findProductForUpdate(
                    item.getProduct().getId()
            );
            product.setStock(product.getStock() + item.getQuantity());
            productRepository.save(product);
        }
        refundService.initiateRefund(order);
        orderRepository.save(order);


    }

    @Transactional
    public void cancelOrderByAdmin(Long orderId, String adminEmail) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new OrderCancellationNotAllowedException("Order already cancelled");
        }

        order.setStatus(OrderStatus.CANCELLED);
        order.setRefundStatus(RefundStatus.PENDING);

        for (OrderItem item : order.getItems()) {
            Product product = productRepository.findProductForUpdate(
                    item.getProduct().getId()
            );
            product.setStock(product.getStock() + item.getQuantity());
            productRepository.save(product);
        }

        orderRepository.save(order);
        refundService.initiateRefund(order);


    }


    @Transactional
    public void dispatchOrder(Long orderId, DispatchRequest request) {

        log.info("🚚 DISPATCH STARTED | orderId={}", orderId);

        // 1️⃣ Validate request
        if (request == null) {
            log.error("❌ DispatchRequest is NULL | orderId={}", orderId);
            throw new UserNotFoundException("Dispatch request cannot be null");
        }

        log.info(
                "📦 Dispatch Request | courierName='{}' | trackingId='{}'",
                request.getCourierName(),
                request.getTrackingId()
        );

        // 2️⃣ Fetch order
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> {
                    log.error("❌ Order NOT FOUND | orderId={}", orderId);
                    return new OrderNotFoundException("Order not found");
                });

        log.info(
                "📄 Order Found | orderId={} | currentStatus={}",
                order.getId(),
                order.getStatus()
        );

        // 3️⃣ Validate status
        if (order.getStatus() != OrderStatus.IN_MAKING && order.getStatus() != OrderStatus.CONFIRMED) {
            log.error(
                    "❌ INVALID STATUS | orderId={} | expected=InMaking | actual={}",
                    orderId,
                    order.getStatus()
            );
            throw new UserNotFoundException("Only inMaking orders can be dispatched");
        }

        // 4️⃣ Update order
        order.setCourierName(request.getCourierName());
        order.setTrackingId(request.getTrackingId());
        order.setStatus(OrderStatus.DISPATCHED);


        // 5️⃣ Save
        orderRepository.save(order);

        log.info("🎉 DISPATCH COMPLETED SUCCESSFULLY | orderId={}", orderId);
    }



    @Transactional
    public void inMaking(Long orderId){

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));

        if (order.getStatus() != OrderStatus.CONFIRMED) {
            throw new RuntimeException("Only CONFIRMED orders can be inMaking");
        }

        order.setStatus(OrderStatus.IN_MAKING);

        orderRepository.save(order);

        log.info("Order moved to IN_MAKING | orderId={}", orderId);
    }

    @Transactional
    public void orderDelivered(Long orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> {
                    log.error("❌ Order NOT FOUND | orderId={}", orderId);
                    return new OrderNotFoundException("Order not found");
                });

        if (order.getStatus() != OrderStatus.DISPATCHED) {
            log.error(
                    "❌ INVALID ORDER STATUS | orderId={} | expected=DISPATCHED | actual={}",
                    orderId,
                    order.getStatus()
            );
            throw new UserNotFoundException("Only dispatched orders can be delivered");
        }

        order.setStatus(OrderStatus.DELIVERED);

        orderRepository.save(order);

        log.info("✅ ORDER DELIVERED | orderId={}", orderId);


    }

    @Transactional(readOnly = true)
    public List<AdminOrderDTO> searchByOrderCode(String code) {
        log.info("Searching order with code: {}", code);


        if (code == null || code.trim().isEmpty()) {
            log.warn("⚠️ Search code is null or empty");
            return List.of();
        }

        List<Order> orders =
                orderRepository.findByOrderCodeContainingIgnoreCaseWithUser(code);

        log.info("📦 Repository returned {} orders", orders.size());

        return orders.stream()
                .map(order -> AdminOrderDTO.builder()
                        .id(order.getId())
                        .orderCode(order.getOrderCode())
                        .totalAmount(order.getTotalAmount())
                        .status(order.getStatus().name())
                        .paymentId(order.getPaymentId())
                        .createdAt(order.getCreatedAt())
                        .userName(order.getUser() != null ? order.getUser().getName() : null)
                        .userEmail(order.getUser() != null ? order.getUser().getEmail() : null)
                        .build())
                .toList();

    }





}