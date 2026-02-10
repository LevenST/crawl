package com.example.scrape.scheduler;

import com.example.scrape.Article;
import com.example.scrape.crawler.CrawlPolicy;
import com.example.scrape.crawler.WebCrawler;
import com.example.scrape.service.DynamicSchedulingService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Component
public class CrawlerScheduler {

    @Autowired
    private WebCrawler webCrawler;

    @Autowired
    private DynamicSchedulingService dynamicSchedulingService;

    @PostConstruct
    public void startup() throws IOException {
        // Add initial URLs to the dynamic scheduler
        dynamicSchedulingService.addOrUpdateUrl("https://bbc.co.uk/news", 24, 100);
        dynamicSchedulingService.addOrUpdateUrl("http://example.com", 24, 100);

        // Run initial crawl
        CrawlPolicy policy = new CrawlPolicy.Builder()
                .maxArticles(10)
                .firstCrawl(true)
                .build();
        runManualCrawl("https://bbc.co.uk/news", policy);
    }

    /**
     * Process all URLs that are ready for scheduled crawling
     */
    @Scheduled(fixedDelay = 60000)
    public void processScheduledCrawls() {
        System.out.println("Processing scheduled crawls...");

        List<CrawlPolicy> urlsToProcess = dynamicSchedulingService.getUrlsReadyForCrawling();

        System.out.println("Found " + urlsToProcess.size() + " URLs ready for crawling");

        for (CrawlPolicy crawlPolicy : urlsToProcess) {
            try {
                // Create appropriate policy for this scheduled crawl
                CrawlPolicy policy = new CrawlPolicy.Builder()
                        .maxArticles(crawlPolicy.isFirstCrawl() ? 50 : 20)
                        .firstCrawl(crawlPolicy.isFirstCrawl())
                        .allowedDomain(crawlPolicy.getAllowedDomain())
                        .parsingConfig(crawlPolicy.getParsingConfig())
                        .build();

                List<Article> articles = webCrawler.crawl(crawlPolicy.getUrl(), policy);

                // Update the scheduling information
                dynamicSchedulingService.updateAfterCrawl(crawlPolicy.getUrl(), articles.size());

            } catch (IOException e) {
                System.err.println("Error crawling " + crawlPolicy.getUrl() + ": " + e.getMessage());
                dynamicSchedulingService.updateAfterCrawl(crawlPolicy.getUrl(), -1);
            }
        }
    }

    /**
     * Run a one-time crawl with custom policy (useful for testing)
     */
    public List<Article> runOneTimeCrawl(String startUrl, int maxArticles, int maxDepth) throws IOException {
        System.out.println("Starting one-time crawl for: " + startUrl);

        CrawlPolicy policy = new CrawlPolicy.Builder()
                .both(maxArticles, maxDepth)
                .firstCrawl(true)
                .build();

        List<Article> articles = webCrawler.crawl(startUrl, policy);
        System.out.println("One-time crawl completed. Found " + articles.size() + " articles.");

        return articles;
    }

    // Management methods
    public void addScheduledUrl(String url, Integer intervalHours, Integer maxCrawls) {
        dynamicSchedulingService.addOrUpdateUrl(url, intervalHours, maxCrawls);
        System.out.println("Added scheduled URL: " + url);
    }

    public void removeScheduledUrl(String url) {
        dynamicSchedulingService.deactivateUrl(url);
    }

    public List<CrawlPolicy> getScheduledUrls() {
        return dynamicSchedulingService.getAllActiveUrls();
    }

    /**
     * Manual crawl with custom policy
     */
    public List<Article> runManualCrawl(String startUrl, CrawlPolicy policy) throws IOException {
        return webCrawler.crawl(startUrl, policy);
    }
} 