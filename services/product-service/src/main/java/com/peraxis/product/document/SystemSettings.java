package com.peraxis.product.document;

import lombok.*;
import org.springframework.data.annotation.*;
import org.springframework.data.mongodb.core.index.*;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

/**
 * MongoDB document for platform-wide admin-configurable settings.
 * Collection: "system_settings"
 *
 * Design notes:
 *  - Each document is a named config bag keyed by `key` (e.g. "site_config").
 *  - The flexible Map<String, Object> value field means no schema changes
 *    are needed when adding new settings — just add a key to the map.
 *  - Documents are cached in Redis with a short TTL (e.g. 5 minutes) to avoid
 *    hitting MongoDB on every request that needs settings.
 *
 * Example documents:
 *
 *   { key: "site_config",
 *     value: { siteName: "Peraxis", maintenanceMode: false, currency: "INR" } }
 *
 *   { key: "shipping_config",
 *     value: { freeShippingThreshold: 499, expressShippingCost: 99, ... } }
 *
 *   { key: "razorpay_config",
 *     value: { enabled: true, testMode: false } }
 */
@Document(collection = "system_settings")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SystemSettings {

    @Id
    private String id;

    @Indexed(unique = true)
    private String key;

    /**
     * Config bag — values can be primitive, nested maps, or lists.
     * Deserialized at the service layer into typed config POJOs.
     */
    private Map<String, Object> value;

    /** Admin user ID (PostgreSQL UUID) who last modified this config. */
    private String updatedBy;

    @LastModifiedDate
    private Instant updatedAt;
}
