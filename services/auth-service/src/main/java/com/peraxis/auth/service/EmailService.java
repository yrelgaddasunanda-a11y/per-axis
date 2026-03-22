package com.peraxis.auth.service;

import com.peraxis.auth.entity.EmailLog;
import com.peraxis.auth.entity.User;
import com.peraxis.auth.repository.EmailLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender  mailSender;
    private final EmailLogRepository emailLogRepository;

    @Value("${app.from-email}")   private String fromEmail;
    @Value("${app.from-name}")    private String fromName;
    @Value("${app.frontend-url}") private String frontendUrl;

    // ── Public entry points (all async) ──────────────────

    @Async
    public void sendVerificationEmail(User user, String token) {
        String link    = frontendUrl + "/verify-email?token=" + token;
        String subject = "Verify your Per-axis account";
        String html    = buildVerificationHtml(user.getFirstName(), link);
        send(user, subject, html, "EMAIL_VERIFICATION");
    }

    @Async
    public void sendWelcomeEmail(User user) {
        String subject = "Welcome to Per-axis, " + user.getFirstName() + "! 🎉";
        String html    = buildWelcomeHtml(user.getFirstName());
        send(user, subject, html, "WELCOME");
    }

    @Async
    public void sendPasswordResetEmail(User user, String token) {
        String link    = frontendUrl + "/reset-password?token=" + token;
        String subject = "Reset your Per-axis password";
        String html    = buildPasswordResetHtml(user.getFirstName(), link);
        send(user, subject, html, "PASSWORD_RESET");
    }

    @Async
    public void sendNewDeviceAlert(User user, String deviceInfo, String ip) {
        String subject = "New login detected on your Per-axis account";
        String html    = buildNewDeviceHtml(user.getFirstName(), deviceInfo, ip);
        send(user, subject, html, "SECURITY_ALERT");
    }

    // ── Private send helper ───────────────────────────────

    private void send(User user, String subject, String html, String templateName) {
        EmailLog emailLog = EmailLog.builder()
            .user(user)
            .recipientEmail(user.getEmail())
            .subject(subject)
            .templateName(templateName)
            .status(EmailLog.EmailStatus.SENT)
            .build();
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromEmail, fromName);
            helper.setTo(user.getEmail());
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);
            emailLog.setSentAt(Instant.now());
        } catch (Exception e) {
            emailLog.setStatus(EmailLog.EmailStatus.FAILED);
            emailLog.setErrorMessage(e.getMessage());
            log.error("Failed to send {} email to {}: {}", templateName, user.getEmail(), e.getMessage());
        } finally {
            emailLogRepository.save(emailLog);
        }
    }

    // ── HTML templates ────────────────────────────────────

    private String buildVerificationHtml(String name, String link) {
        return """
            <!DOCTYPE html>
            <html><head><meta charset="UTF-8">
            <style>
              body{font-family:'Segoe UI',sans-serif;background:#f4f4f5;margin:0;padding:0}
              .wrap{max-width:600px;margin:40px auto;background:#fff;border-radius:16px;overflow:hidden;box-shadow:0 4px 24px rgba(0,0,0,.08)}
              .header{background:linear-gradient(135deg,#6366f1,#8b5cf6);padding:40px;text-align:center}
              .header h1{color:#fff;margin:0;font-size:28px;letter-spacing:-0.5px}
              .body{padding:40px}
              .body p{color:#374151;font-size:16px;line-height:1.6;margin:0 0 16px}
              .btn{display:inline-block;background:linear-gradient(135deg,#6366f1,#8b5cf6);color:#fff!important;text-decoration:none;padding:14px 32px;border-radius:10px;font-size:16px;font-weight:600;margin:24px 0}
              .footer{text-align:center;padding:24px 40px;background:#f9fafb;color:#9ca3af;font-size:13px}
            </style></head>
            <body>
              <div class="wrap">
                <div class="header"><h1>Per-axis</h1></div>
                <div class="body">
                  <p>Hi %s,</p>
                  <p>Thanks for signing up! Please verify your email address to get started.</p>
                  <p>This link expires in <strong>24 hours</strong>.</p>
                  <div style="text-align:center">
                    <a href="%s" class="btn">Verify my email</a>
                  </div>
                  <p>If the button doesn't work, paste this link into your browser:<br>
                     <a href="%s" style="color:#6366f1;word-break:break-all">%s</a></p>
                  <p>If you didn't create an account, you can safely ignore this email.</p>
                </div>
                <div class="footer">© 2024 Per-axis · All rights reserved.</div>
              </div>
            </body></html>
            """.formatted(name, link, link, link);
    }

    private String buildWelcomeHtml(String name) {
        return """
            <!DOCTYPE html>
            <html><head><meta charset="UTF-8">
            <style>
              body{font-family:'Segoe UI',sans-serif;background:#f4f4f5;margin:0;padding:0}
              .wrap{max-width:600px;margin:40px auto;background:#fff;border-radius:16px;overflow:hidden;box-shadow:0 4px 24px rgba(0,0,0,.08)}
              .header{background:linear-gradient(135deg,#6366f1,#8b5cf6);padding:40px;text-align:center}
              .header h1{color:#fff;margin:0;font-size:28px}
              .body{padding:40px}
              .body p{color:#374151;font-size:16px;line-height:1.6;margin:0 0 16px}
              .feature{display:flex;align-items:center;gap:16px;background:#f9fafb;border-radius:10px;padding:16px;margin:12px 0}
              .feature-icon{font-size:28px}
              .feature-text{color:#374151;font-size:15px}
              .btn{display:inline-block;background:linear-gradient(135deg,#6366f1,#8b5cf6);color:#fff!important;text-decoration:none;padding:14px 32px;border-radius:10px;font-size:16px;font-weight:600;margin:24px 0}
              .footer{text-align:center;padding:24px 40px;background:#f9fafb;color:#9ca3af;font-size:13px}
            </style></head>
            <body>
              <div class="wrap">
                <div class="header"><h1>🎉 Welcome to Per-axis!</h1></div>
                <div class="body">
                  <p>Hi %s,</p>
                  <p>Your account is verified and ready to go. Here's what you can do:</p>
                  <div class="feature"><span class="feature-icon">🛍️</span>
                    <div class="feature-text"><strong>Shop thousands of products</strong><br>Browse curated collections and exclusive deals.</div></div>
                  <div class="feature"><span class="feature-icon">⚡</span>
                    <div class="feature-text"><strong>Express checkout</strong><br>Save addresses and pay lightning fast.</div></div>
                  <div class="feature"><span class="feature-icon">📦</span>
                    <div class="feature-text"><strong>Real-time order tracking</strong><br>Know exactly where your order is.</div></div>
                  <div style="text-align:center">
                    <a href="%s/shop" class="btn">Start shopping</a>
                  </div>
                </div>
                <div class="footer">© 2024 Per-axis · All rights reserved.</div>
              </div>
            </body></html>
            """.formatted(name, frontendUrl);
    }

    private String buildPasswordResetHtml(String name, String link) {
        return """
            <!DOCTYPE html>
            <html><head><meta charset="UTF-8">
            <style>
              body{font-family:'Segoe UI',sans-serif;background:#f4f4f5;margin:0;padding:0}
              .wrap{max-width:600px;margin:40px auto;background:#fff;border-radius:16px;overflow:hidden;box-shadow:0 4px 24px rgba(0,0,0,.08)}
              .header{background:linear-gradient(135deg,#ef4444,#f97316);padding:40px;text-align:center}
              .header h1{color:#fff;margin:0;font-size:28px}
              .body{padding:40px}
              .body p{color:#374151;font-size:16px;line-height:1.6;margin:0 0 16px}
              .warning{background:#fef3c7;border-left:4px solid #f59e0b;padding:14px 18px;border-radius:6px;margin:16px 0;color:#92400e;font-size:14px}
              .btn{display:inline-block;background:linear-gradient(135deg,#ef4444,#f97316);color:#fff!important;text-decoration:none;padding:14px 32px;border-radius:10px;font-size:16px;font-weight:600;margin:24px 0}
              .footer{text-align:center;padding:24px 40px;background:#f9fafb;color:#9ca3af;font-size:13px}
            </style></head>
            <body>
              <div class="wrap">
                <div class="header"><h1>🔐 Password Reset</h1></div>
                <div class="body">
                  <p>Hi %s,</p>
                  <p>We received a request to reset your password. Click the button below to set a new password.</p>
                  <div class="warning">⚠️ This link expires in <strong>1 hour</strong>. Do not share it with anyone.</div>
                  <div style="text-align:center">
                    <a href="%s" class="btn">Reset my password</a>
                  </div>
                  <p>If you didn't request this, your account may be at risk. Please <a href="%s/contact" style="color:#ef4444">contact support</a> immediately.</p>
                </div>
                <div class="footer">© 2024 Per-axis · All rights reserved.</div>
              </div>
            </body></html>
            """.formatted(name, link, frontendUrl);
    }

    private String buildNewDeviceHtml(String name, String deviceInfo, String ip) {
        return """
            <!DOCTYPE html>
            <html><head><meta charset="UTF-8">
            <style>
              body{font-family:'Segoe UI',sans-serif;background:#f4f4f5;margin:0;padding:0}
              .wrap{max-width:600px;margin:40px auto;background:#fff;border-radius:16px;overflow:hidden;box-shadow:0 4px 24px rgba(0,0,0,.08)}
              .header{background:linear-gradient(135deg,#0ea5e9,#6366f1);padding:40px;text-align:center}
              .header h1{color:#fff;margin:0;font-size:28px}
              .body{padding:40px}
              .body p{color:#374151;font-size:16px;line-height:1.6;margin:0 0 16px}
              .info-box{background:#f0f9ff;border:1px solid #bae6fd;border-radius:10px;padding:20px;margin:16px 0}
              .info-row{display:flex;justify-content:space-between;padding:8px 0;border-bottom:1px solid #e0f2fe;font-size:14px}
              .info-row span:first-child{color:#64748b}
              .info-row span:last-child{color:#0f172a;font-weight:600}
              .btn{display:inline-block;background:linear-gradient(135deg,#ef4444,#f97316);color:#fff!important;text-decoration:none;padding:14px 32px;border-radius:10px;font-size:16px;font-weight:600;margin:24px 0}
              .footer{text-align:center;padding:24px 40px;background:#f9fafb;color:#9ca3af;font-size:13px}
            </style></head>
            <body>
              <div class="wrap">
                <div class="header"><h1>🔒 New Login Detected</h1></div>
                <div class="body">
                  <p>Hi %s,</p>
                  <p>Your Per-axis account was just signed in from a new device or location.</p>
                  <div class="info-box">
                    <div class="info-row"><span>Device</span><span>%s</span></div>
                    <div class="info-row"><span>IP Address</span><span>%s</span></div>
                  </div>
                  <p>If this was you, no action is needed. If this wasn't you, secure your account immediately:</p>
                  <div style="text-align:center">
                    <a href="%s/account/security" class="btn">Wasn't me — Secure account</a>
                  </div>
                </div>
                <div class="footer">© 2024 Per-axis · All rights reserved.</div>
              </div>
            </body></html>
            """.formatted(name, deviceInfo, ip, frontendUrl);
    }
}
