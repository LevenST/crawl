package com.example.scrape.controller;

import com.example.scrape.Article;
import com.example.scrape.crawler.CrawlPolicy;
import com.example.scrape.scheduler.CrawlerScheduler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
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
        
        CrawlPolicy policy = policyBuilder.build();
        
        List<Article> articles = crawlerScheduler.runManualCrawl(request.getStartUrl(), policy);
        return ResponseEntity.ok(articles);
    }

    public static class CrawlRequest {
        private String startUrl;
        private Integer maxArticles;
        private Integer maxDepth;
        private Boolean firstCrawl;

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
    }
} 