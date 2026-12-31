package com.foodiehub.controller;

import com.foodiehub.model.*;
import com.foodiehub.repository.*;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Min;
import javax.validation.constraints.Max;
import java.math.BigDecimal;
import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final CustomerOrderRepository orders;
    private final UserAccountRepository users;
    private final MenuItemRepository menu;
    private final SimpMessagingTemplate messaging;

    public OrderController(CustomerOrderRepository orders, UserAccountRepository users,
                           MenuItemRepository menu, SimpMessagingTemplate messaging) {
        this.orders = orders; this.users = users; this.menu = menu; this.messaging = messaging;
    }

    @PostMapping
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('CUSTOMER')")
    @Transactional
    public Map<String, Object> place(@Valid @RequestBody CreateOrderRequest request, Principal principal) {
        UserAccount customer = users.findByEmailIgnoreCase(principal.getName()).get();
        CustomerOrder order = new CustomerOrder();
        order.setOrderCode(UUID.randomUUID().toString());
        order.setCustomer(customer);
        order.setDeliveryAddress(request.deliveryAddress.trim());
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemRequest row : request.items) {
            MenuItem item = menu.findById(row.menuItemId).filter(MenuItem::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Menu item not found or unavailable: " + row.menuItemId));
            OrderLine line = new OrderLine();
            line.setMenuItem(item); line.setQuantity(row.quantity); line.setUnitPrice(item.getPrice());
            order.addItem(line);
            total = total.add(item.getPrice().multiply(BigDecimal.valueOf(row.quantity)));
        }
        BigDecimal discount = BigDecimal.ZERO;
        String coupon = request.couponCode == null ? "" : request.couponCode.trim().toUpperCase(Locale.ROOT);
        if ("SAVE10".equals(coupon)) {
            if (total.compareTo(new BigDecimal("299")) < 0) throw new IllegalArgumentException("SAVE10 requires a subtotal of at least ₹299");
            discount = total.multiply(new BigDecimal("0.10")).min(new BigDecimal("100")).setScale(2, java.math.RoundingMode.HALF_UP);
        } else if ("FOODIE50".equals(coupon)) {
            if (total.compareTo(new BigDecimal("499")) < 0) throw new IllegalArgumentException("FOODIE50 requires a subtotal of at least ₹499");
            discount = new BigDecimal("50");
        } else if ("WELCOME15".equals(coupon)) {
            if (total.compareTo(new BigDecimal("399")) < 0) throw new IllegalArgumentException("WELCOME15 requires a subtotal of at least ₹399");
            discount = total.multiply(new BigDecimal("0.15")).min(new BigDecimal("150")).setScale(2, java.math.RoundingMode.HALF_UP);
        } else if (!coupon.isEmpty()) {
            throw new IllegalArgumentException("Invalid coupon code");
        }
        order.setSubtotalAmount(total);
        order.setDiscountAmount(discount);
        order.setCouponCode(coupon.isEmpty() ? null : coupon);
        order.setTotalAmount(total.subtract(discount));
        CustomerOrder saved = orders.save(order);
        Map<String, Object> result = orderMap(saved);
        messaging.convertAndSend("/topic/orders/" + saved.getOrderCode(), event(saved));
        return result;
    }

    @GetMapping("/my")
    public List<Map<String, Object>> mine(Principal principal) {
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (CustomerOrder order : orders.findByCustomerEmailOrderByCreatedAtDesc(principal.getName())) result.add(orderMap(order));
        return result;
    }

    @GetMapping("/{orderCode}")
    public Map<String, Object> one(@PathVariable String orderCode, Principal principal) {
        CustomerOrder order = orders.findByOrderCodeAndCustomerEmail(orderCode, principal.getName())
            .orElseThrow(() -> new NoSuchElementException("Order not found"));
        return orderMap(order);
    }

    @PatchMapping("/{orderCode}/status")
    @PreAuthorize("hasAnyRole('ADMIN','RESTAURANT')")
    @Transactional
    public Map<String, Object> status(@PathVariable String orderCode, @RequestBody StatusRequest request) {
        CustomerOrder order = orders.findByOrderCode(orderCode).orElseThrow(() -> new NoSuchElementException("Order not found"));
        List<String> allowed = Arrays.asList("CONFIRMED", "PREPARING", "READY_FOR_PICKUP", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED");
        if (!allowed.contains(request.status)) throw new IllegalArgumentException("Unsupported order status");
        order.setStatus(request.status);
        orders.save(order);
        Map<String, Object> event = event(order);
        messaging.convertAndSend("/topic/orders/" + order.getOrderCode(), event);
        return event;
    }

    @PatchMapping("/{orderCode}/location")
    @PreAuthorize("hasAnyRole('ADMIN','DELIVERY')")
    @Transactional
    public Map<String, Object> location(@PathVariable String orderCode, @Valid @RequestBody LocationRequest request, Principal principal) {
        CustomerOrder order = orders.findByOrderCode(orderCode).orElseThrow(() -> new NoSuchElementException("Order not found"));
        if (order.getAssignedDeliveryEmail() == null ||
            !order.getAssignedDeliveryEmail().equalsIgnoreCase(principal.getName())) {
            throw new org.springframework.security.access.AccessDeniedException("This delivery account is not assigned to the order.");
        }
        order.setDeliveryLatitude(request.latitude); order.setDeliveryLongitude(request.longitude);
        orders.save(order);
        Map<String, Object> event = event(order);
        event.put("latitude", request.latitude); event.put("longitude", request.longitude);
        messaging.convertAndSend("/topic/orders/" + order.getOrderCode(), event);
        return event;
    }

    @PatchMapping("/{orderCode}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Map<String, Object> assign(@PathVariable String orderCode, @RequestBody AssignRequest request) {
        CustomerOrder order = orders.findByOrderCode(orderCode).orElseThrow(() -> new NoSuchElementException("Order not found"));
        UserAccount delivery = users.findByEmailIgnoreCase(request.deliveryEmail)
            .orElseThrow(() -> new NoSuchElementException("Delivery account not found"));
        if (!"ROLE_DELIVERY".equals(delivery.getRole())) throw new IllegalArgumentException("User is not a delivery partner");
        order.setAssignedDeliveryEmail(delivery.getEmail());
        orders.save(order);
        return event(order);
    }

    private Map<String, Object> event(CustomerOrder order) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("orderCode", order.getOrderCode()); result.put("status", order.getStatus());
        result.put("paymentStatus", order.getPaymentStatus()); result.put("createdAt", order.getCreatedAt());
        return result;
    }
    private Map<String, Object> orderMap(CustomerOrder order) {
        Map<String, Object> result = event(order);
        result.put("subtotalAmount", order.getSubtotalAmount()); result.put("discountAmount", order.getDiscountAmount());
        result.put("couponCode", order.getCouponCode()); result.put("totalAmount", order.getTotalAmount()); result.put("deliveryAddress", order.getDeliveryAddress());
        result.put("latitude", order.getDeliveryLatitude()); result.put("longitude", order.getDeliveryLongitude());
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        for (OrderLine line : order.getItems()) {
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("menuItemId", line.getMenuItem().getId()); row.put("name", line.getMenuItem().getName());
            row.put("quantity", line.getQuantity()); row.put("unitPrice", line.getUnitPrice()); rows.add(row);
        }
        result.put("items", rows);
        return result;
    }
    public static class CreateOrderRequest {
        @NotBlank public String deliveryAddress;
        public String couponCode;
        @NotNull @javax.validation.constraints.NotEmpty @javax.validation.Valid public List<OrderItemRequest> items;
    }
    public static class OrderItemRequest {
        @NotNull public Long menuItemId;
        @NotNull @Min(1) @Max(20) public Integer quantity;
    }
    public static class StatusRequest { public String status; }
    public static class LocationRequest {
        @NotNull @javax.validation.constraints.DecimalMin("-90.0") @javax.validation.constraints.DecimalMax("90.0") public Double latitude;
        @NotNull @javax.validation.constraints.DecimalMin("-180.0") @javax.validation.constraints.DecimalMax("180.0") public Double longitude;
    }
    public static class AssignRequest { @NotBlank public String deliveryEmail; }
}