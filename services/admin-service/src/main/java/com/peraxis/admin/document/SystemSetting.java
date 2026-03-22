package com.peraxis.admin.document;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.Map;

/**
 * Flexible key-value system settings stored in MongoDB.
 * Allows admins to change platform configuration without redeployment.
 */
@Document(collection = "system_settings")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SystemSetting {

    @Id
    private String id;

    @Indexed(unique = true)
    private String settingKey;       // e.g. "maintenance_mode", "free_shipping_threshold"

    private String settingValue;     // stored as string, parsed by client
    private String valueType;        // BOOLEAN | NUMBER | STRING | JSON
    private String description;
    private String category;         // GENERAL | SHIPPING | PAYMENT | EMAIL | FEATURE_FLAGS
    private boolean isPublic;        // if true, exposed to frontend

    private String updatedBy;
    @LastModifiedDate
    private Instant updatedAt;
    private Instant createdAt;
}
