package com.example.urlshortener.dto;

import com.example.urlshortener.model.Url;
import java.time.Instant;

public record StatsResponse(String code, String originalUrl, int clickCount, Instant createdAt, Instant expiresAt) {
    public static StatsResponse from(Url u) {
        return new StatsResponse(u.getShortUrl(), u.getOriginalUrl(), u.getClickCount(), u.getCreatedAt(), u.getExpiresAt());
    }
}
