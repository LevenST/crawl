package com.example.scrape.crawler;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "recrawled_urls")
public class RecrawledURL {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "url", unique = true, nullable = false)
    private String url;

    @Column(name = "crawl_count")
    private Integer crawlCount = 0;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "last_crawled")
    private LocalDateTime lastCrawled;

    @Column(name = "last_article_count")
    private Integer lastArticleCount = 0;

    @Column(name = "consecutive_zero_articles")
    private Integer consecutiveZeroArticles = 0;

    @Column(name = "consecutive_failures")
    private Integer consecutiveFailures = 0;

    @Column(name = "max_failures")
    private Integer maxFailures = 3;

    @Column(name = "base_interval_hours")
    private Integer baseIntervalHours = 24;

    @Column(name = "next_recrawl_time")
    private LocalDateTime nextRecrawlTime;

    @Column(name = "max_crawl_count")
    private Integer maxCrawlCount = 10; // Cut off after 10 crawls

    // Constructors
    public RecrawledURL() {}

    public RecrawledURL(String url) {
        this.url = url;
        this.lastCrawled = LocalDateTime.now();
        this.nextRecrawlTime = LocalDateTime.now().plusHours(baseIntervalHours);
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public Integer getCrawlCount() { return crawlCount; }
    public void setCrawlCount(Integer crawlCount) { this.crawlCount = crawlCount; }

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }

    public LocalDateTime getLastCrawled() { return lastCrawled; }
    public void setLastCrawled(LocalDateTime lastCrawled) { this.lastCrawled = lastCrawled; }

    public Integer getLastArticleCount() { return lastArticleCount; }
    public void setLastArticleCount(Integer lastArticleCount) { this.lastArticleCount = lastArticleCount; }

    public Integer getConsecutiveZeroArticles() { return consecutiveZeroArticles; }
    public void setConsecutiveZeroArticles(Integer consecutiveZeroArticles) { 
        this.consecutiveZeroArticles = consecutiveZeroArticles; 
    }

    public Integer getConsecutiveFailures() { return consecutiveFailures; }
    public void setConsecutiveFailures(Integer consecutiveFailures) { 
        this.consecutiveFailures = consecutiveFailures; 
    }

    public Integer getMaxFailures() { return maxFailures; }
    public void setMaxFailures(Integer maxFailures) { this.maxFailures = maxFailures; }

    public Integer getBaseIntervalHours() { return baseIntervalHours; }
    public void setBaseIntervalHours(Integer baseIntervalHours) { 
        this.baseIntervalHours = baseIntervalHours; 
    }

    public LocalDateTime getNextRecrawlTime() { return nextRecrawlTime; }
    public void setNextRecrawlTime(LocalDateTime nextRecrawlTime) { 
        this.nextRecrawlTime = nextRecrawlTime; 
    }

    public Integer getMaxCrawlCount() { return maxCrawlCount; }
    public void setMaxCrawlCount(Integer maxCrawlCount) { this.maxCrawlCount = maxCrawlCount; }

    // Business logic methods
    public void incrementCrawlCount() {
        this.crawlCount++;
        this.lastCrawled = LocalDateTime.now();
    }

    public void updateArticleCount(int articleCount) {
        if (articleCount == 0) {
            this.consecutiveZeroArticles++;
        } else {
            this.consecutiveZeroArticles = 0;
        }
        this.lastArticleCount = articleCount;
        
        // Reset failure count on successful crawl
        this.consecutiveFailures = 0;
    }

    public void recordFailure() {
        this.consecutiveFailures++;
        this.lastCrawled = LocalDateTime.now();
        
        // Deactivate if too many consecutive failures
        if (this.consecutiveFailures >= this.maxFailures) {
            this.isActive = false;
        }
    }

    public void applyExponentialDecay() {
        // Apply exponential increase each time we crawl
        int exponentialMultiplier = (int) Math.pow(2, this.crawlCount);
        int nextIntervalHours = Math.min(
            this.baseIntervalHours * exponentialMultiplier,
            this.baseIntervalHours * 32 // Cap at 32x base interval
        );
        
        this.nextRecrawlTime = LocalDateTime.now().plusHours(nextIntervalHours);
    }

    public LocalDateTime getNextCrawlTime() {
        if (this.nextRecrawlTime == null) {
            return LocalDateTime.now();
        }
        return this.nextRecrawlTime;
    }

    public boolean shouldCrawl() {
        if (!this.isActive) {
            return false;
        }
        
        // Check if we've exceeded max crawl count
        if (this.crawlCount >= this.maxCrawlCount) {
            this.isActive = false;
            return false;
        }

        // Check if it's time for the next crawl
        return LocalDateTime.now().isAfter(getNextCrawlTime());
    }

    public boolean shouldStopCrawling() {
        // Stop if we've had too many consecutive failures
        if (this.consecutiveFailures >= this.maxFailures) {
            this.isActive = false;
            return true;
        }
        
        // Stop if we've had too many consecutive zero article crawls
        if (this.consecutiveZeroArticles >= 5) {
            this.isActive = false;
            return true;
        }
        
        // Stop if we've exceeded max crawl count
        if (this.crawlCount >= this.maxCrawlCount) {
            this.isActive = false;
            return true;
        }
        
        return false;
    }
} 