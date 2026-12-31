package com.foodiehub.security;

import com.foodiehub.model.CustomerOrder;
import com.foodiehub.repository.CustomerOrderRepository;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import java.security.Principal;
import java.util.Collection;

@Component
public class OrderSubscriptionAuthorizationInterceptor implements ChannelInterceptor {
    private final JwtUtil jwt;
    private final FoodieUserDetailsService users;
    private final CustomerOrderRepository orders;

    public OrderSubscriptionAuthorizationInterceptor(JwtUtil jwt, FoodieUserDetailsService users,
                                                       CustomerOrderRepository orders) {
        this.jwt = jwt; this.users = users; this.orders = orders;
    }

    @Override public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) return message;
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            String header = accessor.getFirstNativeHeader("Authorization");
            if (header == null || !header.startsWith("Bearer ") || !jwt.valid(header.substring(7))) {
                throw new AccessDeniedException("A valid bearer token is required for live order updates.");
            }
            UserDetails details = users.loadUserByUsername(jwt.email(header.substring(7)));
            Authentication authentication = new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities());
            accessor.setUser(authentication);
        }
        if (StompCommand.SEND.equals(accessor.getCommand())) {
            throw new AccessDeniedException("Clients cannot publish server-owned order events.");
        }
        if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            Principal principal = accessor.getUser();
            String destination = accessor.getDestination();
            if (principal == null || destination == null || !destination.startsWith("/topic/orders/")) {
                throw new AccessDeniedException("Not authorized to subscribe to this destination.");
            }
            String orderCode = destination.substring("/topic/orders/".length());
            if (orderCode.isEmpty() || orderCode.contains("/")) throw new AccessDeniedException("Invalid order subscription.");
            CustomerOrder order = orders.findWithCustomerByOrderCode(orderCode)
                .orElseThrow(() -> new AccessDeniedException("Order not found."));
            Authentication authentication = (Authentication) principal;
            Collection<?> authorities = authentication.getAuthorities();
            boolean staff = authorities.stream().anyMatch(a -> {
                String role = String.valueOf(a);
                return "ROLE_ADMIN".equals(role) || "ROLE_RESTAURANT".equals(role);
            });
            boolean customer = order.getCustomer().getEmail().equalsIgnoreCase(principal.getName());
            boolean assignedDelivery = order.getAssignedDeliveryEmail() != null &&
                order.getAssignedDeliveryEmail().equalsIgnoreCase(principal.getName());
            if (!staff && !customer && !assignedDelivery) {
                throw new AccessDeniedException("You are not allowed to view this order.");
            }
        }
        return message;
    }
}