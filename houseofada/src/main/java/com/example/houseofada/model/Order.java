package com.example.houseofada.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
@Table(
        name = "orders",
        indexes = {
                @Index(name = "idx_order_code", columnList = "orderCode")
        }
)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Double totalAmount;



    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonManagedReference
    private List<OrderItem> items = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)// or OneToOne if one order has one address
    @JoinColumn(name = "address_id")
    private Address shippingAddress;

    @Column(unique = true, nullable = false)
    private String orderCode;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    @JsonIgnore
    private User user;


    private String paymentId;
    private String razorpayOrderId;
    @Enumerated(EnumType.STRING)
    private RefundStatus refundStatus;

    private String refundId;
    @Column(name = "paid_amount")
    private Double paidAmount;
    private String courierName;
    private String trackingId;




}
