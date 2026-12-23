package com.example.urlshortener.controller;

import com.example.urlshortener.dto.*;
import com.example.urlshortener.model.Url;
import com.example.urlshortener.service.UrlService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
public class UrlController {
    private final UrlService service;

    public UrlController(UrlService service) {
        this.service = service;
    }

    @PostMapping("/api/v1/urls/shorten")
    @ResponseStatus(HttpStatus.CREATED)
    public ShortenResponse shorten(@RequestBody ShortenRequest request) {
        Url url = service.shorten(request.originalUrl(), request.customAlias(), request.expiresAt());
        String base = ServletUriComponentsBuilder.fromCurrentContextPath().toUriString();
        return new ShortenResponse(url.getShortUrl(), base + "/" + url.getShortUrl(),
                url.getOriginalUrl(), url.getDeleteToken());
    }

    @GetMapping("/{code:[a-zA-Z0-9_-]{3,20}}")
    public ResponseEntity<Void> redirect(@PathVariable String code) {
        // 302, not 301: browsers cache 301s, which would break click counts and expiry
        return ResponseEntity.status(HttpStatus.FOUND)
                .location(URI.create(service.resolve(code).getOriginalUrl()))
                .build();
    }

    @GetMapping("/api/v1/urls/analytics/{code}")
    public StatsResponse stats(@PathVariable String code) {
        return StatsResponse.from(service.find(code));
    }

    @DeleteMapping("/api/v1/urls/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String code,
                       @RequestHeader(value = "X-Delete-Token", required = false) String token) {
        service.delete(code, token);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflict() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Alias is already taken");
    }
}
