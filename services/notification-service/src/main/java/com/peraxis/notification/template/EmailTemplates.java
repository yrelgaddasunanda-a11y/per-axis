package com.peraxis.notification.template;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Per-axis branded HTML email templates.
 * All templates use inline CSS for maximum email client compatibility.
 */
@Component
public class EmailTemplates {

    private static final String BRAND_COLOR     = "#4F46E5"; // indigo-600
    private static final String BRAND_DARK      = "#1e1b4b";
    private static final String SUCCESS_COLOR   = "#10b981";
    private static final String WARNING_COLOR   = "#f59e0b";
    private static final String DANGER_COLOR    = "#ef4444";
    private static final String BG_COLOR        = "#f8fafc";
    private static final String CARD_BG         = "#ffffff";
    private static final String TEXT_COLOR      = "#1e293b";
    private static final String MUTED_COLOR     = "#64748b";
    private static final String FONT_FAMILY     = "Inter,-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif";

    // ─────────────────────────────────────────────────────────────────────────
    // SHARED WRAPPERS
    // ─────────────────────────────────────────────────────────────────────────

    private String wrap(String content) {
        return """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>Per-axis</title>
            </head>
            <body style="margin:0;padding:0;background-color:%s;font-family:%s;">
              <table width="100%%" cellpadding="0" cellspacing="0">
                <tr><td align="center" style="padding:40px 20px;">
                  <table width="600" cellpadding="0" cellspacing="0" style="max-width:600px;width:100%%;">
                    <!-- HEADER -->
                    <tr>
                      <td style="background:linear-gradient(135deg,%s 0%%,%s 100%%);
                                 border-radius:12px 12px 0 0;padding:32px 40px;text-align:center;">
                        <h1 style="margin:0;color:#ffffff;font-size:28px;font-weight:800;
                                   letter-spacing:-0.5px;">Per‑axis</h1>
                        <p style="margin:4px 0 0;color:rgba(255,255,255,0.8);font-size:13px;">
                          Premium Shopping Experience
                        </p>
                      </td>
                    </tr>
                    <!-- BODY -->
                    <tr>
                      <td style="background:%s;padding:40px;border-radius:0 0 12px 12px;
                                 box-shadow:0 4px 24px rgba(0,0,0,0.08);">
                        %s
                      </td>
                    </tr>
                    <!-- FOOTER -->
                    <tr>
                      <td style="padding:24px 0;text-align:center;">
                        <p style="margin:0;color:%s;font-size:12px;line-height:1.6;">
                          Per-axis · Trusted Shopping Platform<br>
                          Questions? <a href="mailto:support@peraxis.vaddinaveenkumar.dev"
                                        style="color:%s;text-decoration:none;">support@peraxis.vaddinaveenkumar.dev</a><br>
                          <span style="color:#94a3b8;">You received this email because you have an account at Per-axis.</span>
                        </p>
                      </td>
                    </tr>
                  </table>
                </td></tr>
              </table>
            </body>
            </html>
            """.formatted(BG_COLOR, FONT_FAMILY, BRAND_COLOR, BRAND_DARK, CARD_BG,
                          content, MUTED_COLOR, BRAND_COLOR);
    }

    private String button(String href, String label, String color) {
        return """
            <table cellpadding="0" cellspacing="0" style="margin:28px auto;">
              <tr>
                <td style="background:%s;border-radius:8px;">
                  <a href="%s" style="display:inline-block;padding:14px 36px;
                                      color:#ffffff;font-size:15px;font-weight:700;
                                      text-decoration:none;letter-spacing:0.2px;">%s</a>
                </td>
              </tr>
            </table>
            """.formatted(color, href, label);
    }

    private String h2(String text) {
        return "<h2 style=\"margin:0 0 8px;color:%s;font-size:22px;font-weight:700;\">%s</h2>"
            .formatted(TEXT_COLOR, text);
    }

    private String p(String text) {
        return "<p style=\"margin:12px 0;color:%s;font-size:15px;line-height:1.7;\">%s</p>"
            .formatted(TEXT_COLOR, text);
    }

