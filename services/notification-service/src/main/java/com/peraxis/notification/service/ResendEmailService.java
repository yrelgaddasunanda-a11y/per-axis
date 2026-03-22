package com.peraxis.notification.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peraxis.notification.entity.EmailLog;
import com.peraxis.notification.entity.EmailLog.EmailStatus;
import com.peraxis.notification.repository.EmailLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Sends emails via the Resend HTTP API using OkHttp.
 * Implements exponential backoff retry (max 3 attempts).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ResendEmailService {

    private final EmailLogRepository emailLogRepository;
    private final ObjectMapper       objectMapper;

    @Value("${resend.api-key}")       private String apiKey;
    @Value("${resend.api-url}")       private String apiUrl;
    @Value("${resend.from-email}")    private String fromEmail;
    @Value("${resend.from-name}")     private String fromName;
    @Value("${resend.retry.max-attempts:3}") private int maxAttempts;
    @Value("${resend.retry.backoff-ms:1000}") private long backoffMs;

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build();

    // ─────────────────────────────────────────────────────

    /**
     * Send an HTML email via Resend, with exponential backoff retry.
     *
     * @param toEmail   recipient
     * @param subject   email subject
     * @param htmlBody  full HTML content
     * @param template  template name for logging (e.g. "VERIFICATION")
     * @param userId    optional user ID for logging
     */
    @Async
    public void sendEmail(String toEmail, String subject, String htmlBody,
                          String template, UUID userId) {
        EmailLog emailLog = EmailLog.builder()
            .userId(userId)
            .toEmail(toEmail)
            .subject(subject)
            .template(template)
            .status(EmailStatus.PENDING)
            .build();
        emailLog = emailLogRepository.save(emailLog);

        String resendMessageId = null;
        String errorMessage    = null;
        int    attempt         = 0;

        while (attempt < maxAttempts) {
            attempt++;
            try {
                String payload = objectMapper.writeValueAsString(Map.of(
                    "from",    fromName + " <" + fromEmail + ">",
                    "to",      new String[]{toEmail},
                    "subject", subject,
                    "html",    htmlBody
                ));

                Request request = new Request.Builder()
                    .url(apiUrl)
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type",  "application/json")
                    .post(RequestBody.create(payload, JSON))
                    .build();

                try (Response response = HTTP_CLIENT.newCall(request).execute()) {
                    String body = response.body() != null ? response.body().string() : "{}";
                    if (response.isSuccessful()) {
                        Map<?, ?> resJson = objectMapper.readValue(body, Map.class);
                        resendMessageId = (String) resJson.get("id");
                        log.info("Email sent via Resend [{}] → {} (template: {})", resendMessageId, toEmail, template);
                        break;
                    } else {
                        errorMessage = "HTTP " + response.code() + ": " + body;
                        log.warn("Resend API error (attempt {}/{}): {}", attempt, maxAttempts, errorMessage);
                    }
                }
            } catch (IOException e) {
                errorMessage = e.getMessage();
                log.warn("Email send failed (attempt {}/{}): {}", attempt, maxAttempts, e.getMessage());
            }

            if (attempt < maxAttempts) {
                sleep(backoffMs * (1L << (attempt - 1))); // exponential: 1s, 2s, 4s
            }
        }

        // Persist final log status
        emailLog.setStatus(resendMessageId != null ? EmailStatus.SENT : EmailStatus.FAILED);
        emailLog.setResendMessageId(resendMessageId);
        emailLog.setErrorMessage(errorMessage);
        emailLog.setRetryCount(attempt - 1);
        emailLogRepository.save(emailLog);
    }

    /** Convenience overload without userId */
    @Async
    public void sendEmail(String toEmail, String subject, String htmlBody, String template) {
        sendEmail(toEmail, subject, htmlBody, template, null);
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
