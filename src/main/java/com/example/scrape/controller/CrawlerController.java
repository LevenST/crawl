package com.example.scrape.controller;

import com.example.scrape.Article;
import com.example.scrape.crawler.CrawlPolicy;
import com.example.scrape.scheduler.CrawlerScheduler;
import com.example.scrape.service.DynamicSchedulingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/crawler")
public class CrawlerController {

    @Autowired
    private CrawlerScheduler crawlerScheduler;

    @Autowired
    private DynamicSchedulingService dynamicSchedulingService;

    @PostMapping("/crawl")
    public ResponseEntity<List<Article>> manualCrawl(@RequestBody CrawlRequest request) throws IOException {
        CrawlPolicy.Builder policyBuilder = new CrawlPolicy.Builder();
        
        if (request.getMaxArticles() != null && request.getMaxDepth() != null) {
            policyBuilder.both(request.getMaxArticles(), request.getMaxDepth());
        } else if (request.getMaxArticles() != null) {
            policyBuilder.maxArticles(request.getMaxArticles());
        } else if (request.getMaxDepth() != null) {
            policyBuilder.maxDepth(request.getMaxDepth());
        }
        
        // Set first crawl flag if provided
        if (request.isFirstCrawl() != null) {
            policyBuilder.firstCrawl(request.isFirstCrawl());
        }

        if (request.getAllowedDomain() != null) {
            policyBuilder.allowedDomain(request.getAllowedDomain());
        }
        if (request.getParsingConfig() != null) {
            policyBuilder.parsingConfig(request.getParsingConfig());
        }
        
        CrawlPolicy policy = policyBuilder.build();
        
        List<Article> articles = crawlerScheduler.runManualCrawl(request.getStartUrl(), policy);
        return ResponseEntity.ok(articles);
    }

    /**
     * Persist (upsert) a CrawlPolicy for scheduled crawling.
     * This is where you can save per-domain jsoup parsing configuration.
     */
    @PostMapping("/policy")
    public ResponseEntity<CrawlPolicy> upsertPolicy(@RequestBody PolicyRequest request) {
        CrawlPolicy saved = dynamicSchedulingService.addOrUpdateUrl(
                request.getUrl(),
                request.getBaseIntervalHours(),
                request.getMaxCrawls(),
                request.getAllowedDomain(),
                request.getParsingConfig()
        );
        return ResponseEntity.ok(saved);
    }

    @GetMapping("/policies")
    public ResponseEntity<List<CrawlPolicy>> listPolicies() {
        return ResponseEntity.ok(dynamicSchedulingService.getAllActiveUrls());
    }

    public static class CrawlRequest {
        private String startUrl;
        private Integer maxArticles;
        private Integer maxDepth;
        private Boolean firstCrawl;
        private String allowedDomain;
        private String parsingConfig;

        public String getStartUrl() {
            return startUrl;
        }

        public void setStartUrl(String startUrl) {
            this.startUrl = startUrl;
        }

        public Integer getMaxArticles() {
            return maxArticles;
        }

        public void setMaxArticles(Integer maxArticles) {
            this.maxArticles = maxArticles;
        }

        public Integer getMaxDepth() {
            return maxDepth;
        }

        public void setMaxDepth(Integer maxDepth) {
            this.maxDepth = maxDepth;
        }

        public Boolean isFirstCrawl() {
            return firstCrawl;
        }

        public void setFirstCrawl(Boolean firstCrawl) {
            this.firstCrawl = firstCrawl;
        }

        public String getAllowedDomain() {
            return allowedDomain;
        }

        public void setAllowedDomain(String allowedDomain) {
            this.allowedDomain = allowedDomain;
        }

        public String getParsingConfig() {
            return parsingConfig;
        }

        public void setParsingConfig(String parsingConfig) {
            this.parsingConfig = parsingConfig;
        }
    }

    public static class PolicyRequest {
        private String url;
        private Integer baseIntervalHours;
        private Integer maxCrawls;
        private String allowedDomain;
        private String parsingConfig;

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public Integer getBaseIntervalHours() {
            return baseIntervalHours;
        }

        public void setBaseIntervalHours(Integer baseIntervalHours) {
            this.baseIntervalHours = baseIntervalHours;
        }

        public Integer getMaxCrawls() {
            return maxCrawls;
        }

        public void setMaxCrawls(Integer maxCrawls) {
            this.maxCrawls = maxCrawls;
        }

        public String getAllowedDomain() {
            return allowedDomain;
        }

        public void setAllowedDomain(String allowedDomain) {
            this.allowedDomain = allowedDomain;
        }

        public String getParsingConfig() {
            return parsingConfig;
        }

        public void setParsingConfig(String parsingConfig) {
            this.parsingConfig = parsingConfig;
        }
    }
} 