package com.foodiehub.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.*;
import org.springframework.messaging.simp.config.ChannelRegistration;
import com.foodiehub.security.OrderSubscriptionAuthorizationInterceptor;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    private final OrderSubscriptionAuthorizationInterceptor authorizationInterceptor;
    public WebSocketConfig(OrderSubscriptionAuthorizationInterceptor authorizationInterceptor) { this.authorizationInterceptor = authorizationInterceptor; }
    @Override public void configureClientInboundChannel(ChannelRegistration registration) { registration.interceptors(authorizationInterceptor); }
    @org.springframework.beans.factory.annotation.Value("${foodiehub.cors.allowed-origins:http://localhost:8080}") private String allowedOrigins;
    @Override public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }
    @Override public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws").setAllowedOriginPatterns(allowedOrigins.split(",")).withSockJS();
    }
}