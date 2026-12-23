package com.example.urlshortener.service;

import com.example.urlshortener.model.Url;
import com.example.urlshortener.repository.UrlRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.URISyntaxException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class UrlService {
    // lowercase only: MySQL compares text case-insensitively by default
    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final Set<String> RESERVED = Set.of("api", "css", "js", "actuator", "error", "health");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UrlRepository repository;

    public UrlService(UrlRepository repository) {
        this.repository = repository;
    }

    // The unique constraint is the final guard if two requests race for one code.
    public Url shorten(String originalUrl, String alias, Instant expiresAt) {
        String target = validateUrl(originalUrl);
        if (expiresAt != null && !expiresAt.isAfter(Instant.now())) {
            throw error(HttpStatus.BAD_REQUEST, "Expiry must be in the future");
        }
        String code = alias == null || alias.isBlank() ? randomCode() : claimAlias(alias);
        return repository.saveAndFlush(new Url(target, code, expiresAt, UUID.randomUUID().toString()));
    }

    @Transactional
    public Url resolve(String code) {
        Url url = find(code);
        if (url.isExpired()) {
            throw error(HttpStatus.GONE, "This link has expired");
        }
        repository.incrementClicks(url.getShortUrl());
        return url;
    }

    public Url find(String code) {
        return repository.findByShortUrl(code.toLowerCase(Locale.ROOT))
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Short link not found"));
    }

    public void delete(String code, String token) {
        Url url = find(code);
        if (token == null || !token.equals(url.getDeleteToken())) {
            throw error(HttpStatus.FORBIDDEN, "Invalid delete token");
        }
        repository.delete(url);
    }

    private String claimAlias(String alias) {
        String code = alias.trim().toLowerCase(Locale.ROOT);
        if (!code.matches("[a-z0-9_-]{3,20}") || RESERVED.contains(code)) {
            throw error(HttpStatus.BAD_REQUEST, "Alias must be 3-20 letters, numbers, - or _ and not a reserved word");
        }
        if (repository.existsByShortUrl(code)) {
            throw error(HttpStatus.CONFLICT, "Alias is already taken");
        }
        return code;
    }

    private String randomCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(7);
            for (int i = 0; i < 7; i++) {
                sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
            }
            code = sb.toString();
        } while (repository.existsByShortUrl(code));
        return code;
    }

    private static String validateUrl(String value) {
        if (value != null && value.length() <= 2048) {
            try {
                URI uri = new URI(value.trim());
                String scheme = uri.getScheme();
                if (uri.getRawAuthority() != null
                        && ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                        && uri.toASCIIString().length() <= 2048) {
                    return uri.toASCIIString();
                }
            } catch (URISyntaxException ignored) {
                // falls through to the 400 below
            }
        }
        throw error(HttpStatus.BAD_REQUEST, "Enter a valid http or https URL (max 2048 characters)");
    }

    private static ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }
}
