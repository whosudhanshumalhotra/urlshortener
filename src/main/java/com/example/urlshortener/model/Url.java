package com.example.urlshortener.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "urls")
public class Url {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 2048)
    private String originalUrl;

    @Column(nullable = false, unique = true, length = 20)
    private String shortUrl;

    @Column(nullable = false)
    private int clickCount;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant expiresAt;

    @Column(length = 36)
    private String deleteToken;

    protected Url() {
    }

    public Url(String originalUrl, String shortUrl, Instant expiresAt, String deleteToken) {
        this.originalUrl = originalUrl;
        this.shortUrl = shortUrl;
        this.expiresAt = expiresAt;
        this.deleteToken = deleteToken;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public boolean isExpired() {
        return expiresAt != null && expiresAt.isBefore(Instant.now());
    }

    public String getOriginalUrl() { return originalUrl; }
    public String getShortUrl() { return shortUrl; }
    public int getClickCount() { return clickCount; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public String getDeleteToken() { return deleteToken; }
}
