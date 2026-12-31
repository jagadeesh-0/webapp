package com.foodiehub.controller;

import com.foodiehub.model.CustomerOrder;
import com.foodiehub.repository.CustomerOrderRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/payments/razorpay")
public class PaymentController {
    private final CustomerOrderRepository orders;
    @Value("${RAZORPAY_KEY_ID:}") private String keyId;
    @Value("${RAZORPAY_KEY_SECRET:}") private String keySecret;
    @Value("${RAZORPAY_WEBHOOK_SECRET:}") private String webhookSecret;

    public PaymentController(CustomerOrderRepository orders) { this.orders = orders; }

    @PostMapping("/order")
    @Transactional
    public Map<String, Object> createGatewayOrder(@Valid @RequestBody PaymentOrderRequest request, java.security.Principal principal) {
        requireCredentials();
        CustomerOrder order = orders.findByOrderCodeAndCustomerEmail(request.orderCode, principal.getName())
            .orElseThrow(() -> new NoSuchElementException("Order not found"));
        if ("PAID".equals(order.getPaymentStatus())) throw new IllegalStateException("Order is already paid");
        long amountPaise = order.getTotalAmount().movePointRight(2).longValueExact();
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("amount", amountPaise); payload.put("currency", "INR"); payload.put("receipt", order.getOrderCode());
        HttpHeaders headers = new HttpHeaders();
        headers.setBasicAuth(keyId, keySecret);
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> response = new RestTemplate().exchange("https://api.razorpay.com/v1/orders",
            HttpMethod.POST, new HttpEntity<Map<String, Object>>(payload, headers), Map.class);
        String gatewayOrderId = String.valueOf(response.getBody().get("id"));
        order.setGatewayOrderId(gatewayOrderId);
        orders.save(order);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("keyId", keyId); result.put("razorpayOrderId", gatewayOrderId);
        result.put("amount", amountPaise); result.put("currency", "INR"); result.put("orderCode", order.getOrderCode());
        return result;
    }

    @PostMapping("/verify")
    @Transactional
    public Map<String, Object> verify(@Valid @RequestBody VerifyPaymentRequest request, java.security.Principal principal) {
        requireCredentials();
        CustomerOrder order = orders.findByOrderCodeAndCustomerEmail(request.orderCode, principal.getName())
            .orElseThrow(() -> new NoSuchElementException("Order not found"));
        if (order.getGatewayOrderId() == null || !order.getGatewayOrderId().equals(request.razorpayOrderId)) {
            throw new IllegalArgumentException("Payment order does not match this FoodieHub order");
        }
        String expected = hmacSha256(request.razorpayOrderId + "|" + request.razorpayPaymentId, keySecret);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                                   request.razorpaySignature.getBytes(StandardCharsets.UTF_8))) {
            throw new org.springframework.security.access.AccessDeniedException("Payment signature verification failed");
        }
        HttpHeaders paymentHeaders = new HttpHeaders();
        paymentHeaders.setBasicAuth(keyId, keySecret);
        ResponseEntity<Map> paymentResponse = new RestTemplate().exchange(
            "https://api.razorpay.com/v1/payments/" + request.razorpayPaymentId,
            HttpMethod.GET, new HttpEntity<Void>(paymentHeaders), Map.class);
        Map paymentDetails = paymentResponse.getBody();
        if (paymentDetails == null ||
            !request.razorpayOrderId.equals(String.valueOf(paymentDetails.get("order_id"))) ||
            !"captured".equals(String.valueOf(paymentDetails.get("status"))) ||
            new BigDecimal(String.valueOf(paymentDetails.get("amount"))).compareTo(order.getTotalAmount().movePointRight(2)) != 0) {
            throw new IllegalArgumentException("Payment is not captured or its amount/order does not match.");
        }
        order.setGatewayPaymentId(request.razorpayPaymentId);
        order.setPaymentStatus("PAID");
        orders.save(order);
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("verified", true); result.put("orderCode", order.getOrderCode()); result.put("paymentStatus", order.getPaymentStatus());
        return result;
    }

    @PostMapping("/webhook")
    @Transactional
    public ResponseEntity<Map<String, String>> webhook(@RequestHeader(value="X-Razorpay-Signature", required=false) String signature,
                                                        @RequestBody String body) {
        if (webhookSecret == null || webhookSecret.trim().isEmpty() || signature == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error("Webhook is not configured"));
        }
        String expected = hmacSha256(body, webhookSecret);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error("Invalid webhook signature"));
        }
        try {
            JsonNode root = new ObjectMapper().readTree(body);
            String event = root.path("event").asText();
            if ("payment.captured".equals(event)) {
                JsonNode payment = root.path("payload").path("payment").path("entity");
                String gatewayOrderId = payment.path("order_id").asText();
                String paymentId = payment.path("id").asText();
                if (!gatewayOrderId.isEmpty()) {
                    orders.findByGatewayOrderId(gatewayOrderId).ifPresent(order -> {
                        long capturedAmount = payment.path("amount").asLong(-1L);
                        long expectedAmount = order.getTotalAmount().movePointRight(2).longValue();
                        if (capturedAmount == expectedAmount) {
                            order.setPaymentStatus("PAID");
                            order.setGatewayPaymentId(paymentId);
                            orders.save(order);
                        }
                    });
                }
            }
            return ResponseEntity.ok(ok("Webhook processed"));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(error("Invalid webhook payload"));
        }
    }

    private void requireCredentials() {
        if (keyId == null || keyId.trim().isEmpty() || keySecret == null || keySecret.trim().isEmpty())
            throw new IllegalStateException("Razorpay is not configured. Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET.");
    }
    private String hmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] bytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder out = new StringBuilder();
            for (byte b : bytes) out.append(String.format("%02x", b));
            return out.toString();
        } catch (Exception ex) { throw new IllegalStateException("Unable to verify payment signature", ex); }
    }
    private Map<String, String> error(String value) { Map<String,String> m=new HashMap<String,String>();m.put("error",value);return m; }
    private Map<String, String> ok(String value) { Map<String,String> m=new HashMap<String,String>();m.put("message",value);return m; }
    public static class PaymentOrderRequest { @NotBlank public String orderCode; }
    public static class VerifyPaymentRequest {
        @NotBlank public String orderCode;
        @NotBlank public String razorpayOrderId;
        @NotBlank public String razorpayPaymentId;
        @NotBlank public String razorpaySignature;
    }
}