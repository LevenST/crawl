package com.example.scrape.crawler;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "scheduled_urls")
public class CrawlPolicy {

    private final int maxArticles;
    private final int maxDepth;
    private final boolean useMaxArticles;
    private final boolean useMaxDepth;
    private final boolean firstCrawl;

    private Integer totalArticlesFound = 0;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String url;

    /**
     * Base domain (e.g. "bbc.co.uk") used to restrict a crawl to the domain it started on.
     * If null, the crawler will derive it from the start URL at runtime.
     */
    @Column(name = "allowed_domain", length = 255)
    private String allowedDomain;

    /**
     * JSON representation of {@link com.example.scrape.crawler.ParsingConfig}.
     */
    @Column(name = "parsing_config", columnDefinition = "TEXT")
    private String parsingConfig;

    @Column(name = "next_crawl")
    private LocalDateTime nextCrawl;


    @Column(name = "articles_found_last_crawl")
    private Integer articlesFoundLastCrawl = 0;

    @Column(name = "base_interval_hours")
    private Integer baseIntervalHours = 24; // Default 24 hours

    @Column(name = "current_interval_hours")
    private Integer currentIntervalHours = 24;




    // Constructors
    public CrawlPolicy() {
        // Default values for builder pattern compatibility
        this.maxArticles = 10;
        this.maxDepth = 2;
        this.useMaxArticles = true;
        this.useMaxDepth = true;
        this.firstCrawl = false;
    }

    public CrawlPolicy(String url) {
        this();
        this.url = url;
        this.nextCrawl = LocalDateTime.now();
    }

    private CrawlPolicy(Builder builder) {
        this.maxArticles = builder.maxArticles;
        this.maxDepth = builder.maxDepth;
        this.useMaxArticles = builder.useMaxArticles;
        this.useMaxDepth = builder.useMaxDepth;
        this.firstCrawl = builder.firstCrawl;

        // Initialize scheduled URL fields if provided
        this.url = builder.url;
        this.allowedDomain = builder.allowedDomain;
        this.parsingConfig = builder.parsingConfig;
        this.baseIntervalHours = builder.baseIntervalHours;
        this.currentIntervalHours = builder.currentIntervalHours;
        this.nextCrawl = builder.nextCrawl != null ? builder.nextCrawl : LocalDateTime.now();
        this.articlesFoundLastCrawl = 0;
        this.totalArticlesFound = 0;
    }

    // Original CrawlPolicy getters
    public int getMaxArticles() {
        return maxArticles;
    }

    public int getMaxDepth() {
        return maxDepth;
    }

    public boolean shouldUseMaxArticles() {
        return useMaxArticles;
    }

    public boolean shouldUseMaxDepth() {
        return useMaxDepth;
    }
    
    public boolean isFirstCrawl() {
        return firstCrawl;
    }

    // Migrated ScheduledUrl getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getAllowedDomain() { return allowedDomain; }
    public void setAllowedDomain(String allowedDomain) { this.allowedDomain = allowedDomain; }

    public String getParsingConfig() { return parsingConfig; }
    public void setParsingConfig(String parsingConfig) { this.parsingConfig = parsingConfig; }



    public LocalDateTime getNextCrawl() { return nextCrawl; }
    public void setNextCrawl(LocalDateTime nextCrawl) { this.nextCrawl = nextCrawl; }



    public Integer getArticlesFoundLastCrawl() { return articlesFoundLastCrawl; }
    public void setArticlesFoundLastCrawl(Integer articlesFoundLastCrawl) {
        this.articlesFoundLastCrawl = articlesFoundLastCrawl;
    }

    public Integer getTotalArticlesFound() { return totalArticlesFound; }
    public void setTotalArticlesFound(Integer totalArticlesFound) {
        this.totalArticlesFound = totalArticlesFound;
    }

    public Integer getBaseIntervalHours() { return baseIntervalHours; }
    public void setBaseIntervalHours(Integer baseIntervalHours) {
        this.baseIntervalHours = baseIntervalHours;
    }

    public Integer getCurrentIntervalHours() { return currentIntervalHours; }
    public void setCurrentIntervalHours(Integer currentIntervalHours) {
        this.currentIntervalHours = currentIntervalHours;
    }


    public static class Builder {
        private int maxArticles = 10;
        private int maxDepth = 2;
        private boolean useMaxArticles = true;
        private boolean useMaxDepth = true;
        private boolean firstCrawl = false;

        // Scheduling fields
        private String url;
        private String allowedDomain;
        private String parsingConfig;
        private Integer baseIntervalHours = 24;
        private Integer currentIntervalHours = 24;
        private Integer maxCrawls = Integer.MAX_VALUE;
        private LocalDateTime nextCrawl;

        public Builder() {}

        public Builder maxArticles(int maxArticles) {
            this.maxArticles = maxArticles;
            this.useMaxArticles = true;
            this.useMaxDepth = false;
            return this;
        }

        public Builder maxDepth(int maxDepth) {
            this.maxDepth = maxDepth;
            this.useMaxArticles = false;
            this.useMaxDepth = true;
            return this;
        }

        public Builder both(int maxArticles, int maxDepth) {
            this.maxArticles = maxArticles;
            this.maxDepth = maxDepth;
            this.useMaxArticles = true;
            this.useMaxDepth = true;
            return this;
        }
        
        public Builder firstCrawl(boolean firstCrawl) {
            this.firstCrawl = firstCrawl;
            return this;
        }

        // Scheduling builder methods
        public Builder url(String url) {
            this.url = url;
            return this;
        }

        public Builder allowedDomain(String allowedDomain) {
            this.allowedDomain = allowedDomain;
            return this;
        }

        public Builder parsingConfig(String parsingConfig) {
            this.parsingConfig = parsingConfig;
            return this;
        }

        public Builder baseIntervalHours(Integer baseIntervalHours) {
            this.baseIntervalHours = baseIntervalHours;
            this.currentIntervalHours = baseIntervalHours;
            return this;
        }




        public Builder nextCrawl(LocalDateTime nextCrawl) {
            this.nextCrawl = nextCrawl;
            return this;
        }

        public CrawlPolicy build() {
            return new CrawlPolicy(this);
        }
    }
} 