    private String muted(String text) {
        return "<p style=\"margin:8px 0;color:%s;font-size:13px;line-height:1.6;\">%s</p>"
            .formatted(MUTED_COLOR, text);
    }

    private String divider() {
        return "<hr style=\"border:none;border-top:1px solid #e2e8f0;margin:24px 0;\">";
    }

    private String alert(String text, String color) {
        return """
            <div style="background:%s15;border-left:4px solid %s;padding:14px 18px;
                        border-radius:0 8px 8px 0;margin:20px 0;">
              <p style="margin:0;color:%s;font-size:14px;font-weight:600;">%s</p>
            </div>
            """.formatted(color, color, color, text);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // a) EMAIL VERIFICATION
    // ─────────────────────────────────────────────────────────────────────────

    public String emailVerification(String firstName, String verifyUrl) {
        String body = h2("Verify your email address") +
            p("Hi <strong>%s</strong>,".formatted(firstName)) +
            p("Thanks for signing up with Per-axis! Please verify your email address to activate your account and start shopping.") +
            button(verifyUrl, "✓  Verify Email Address", BRAND_COLOR) +
            alert("⏰  This link expires in <strong>24 hours</strong>. If you didn't create an account, you can safely ignore this email.", WARNING_COLOR) +
            divider() +
            muted("If the button doesn't work, paste this link into your browser:<br><a href=\"%s\" style=\"color:%s;word-break:break-all;\">%s</a>".formatted(verifyUrl, BRAND_COLOR, verifyUrl));
        return wrap(body);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // b) WELCOME EMAIL
    // ─────────────────────────────────────────────────────────────────────────

    public String welcomeEmail(String firstName, String shopUrl) {
        String features = """
            <table width="100%%" cellpadding="0" cellspacing="0" style="margin:24px 0;">
              <tr>
                %s%s%s
              </tr>
            </table>
            """.formatted(
                featureCard("🛍️", "Browse Products", "Thousands of premium products across all categories"),
                featureCard("⚡", "Fast Delivery", "Get your orders delivered in 2-5 business days"),
                featureCard("↩️", "Easy Returns", "30-day hassle-free return policy on all items")
        );

        String body = h2("Welcome to Per-axis, %s! 🎉".formatted(firstName)) +
            p("Your account is ready. Explore thousands of premium products and enjoy a seamless shopping experience.") +
            features +
            button(shopUrl, "Start Shopping →", BRAND_COLOR) +
            divider() +
            muted("Questions? Our support team is always here to help at <a href=\"mailto:support@peraxis.vaddinaveenkumar.dev\" style=\"color:%s;\">support@peraxis.vaddinaveenkumar.dev</a>".formatted(BRAND_COLOR));
        return wrap(body);
    }

    private String featureCard(String icon, String title, String desc) {
        return """
            <td width="33%%" style="padding:12px;text-align:center;vertical-align:top;">
              <div style="background:#f1f5f9;border-radius:12px;padding:20px 16px;">
                <div style="font-size:28px;margin-bottom:8px;">%s</div>
                <p style="margin:0 0 6px;font-weight:700;color:%s;font-size:13px;">%s</p>
                <p style="margin:0;color:%s;font-size:12px;line-height:1.5;">%s</p>
              </div>
            </td>
            """.formatted(icon, TEXT_COLOR, title, MUTED_COLOR, desc);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // c) ORDER CONFIRMATION
    // ─────────────────────────────────────────────────────────────────────────

    public String orderConfirmation(String orderNumber, String orderDate,
                                   List<Map<String, Object>> items,
                                   BigDecimal subtotal, BigDecimal discount,
                                   BigDecimal tax, BigDecimal shipping, BigDecimal total,
                                   String shippingAddress, String trackOrderUrl) {
        StringBuilder rows = new StringBuilder();
        for (Map<String, Object> item : items) {
            rows.append("""
                <tr>
                  <td style="padding:12px 8px;border-bottom:1px solid #e2e8f0;
                              color:%s;font-size:14px;">%s
                    %s
                  </td>
                  <td style="padding:12px 8px;border-bottom:1px solid #e2e8f0;
                              color:%s;font-size:14px;text-align:center;">%s</td>
                  <td style="padding:12px 8px;border-bottom:1px solid #e2e8f0;
                              color:%s;font-size:14px;text-align:right;font-weight:600;">₹%s</td>
                </tr>
                """.formatted(
                    TEXT_COLOR, item.get("name"),
                    item.getOrDefault("variantName", "").toString().isBlank() ? ""
                        : "<br><span style=\"color:%s;font-size:12px;\">%s</span>".formatted(MUTED_COLOR, item.get("variantName")),
                    MUTED_COLOR, item.get("quantity"),
                    TEXT_COLOR, item.get("totalPrice")
            ));
        }

        String itemsTable = """
            <table width="100%%" cellpadding="0" cellspacing="0"
                   style="border:1px solid #e2e8f0;border-radius:8px;overflow:hidden;margin:20px 0;">
              <thead>
                <tr style="background:#f8fafc;">
                  <th style="padding:12px 8px;text-align:left;color:%s;font-size:12px;
                              text-transform:uppercase;letter-spacing:0.5px;">Product</th>
                  <th style="padding:12px 8px;text-align:center;color:%s;font-size:12px;
                              text-transform:uppercase;letter-spacing:0.5px;">Qty</th>
                  <th style="padding:12px 8px;text-align:right;color:%s;font-size:12px;
                              text-transform:uppercase;letter-spacing:0.5px;">Price</th>
                </tr>
              </thead>
              <tbody>%s</tbody>
            </table>
            """.formatted(MUTED_COLOR, MUTED_COLOR, MUTED_COLOR, rows);

        String totalsTable = """
            <table width="100%%" cellpadding="0" cellspacing="0" style="margin:16px 0;">
              %s%s%s%s
              <tr style="background:%s;border-radius:8px;">
                <td style="padding:14px;color:#ffffff;font-size:16px;font-weight:700;">Total</td>
                <td style="padding:14px;color:#ffffff;font-size:16px;font-weight:700;text-align:right;">₹%s</td>
              </tr>
            </table>
            """.formatted(
                totalRow("Subtotal", "₹" + subtotal, false),
                discount.compareTo(BigDecimal.ZERO) > 0 ? totalRow("Discount", "-₹" + discount, false) : "",
                totalRow("Tax (GST 18%)", "₹" + tax, false),
                totalRow("Shipping", shipping.compareTo(BigDecimal.ZERO) == 0 ? "Free" : "₹" + shipping, false),
                BRAND_COLOR, total
        );

        String body = h2("Order Confirmed! 🎉") +
            p("Hi there,") +
            p("Thank you for your order. Here's your order summary:") +
            """
            <div style="background:%s;border-radius:8px;padding:16px 20px;display:flex;
                        justify-content:space-between;margin:16px 0;">
              <div><p style="margin:0 0 4px;color:%s;font-size:12px;text-transform:uppercase;letter-spacing:0.5px;">Order Number</p>
                   <p style="margin:0;color:%s;font-size:16px;font-weight:700;">%s</p></div>
              <div><p style="margin:0 0 4px;color:%s;font-size:12px;text-transform:uppercase;letter-spacing:0.5px;">Order Date</p>
                   <p style="margin:0;color:%s;font-size:14px;">%s</p></div>
            </div>
            """.formatted(BG_COLOR, MUTED_COLOR, TEXT_COLOR, orderNumber,
                          MUTED_COLOR, TEXT_COLOR, orderDate) +
            itemsTable + totalsTable +
            """
            <div style="background:%s;border-radius:8px;padding:16px 20px;margin:16px 0;">
              <p style="margin:0 0 6px;color:%s;font-size:12px;text-transform:uppercase;letter-spacing:0.5px;">📦 Shipping Address</p>
              <p style="margin:0;color:%s;font-size:14px;line-height:1.6;">%s</p>
            </div>
            """.formatted(BG_COLOR, MUTED_COLOR, TEXT_COLOR, shippingAddress) +
            button(trackOrderUrl, "Track Your Order →", SUCCESS_COLOR);
        return wrap(body);
    }

    private String totalRow(String label, String value, boolean bold) {
        String fontWeight = bold ? "font-weight:700;" : "";
        return """
            <tr>
              <td style="padding:8px 4px;color:%s;font-size:14px;%s">%s</td>
              <td style="padding:8px 4px;color:%s;font-size:14px;text-align:right;%s">%s</td>
            </tr>
            """.formatted(TEXT_COLOR, fontWeight, label, TEXT_COLOR, fontWeight, value);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // d) ORDER STATUS UPDATE
    // ─────────────────────────────────────────────────────────────────────────

    public String orderStatusUpdate(String orderNumber, String newStatus,
                                   String trackingNumber, String carrier, String viewOrderUrl) {
        Map<String, String[]> statusInfo = Map.of(
            "CONFIRMED",        new String[]{"✅", "Order Confirmed", "Your order has been confirmed and is being prepared.", SUCCESS_COLOR},
            "PROCESSING",       new String[]{"⚙️", "Order Processing", "Your order is now being processed and packed.", BRAND_COLOR},
            "SHIPPED",          new String[]{"🚚", "Order Shipped!", "Your package is on the way.", BRAND_COLOR},
            "OUT_FOR_DELIVERY", new String[]{"🛵", "Out for Delivery!", "Your order is out for delivery today.", WARNING_COLOR},
            "DELIVERED",        new String[]{"🎉", "Order Delivered!", "Your order has been delivered successfully.", SUCCESS_COLOR},
            "CANCELLED",        new String[]{"❌", "Order Cancelled", "Your order has been cancelled.", DANGER_COLOR}
        );
        String[] info = statusInfo.getOrDefault(newStatus,
            new String[]{"📦", "Status Updated", "Your order status has been updated to " + newStatus + ".", BRAND_COLOR});

        String trackingBlock = "";
        if (trackingNumber != null && !trackingNumber.isBlank()) {
            trackingBlock = """
                <div style="background:%s15;border:1px solid %s30;border-radius:8px;
                            padding:16px 20px;margin:16px 0;">
                  <p style="margin:0 0 4px;color:%s;font-size:12px;text-transform:uppercase;
                             letter-spacing:0.5px;">Tracking Information</p>
                  <p style="margin:0;color:%s;font-size:14px;">
                    Carrier: <strong>%s</strong> · Tracking #: <strong>%s</strong>
                  </p>
                </div>
                """.formatted(info[3], info[3], MUTED_COLOR, TEXT_COLOR,
                              carrier != null ? carrier : "Standard", trackingNumber);
        }

        String body = """
            <div style="text-align:center;margin-bottom:24px;">
              <div style="font-size:48px;margin-bottom:12px;">%s</div>
              <h2 style="margin:0;color:%s;font-size:24px;font-weight:800;">%s</h2>
            </div>
            """.formatted(info[0], info[3], info[1]) +
            p(info[2]) +
            """
            <div style="background:%s;border-radius:8px;padding:14px 18px;margin:16px 0;">
              <p style="margin:0;color:%s;font-size:14px;">
                Order Number: <strong style="color:%s;">%s</strong>
              </p>
            </div>
            """.formatted(BG_COLOR, MUTED_COLOR, TEXT_COLOR, orderNumber) +
            trackingBlock +
            button(viewOrderUrl, "View Order →", BRAND_COLOR);
        return wrap(body);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // e) PAYMENT SUCCESS
    // ─────────────────────────────────────────────────────────────────────────

    public String paymentSuccess(String orderNumber, BigDecimal amount,
                                String paymentMethod, String transactionId, String viewOrderUrl) {
        String body = """
            <div style="text-align:center;margin-bottom:28px;">
              <div style="width:72px;height:72px;background:%s;border-radius:50%%;
                          display:inline-flex;align-items:center;justify-content:center;
                          font-size:32px;margin-bottom:16px;">✅</div>
              <h2 style="margin:0;color:%s;font-size:24px;font-weight:800;">Payment Successful!</h2>
            </div>
            """.formatted(SUCCESS_COLOR + "20", SUCCESS_COLOR) +
            p("Your payment of <strong style=\"color:%s;font-size:18px;\">₹%s</strong> has been received successfully.".formatted(SUCCESS_COLOR, amount)) +
            """
            <table width="100%%" cellpadding="0" cellspacing="0"
                   style="background:%s;border-radius:8px;margin:20px 0;">
              %s%s%s
            </table>
            """.formatted(BG_COLOR,
                detailRow("Order Number",    orderNumber),
                detailRow("Payment Method",  paymentMethod),
                detailRow("Transaction ID",  transactionId)) +
            button(viewOrderUrl, "View Order →", BRAND_COLOR);
        return wrap(body);
    }

    private String detailRow(String label, String value) {
        return """
            <tr>
              <td style="padding:12px 16px;border-bottom:1px solid #e2e8f0;
                         color:%s;font-size:13px;width:40%%;">%s</td>
              <td style="padding:12px 16px;border-bottom:1px solid #e2e8f0;
                         color:%s;font-size:13px;font-weight:600;">%s</td>
            </tr>
            """.formatted(MUTED_COLOR, label, TEXT_COLOR, value);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // f) PASSWORD RESET
    // ─────────────────────────────────────────────────────────────────────────

    public String passwordReset(String firstName, String resetUrl) {
        String body = h2("Reset Your Password") +
            p("Hi <strong>%s</strong>,".formatted(firstName)) +
            p("We received a request to reset your Per-axis account password. Click the button below to create a new password:") +
            button(resetUrl, "🔐  Reset My Password", BRAND_COLOR) +
            alert("⏰  This link expires in <strong>1 hour</strong> for your security.", WARNING_COLOR) +
            divider() +
            alert("🔒  If you didn't request a password reset, please ignore this email. Your password will remain unchanged. If you're concerned about your account security, contact us immediately.", DANGER_COLOR) +
            divider() +
            muted("If the button doesn't work, paste this link: <a href=\"%s\" style=\"color:%s;word-break:break-all;\">%s</a>".formatted(resetUrl, BRAND_COLOR, resetUrl));
        return wrap(body);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // g) CART ABANDONMENT
    // ─────────────────────────────────────────────────────────────────────────

    public String cartAbandonment(String firstName, List<Map<String, Object>> cartItems,
                                  BigDecimal cartTotal, String checkoutUrl) {
        StringBuilder itemRows = new StringBuilder();
        for (Map<String, Object> item : cartItems) {
            itemRows.append("""
                <tr>
                  <td style="padding:12px 8px;border-bottom:1px solid #e2e8f0;">
                    <p style="margin:0;color:%s;font-size:14px;font-weight:600;">%s</p>
                    %s
                  </td>
                  <td style="padding:12px 8px;border-bottom:1px solid #e2e8f0;
                              text-align:right;color:%s;font-size:14px;font-weight:700;">₹%s</td>
                </tr>
                """.formatted(
                    TEXT_COLOR, item.get("name"),
                    item.containsKey("variantName")
                        ? "<p style=\"margin:2px 0 0;color:%s;font-size:12px;\">%s</p>".formatted(MUTED_COLOR, item.get("variantName"))
                        : "",
                    TEXT_COLOR, item.get("price")
            ));
        }

        String body = """
            <div style="text-align:center;margin-bottom:24px;">
              <div style="font-size:48px;margin-bottom:8px;">🛒</div>
              <h2 style="margin:0;color:%s;font-size:22px;font-weight:800;">
                You left something behind, %s!
              </h2>
            </div>
            """.formatted(TEXT_COLOR, firstName) +
            p("You have items waiting in your cart. Don't let them slip away!") +
            """
            <table width="100%%" cellpadding="0" cellspacing="0"
                   style="border:1px solid #e2e8f0;border-radius:8px;overflow:hidden;margin:20px 0;">
              <tbody>%s</tbody>
              <tfoot>
                <tr style="background:%s;">
                  <td style="padding:14px;color:%s;font-size:15px;font-weight:700;">Cart Total</td>
                  <td style="padding:14px;color:%s;font-size:15px;font-weight:700;text-align:right;">₹%s</td>
                </tr>
              </tfoot>
            </table>
            """.formatted(itemRows, BG_COLOR, TEXT_COLOR, TEXT_COLOR, cartTotal) +
            """
            <div style="background:linear-gradient(135deg,%s15,#e0e7ff15);
                        border:1px solid %s30;border-radius:8px;padding:16px;
                        text-align:center;margin:16px 0;">
              <p style="margin:0;color:%s;font-size:14px;font-weight:600;">
                🎁 Complete your purchase today and enjoy free shipping on orders above ₹499!
              </p>
            </div>
            """.formatted(BRAND_COLOR, BRAND_COLOR, BRAND_COLOR) +
            button(checkoutUrl, "Complete Your Purchase →", BRAND_COLOR);
        return wrap(body);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // h) REVIEW REQUEST
    // ─────────────────────────────────────────────────────────────────────────

    public String reviewRequest(String firstName, String orderNumber,
                               List<Map<String, Object>> items, String reviewBaseUrl) {
        StringBuilder itemRows = new StringBuilder();
        for (Map<String, Object> item : items) {
            String productId = item.getOrDefault("productId", "").toString();
            itemRows.append("""
                <tr>
                  <td style="padding:16px 8px;border-bottom:1px solid #e2e8f0;">
                    <p style="margin:0 0 8px;color:%s;font-size:14px;font-weight:600;">%s</p>
                    <p style="margin:0;font-size:13px;color:%s;">Rate this product:</p>
                    <p style="margin:6px 0 0;font-size:22px;letter-spacing:4px;">
                      %s
                    </p>
                  </td>
                </tr>
                """.formatted(TEXT_COLOR, item.get("name"), MUTED_COLOR,
                    buildStarLinks(reviewBaseUrl, productId)
            ));
        }

        String body = """
            <div style="text-align:center;margin-bottom:24px;">
              <div style="font-size:48px;margin-bottom:8px;">⭐</div>
              <h2 style="margin:0;color:%s;font-size:22px;font-weight:800;">How was your order?</h2>
              <p style="margin:8px 0 0;color:%s;font-size:14px;">Order #%s</p>
            </div>
            """.formatted(TEXT_COLOR, MUTED_COLOR, orderNumber) +
            p("Hi <strong>%s</strong>, your recent order has been delivered. We'd love to hear what you thought!".formatted(firstName)) +
            """
            <table width="100%%" cellpadding="0" cellspacing="0"
                   style="border:1px solid #e2e8f0;border-radius:8px;overflow:hidden;margin:20px 0;">
              <tbody>%s</tbody>
            </table>
            """.formatted(itemRows) +
            muted("Your reviews help other shoppers make informed decisions. Thank you! 🙏");
        return wrap(body);
    }

    private String buildStarLinks(String baseUrl, String productId) {
        StringBuilder stars = new StringBuilder();
        String[] labels = {"😞", "😐", "🙂", "😊", "🤩"};
        for (int i = 1; i <= 5; i++) {
            stars.append("<a href=\"%s?productId=%s&rating=%d\" style=\"text-decoration:none;\">%s</a>"
                .formatted(baseUrl, productId, i, labels[i - 1]));
        }
        return stars.toString();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // NEW DEVICE ALERT
    // ─────────────────────────────────────────────────────────────────────────

    public String newDeviceAlert(String firstName, String device, String ip, String time,
                                 String securityUrl) {
        String body = alert("🔐  New sign-in detected on your Per-axis account", WARNING_COLOR) +
            p("Hi <strong>%s</strong>,".formatted(firstName)) +
            p("We noticed a new sign-in to your account from a device we don't recognize.") +
            """
            <table width="100%%" cellpadding="0" cellspacing="0"
                   style="background:%s;border-radius:8px;margin:20px 0;">
              %s%s%s
            </table>
            """.formatted(BG_COLOR,
                detailRow("Device",    device),
                detailRow("IP Address", ip),
                detailRow("Time",       time)) +
            alert("If this was you, no action is needed. If you didn't sign in, please secure your account immediately.", DANGER_COLOR) +
            button(securityUrl, "Secure My Account", DANGER_COLOR);
        return wrap(body);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // LOW STOCK ADMIN ALERT
    // ─────────────────────────────────────────────────────────────────────────

    public String lowStockAlert(String productName, String sku, int currentStock,
                                int threshold, String adminUrl) {
        String body = alert("⚠️  Low Stock Alert — Admin Notice", WARNING_COLOR) +
            h2("Low Stock: " + productName) +
            """
            <table width="100%%" cellpadding="0" cellspacing="0"
                   style="background:%s;border-radius:8px;margin:20px 0;">
              %s%s%s
            </table>
            """.formatted(BG_COLOR,
                detailRow("Product Name",   productName),
                detailRow("SKU",            sku),
                detailRow("Current Stock",  "<strong style=\"color:%s;\">%d units</strong>".formatted(DANGER_COLOR, currentStock))) +
            p("Stock has fallen below the threshold of <strong>%d units</strong>. Please restock soon.".formatted(threshold)) +
            button(adminUrl, "View in Admin →", WARNING_COLOR);
        return wrap(body);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // REFUND EMAIL
    // ─────────────────────────────────────────────────────────────────────────

    public String refundEmail(String firstName, String orderNumber, BigDecimal refundAmount,
                              String reason, String refundId) {
        String body = """
            <div style="text-align:center;margin-bottom:28px;">
              <div style="font-size:48px;margin-bottom:8px;">💸</div>
              <h2 style="margin:0;color:%s;font-size:22px;font-weight:800;">Refund Initiated</h2>
            </div>
            """.formatted(TEXT_COLOR) +
            p("Hi <strong>%s</strong>,".formatted(firstName)) +
            p("Your refund of <strong style=\"color:%s;font-size:16px;\">₹%s</strong> has been initiated.".formatted(SUCCESS_COLOR, refundAmount)) +
            """
            <table width="100%%" cellpadding="0" cellspacing="0"
                   style="background:%s;border-radius:8px;margin:20px 0;">
              %s%s%s
            </table>
            """.formatted(BG_COLOR,
                detailRow("Order Number",  orderNumber),
                detailRow("Refund ID",     refundId),
                detailRow("Reason",        reason != null ? reason : "As requested")) +
            alert("⏱️  Refunds typically appear in your account within <strong>5-7 business days</strong>, depending on your bank.", WARNING_COLOR);
        return wrap(body);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // SUPPORT TICKET
    // ─────────────────────────────────────────────────────────────────────────

    public String supportTicketCreated(String firstName, String ticketId,
                                       String subject, String viewTicketUrl) {
        String body = h2("Support Ticket Created") +
            p("Hi <strong>%s</strong>,".formatted(firstName)) +
            p("We've received your support request and our team will get back to you within <strong>24 hours</strong>.") +
            """
            <table width="100%%" cellpadding="0" cellspacing="0"
                   style="background:%s;border-radius:8px;margin:20px 0;">
              %s%s
            </table>
            """.formatted(BG_COLOR,
                detailRow("Ticket ID", "#" + ticketId),
                detailRow("Subject",   subject)) +
            button(viewTicketUrl, "View Ticket →", BRAND_COLOR);
        return wrap(body);
    }

    public String supportTicketReply(String firstName, String ticketId,
                                     String replyMessage, String viewTicketUrl) {
        String body = h2("New Reply on Your Support Ticket") +
            p("Hi <strong>%s</strong>, we've replied to your ticket <strong>#%s</strong>:".formatted(firstName, ticketId)) +
            """
            <div style="background:%s;border-left:4px solid %s;padding:16px 20px;
                        border-radius:0 8px 8px 0;margin:20px 0;">
              <p style="margin:0;color:%s;font-size:14px;line-height:1.7;">%s</p>
            </div>
            """.formatted(BG_COLOR, BRAND_COLOR, TEXT_COLOR, replyMessage) +
            button(viewTicketUrl, "View Full Conversation →", BRAND_COLOR);
        return wrap(body);
    }
}
