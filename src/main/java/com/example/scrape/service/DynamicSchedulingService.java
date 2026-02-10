package com.example.scrape.service;

import com.example.scrape.crawler.CrawlPolicy;
import com.example.scrape.repository.CrawlPolicyRepository;
import com.example.scrape.util.UrlDomainUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class DynamicSchedulingService {

    @Autowired
    private CrawlPolicyRepository crawlPolicyRepository;

    @Value("${crawler.scheduling.decay-factor:1.5}")
    private double decayFactor;

    @Value("${crawler.scheduling.max-interval-hours:168}") // 1 week max
    private int maxIntervalHours;

    @Value("${crawler.scheduling.min-interval-hours:1}")
    private int minIntervalHours;

    @Value("${crawler.scheduling.activity-threshold:5}")
    private int activityThreshold; // Articles needed to consider URL "active"

    /**
     * Adds a new URL or updates an existing one with new scheduling parameters
     *
     * @param url The URL to schedule
     * @param baseIntervalHours How often to crawl (in hours)
     * @param maxCrawls Maximum number of crawls before deactivation
     * @return The created or updated CrawlPolicy
     */
    public CrawlPolicy addOrUpdateUrl(String url, Integer baseIntervalHours, Integer maxCrawls) {
        return addOrUpdateUrl(url, baseIntervalHours, maxCrawls, null, null);
    }

    /**
     * Adds/updates a URL scheduling policy and persists domain-specific parsing configuration.
     *
     * @param allowedDomain Base domain restriction (e.g. "bbc.co.uk"). If null/blank, derived from {@code url}.
     * @param parsingConfig JSON string representing {@code ParsingConfig}. If null, keeps existing value.
     */
    public CrawlPolicy addOrUpdateUrl(
            String url,
            Integer baseIntervalHours,
            Integer maxCrawls,
            String allowedDomain,
            String parsingConfig
    ) {
        Optional<CrawlPolicy> existing = crawlPolicyRepository.findByUrl(url);
        String derivedAllowedDomain = allowedDomain;
        if (derivedAllowedDomain == null || derivedAllowedDomain.isBlank()) {
            derivedAllowedDomain = UrlDomainUtils.baseDomainFromUrl(url).orElse(null);
        }

        if (existing.isPresent()) {
            CrawlPolicy crawlPolicy = existing.get();

            Integer intervalToUse = baseIntervalHours != null ? baseIntervalHours : crawlPolicy.getBaseIntervalHours();
            if (intervalToUse == null) intervalToUse = 24;

            crawlPolicy.setBaseIntervalHours(intervalToUse);
            // Reset current interval to base interval when updating
            crawlPolicy.setCurrentIntervalHours(intervalToUse);

            if ((crawlPolicy.getAllowedDomain() == null || crawlPolicy.getAllowedDomain().isBlank())
                    && derivedAllowedDomain != null && !derivedAllowedDomain.isBlank()) {
                crawlPolicy.setAllowedDomain(derivedAllowedDomain);
            } else if (allowedDomain != null && !allowedDomain.isBlank()) {
                // explicit update
                crawlPolicy.setAllowedDomain(UrlDomainUtils.normalizeHostToBaseDomain(allowedDomain));
            }

            if (parsingConfig != null) {
                crawlPolicy.setParsingConfig(parsingConfig);
            }

            return crawlPolicyRepository.save(crawlPolicy);
        } else {
            Integer intervalToUse = baseIntervalHours != null ? baseIntervalHours : 24;
            CrawlPolicy newPolicy = new CrawlPolicy.Builder()
                    .url(url)
                    .allowedDomain(derivedAllowedDomain)
                    .parsingConfig(parsingConfig)
                    .baseIntervalHours(intervalToUse)
                    .nextCrawl(LocalDateTime.now())
                    .build();

            return crawlPolicyRepository.save(newPolicy);
        }
    }

    public List<CrawlPolicy> getUrlsReadyForCrawling() {
        return crawlPolicyRepository.findUrlsReadyForCrawling(LocalDateTime.now());
    }

    public void updateAfterCrawl(String url, int articlesFound) {
        Optional<CrawlPolicy> optionalPolicy = crawlPolicyRepository.findByUrl(url);
        if (optionalPolicy.isPresent()) {
            CrawlPolicy crawlPolicy = optionalPolicy.get();
            
            // Update crawl statistics
            crawlPolicy.setArticlesFoundLastCrawl(articlesFound);
            crawlPolicy.setTotalArticlesFound(crawlPolicy.getTotalArticlesFound() + articlesFound);

            // Calculate and set next crawl interval
            int nextInterval = calculateNextInterval(crawlPolicy, articlesFound);
            crawlPolicy.setCurrentIntervalHours(nextInterval);
            crawlPolicy.setNextCrawl(LocalDateTime.now().plusHours(nextInterval));

            crawlPolicyRepository.save(crawlPolicy);
        }
    }

    /**
     * Dynamic interval calculation based on article discovery patterns
     */
    private int calculateNextInterval(CrawlPolicy crawlPolicy, int articlesFound) {
        int baseInterval = crawlPolicy.getBaseIntervalHours();
        int currentInterval = crawlPolicy.getCurrentIntervalHours();

        if (articlesFound > 0) {
            // Found articles - increase frequency (reduce interval)
            int newInterval = Math.max(baseInterval / 2, 1); // At least 1 hour
            System.out.println("Found " + articlesFound + " articles, reducing interval from " +
                    currentInterval + "h to " + newInterval + "h");
            return newInterval;
        } else {
            // No articles found - decrease frequency (increase interval)
            int newInterval = Math.min(currentInterval * 2, baseInterval * 4); // Max 4x base interval
            System.out.println("No articles found, increasing interval from " +
                    currentInterval + "h to " + newInterval + "h");
            return newInterval;
        }
    }

    public List<CrawlPolicy> getAllActiveUrls() {
        return crawlPolicyRepository.findActiveUrls();
    }

    public void deactivateUrl(String url) {
        Optional<CrawlPolicy> optionalPolicy = crawlPolicyRepository.findByUrl(url);
        if (optionalPolicy.isPresent()) {
            CrawlPolicy crawlPolicy = optionalPolicy.get();
            crawlPolicyRepository.save(crawlPolicy);
        }
    }

    public void activateUrl(String url) {
        Optional<CrawlPolicy> optionalPolicy = crawlPolicyRepository.findByUrl(url);
        if (optionalPolicy.isPresent()) {
            CrawlPolicy crawlPolicy = optionalPolicy.get();
            crawlPolicy.setNextCrawl(LocalDateTime.now()); // Schedule for immediate crawl
            crawlPolicyRepository.save(crawlPolicy);
        }
    }
}
