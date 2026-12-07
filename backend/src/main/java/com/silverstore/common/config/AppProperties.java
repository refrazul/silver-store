package com.silverstore.common.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Store store,
        Security security,
        Bootstrap bootstrap,
        Media media,
        Orders orders,
        RateLimit rateLimit,
        String siteUrl) {

    public record Store(String defaultSlug, String defaultName, String defaultWhatsapp) {}

    public record Security(
            String jwtSecret,
            Duration tokenTtl,
            String cookieName,
            boolean cookieSecure,
            int maxFailedLogins,
            Duration lockDuration) {}

    public record Bootstrap(String ownerUsername, String ownerEmail, String ownerPassword, String ownerFullName) {}

    public record Media(String provider, String localDir, String publicBaseUrl, long maxSizeBytes, S3 s3) {
        public record S3(String bucket, String region) {}
    }

    public record Orders(int pendingExpirationHours) {}

    public record RateLimit(int loginPerMinute, int publicOrdersPerMinute) {}
}
