package com.peraxis.notification.service;

import com.peraxis.notification.template.EmailTemplates;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Sends broadcast emails to all users or specific segments.
 * Batches 100 emails per iteration with 1-second delay to avoid rate limiting.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminBroadcastService {

    private final ResendEmailService emailService;

    @Value("${app.broadcast.batch-size:100}") private int batchSize;
    @Value("${app.broadcast.delay-ms:1000}")  private long delayMs;

    /**
     * Send a broadcast email to a list of recipients.
     * Runs asynchronously, batching in groups of batchSize with delayMs pause.
     *
     * @param recipients  list of email addresses
     * @param subject     email subject
     * @param htmlBody    pre-built HTML content
     */
    @Async
    public void sendBroadcast(List<String> recipients, String subject, String htmlBody) {
        log.info("Starting broadcast: {} recipients, subject: {}", recipients.size(), subject);

        int total = 0;
        for (int i = 0; i < recipients.size(); i += batchSize) {
            List<String> batch = recipients.subList(i, Math.min(i + batchSize, recipients.size()));
            for (String email : batch) {
                emailService.sendEmail(email, subject, htmlBody, "BROADCAST");
                total++;
            }
            log.info("Broadcast batch {}/{} sent ({} emails)", i / batchSize + 1,
                (int) Math.ceil((double) recipients.size() / batchSize), total);
            if (i + batchSize < recipients.size()) {
                try { Thread.sleep(delayMs); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
        }
        log.info("Broadcast complete — {} emails queued", total);
    }
}
