package com.example.urlshortener.repository;

import com.example.urlshortener.model.Url;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface UrlRepository extends JpaRepository<Url, Long> {
    Optional<Url> findByShortUrl(String shortUrl);

    boolean existsByShortUrl(String shortUrl);

    /** Atomic in the database, so concurrent clicks are never lost. */
    @Modifying
    @Query("update Url u set u.clickCount = u.clickCount + 1 where u.shortUrl = :code")
    void incrementClicks(@Param("code") String code);
}
