package com.foodiehub.model;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "food_orders")
public class CustomerOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 40) private String orderCode;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) private UserAccount customer;
    @Column(nullable = false, length = 500) private String deliveryAddress;
    @Column(nullable = false, length = 30) private String status = "PLACED";
    @Column(nullable = false, length = 30) private String paymentStatus = "PENDING";
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal totalAmount;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal subtotalAmount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal discountAmount = BigDecimal.ZERO;
    @Column(length = 30) private String couponCode;
    @Column(length = 100) private String gatewayOrderId;
    @Column(length = 100) private String gatewayPaymentId;
    @Column(length = 160) private String assignedDeliveryEmail;
    private Double deliveryLatitude;
    private Double deliveryLongitude;
    @Column(nullable = false) private LocalDateTime createdAt = LocalDateTime.now();
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderLine> items = new ArrayList<OrderLine>();

    public void addItem(OrderLine item) { items.add(item); item.setOrder(this); }
    public Long getId() { return id; }
    public String getOrderCode() { return orderCode; }
    public void setOrderCode(String orderCode) { this.orderCode = orderCode; }
    public UserAccount getCustomer() { return customer; }
    public void setCustomer(UserAccount customer) { this.customer = customer; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }
    public BigDecimal getSubtotalAmount() { return subtotalAmount; }
    public void setSubtotalAmount(BigDecimal subtotalAmount) { this.subtotalAmount = subtotalAmount; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; }
    public String getCouponCode() { return couponCode; }
    public void setCouponCode(String couponCode) { this.couponCode = couponCode; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public String getGatewayOrderId() { return gatewayOrderId; }
    public void setGatewayOrderId(String gatewayOrderId) { this.gatewayOrderId = gatewayOrderId; }
    public String getAssignedDeliveryEmail() { return assignedDeliveryEmail; }
    public void setAssignedDeliveryEmail(String assignedDeliveryEmail) { this.assignedDeliveryEmail = assignedDeliveryEmail; }
    public String getGatewayPaymentId() { return gatewayPaymentId; }
    public void setGatewayPaymentId(String gatewayPaymentId) { this.gatewayPaymentId = gatewayPaymentId; }
    public Double getDeliveryLatitude() { return deliveryLatitude; }
    public void setDeliveryLatitude(Double deliveryLatitude) { this.deliveryLatitude = deliveryLatitude; }
    public Double getDeliveryLongitude() { return deliveryLongitude; }
    public void setDeliveryLongitude(Double deliveryLongitude) { this.deliveryLongitude = deliveryLongitude; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<OrderLine> getItems() { return items; }
}