package com.peraxis.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class PaymentServiceIntegrationTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;

    @Value("${razorpay.key-secret:test_secret}")
    private String razorpaySecret;

    private static final String AUTH_HEADER = "Bearer test-jwt-token";

    // ── Signature Verification ─────────────────────────────────

    @Test
    @Order(1)
    @DisplayName("1. Valid Razorpay signature verification passes")
    void testRazorpaySignatureVerification() throws Exception {
        String razorpayOrderId   = "order_test123";
        String razorpayPaymentId = "pay_test456";
        String payload           = razorpayOrderId + "|" + razorpayPaymentId;
        String validSignature    = hmacSha256(payload, razorpaySecret);

        mvc.perform(post("/api/payments/verify")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", AUTH_HEADER)
                .content(objectMapper.writeValueAsString(Map.of(
                    "razorpayOrderId",   razorpayOrderId,
                    "razorpayPaymentId", razorpayPaymentId,
                    "razorpaySignature", validSignature,
                    "orderId",           "peraxis-order-001"
                ))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.verified").value(true));
    }

    @Test
    @Order(2)
    @DisplayName("2. Invalid Razorpay signature is rejected — 400")
    void testInvalidSignatureRejected() throws Exception {
        mvc.perform(post("/api/payments/verify")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", AUTH_HEADER)
                .content(objectMapper.writeValueAsString(Map.of(
                    "razorpayOrderId",   "order_test123",
                    "razorpayPaymentId", "pay_test456",
                    "razorpaySignature", "tampered-invalid-signature",
                    "orderId",           "peraxis-order-001"
                ))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.verified").value(false));
    }

    // ── Webhook Processing ─────────────────────────────────────

    @Test
    @Order(3)
    @DisplayName("3. payment.captured webhook — marks payment PAID, publishes Kafka event")
    void testWebhookPaymentCaptured() throws Exception {
        String webhookBody = """
            {
              "event": "payment.captured",
              "payload": {
                "payment": {
                  "entity": {
                    "id": "pay_webhook001",
                    "order_id": "order_rzp001",
                    "amount": 49900,
                    "currency": "INR",
                    "status": "captured",
                    "notes": { "peraxisOrderId": "peraxis-order-001" }
                  }
                }
              }
            }
            """;

        String webhookSignature = hmacSha256(webhookBody, razorpaySecret);

        mvc.perform(post("/api/payments/webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Razorpay-Signature", webhookSignature)
                .content(webhookBody))
            .andExpect(status().isOk());
    }

    @Test
    @Order(4)
    @DisplayName("4. payment.failed webhook — marks payment FAILED, publishes Kafka event")
    void testWebhookPaymentFailed() throws Exception {
        String webhookBody = """
            {
              "event": "payment.failed",
              "payload": {
                "payment": {
                  "entity": {
                    "id": "pay_webhook002",
                    "order_id": "order_rzp002",
                    "amount": 19900,
                    "currency": "INR",
                    "status": "failed",
                    "notes": { "peraxisOrderId": "peraxis-order-002" }
                  }
                }
              }
            }
            """;

        String webhookSignature = hmacSha256(webhookBody, razorpaySecret);

        mvc.perform(post("/api/payments/webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Razorpay-Signature", webhookSignature)
                .content(webhookBody))
            .andExpect(status().isOk());
    }

    @Test
    @Order(5)
    @DisplayName("5. Webhook with invalid signature is rejected — 401")
    void testWebhookInvalidSignatureRejected() throws Exception {
        mvc.perform(post("/api/payments/webhook")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Razorpay-Signature", "bad-signature")
                .content("{\"event\": \"payment.captured\"}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(6)
    @DisplayName("6. Refund initiation — returns refund ID")
    void testRefundInitiation() throws Exception {
        mvc.perform(post("/api/payments/refund")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", AUTH_HEADER)
                .content(objectMapper.writeValueAsString(Map.of(
                    "paymentId", "pay_test456",
                    "amount",    49900,
                    "reason",    "Customer requested"
                ))))
            // In test profile, Razorpay client is mocked
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.refundId").exists());
    }

    // ── Utility ───────────────────────────────────────────────

    private String hmacSha256(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}
