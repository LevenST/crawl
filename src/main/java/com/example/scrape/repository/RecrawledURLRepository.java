package com.example.scrape.repository;

import com.example.scrape.crawler.RecrawledURL;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RecrawledURLRepository extends JpaRepository<RecrawledURL, Long> {
    
    Optional<RecrawledURL> findByUrl(String url);
    
    @Query("SELECT r FROM RecrawledURL r WHERE r.isActive = true AND r.lastCrawled IS NULL OR r.lastCrawled < :cutoffTime")
    List<RecrawledURL> findUrlsReadyForCrawl(LocalDateTime cutoffTime);
    
    @Query("SELECT r FROM RecrawledURL r WHERE r.isActive = true")
    List<RecrawledURL> findActiveUrls();
    
    @Query("SELECT r FROM RecrawledURL r WHERE r.consecutiveZeroArticles >= :threshold")
    List<RecrawledURL> findUrlsWithConsecutiveZeroArticles(int threshold);
} 