package com.example.urlshortener.dto;

public record ShortenResponse(String code, String shortUrl, String originalUrl, String deleteToken) {
}
