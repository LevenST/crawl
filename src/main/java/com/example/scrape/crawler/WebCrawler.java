package com.example.scrape.crawler;

import com.example.scrape.Article;
import com.example.scrape.handler.RobotsTxtHandler;
import com.example.scrape.repository.ArticleRepository;
import com.example.scrape.repository.RecrawledURLRepository;
import com.example.scrape.service.ArticleClassifierService;
import com.example.scrape.service.ContentChangeDetectionService;
import com.example.scrape.service.RecrawlService;
import com.example.scrape.util.UrlDomainUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class WebCrawler {

    @Autowired
    private RobotsTxtHandler robotsTxtHandler;

    @Autowired
    private ArticleClassifierService articleClassifier;

    private Set<String> visitedUrls = new HashSet<>();
    private Set<String> discoveredUrls = new HashSet<>();
    private int currentDepth;
    private int articleCount;
    private List<Article> acceptedArticles = new ArrayList<>();
    private CrawlPolicy policy;
    private String allowedBaseDomain;
    private ParsingConfig parsingConfig;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Autowired
    private ContentChangeDetectionService contentChangeDetectionService;

    @Autowired
    private RecrawledURLRepository recrawledURLRepository;

    @Autowired
    private RecrawlService recrawlService;

    @Autowired
    private ArticleRepository articleRepository;

    public List<Article> crawl(String startUrl, CrawlPolicy policy) throws IOException {
        this.policy = policy;
        this.allowedBaseDomain = policy.getAllowedDomain();
        if (this.allowedBaseDomain == null || this.allowedBaseDomain.isBlank()) {
            this.allowedBaseDomain = UrlDomainUtils.baseDomainFromUrl(startUrl).orElse("");
            if (!this.allowedBaseDomain.isBlank()) {
                this.policy.setAllowedDomain(this.allowedBaseDomain);
            }
        } else {
            this.allowedBaseDomain = UrlDomainUtils.normalizeHostToBaseDomain(this.allowedBaseDomain);
        }
        this.parsingConfig = parseParsingConfig(policy.getParsingConfig());
        this.currentDepth = 0;
        this.articleCount = 0;
        this.acceptedArticles.clear();
        this.visitedUrls.clear();
        this.discoveredUrls.clear();

        // Check if this URL has existing articles (recrawl scenario)
        boolean hasExistingArticle = articleRepository.findByUrl(startUrl).isPresent();
        RecrawledURL recrawledURL = null;
        
        if (hasExistingArticle) {
            // Only manage recrawl logic if there's an existing article
            recrawledURL = recrawlService.getOrCreateRecrawledURL(startUrl);
            
            // Check if we should crawl this URL based on recrawl policy
            if (!recrawledURL.shouldCrawl()) {
                System.out.println("Skipping crawl for URL: " + startUrl + " - not ready for recrawl");
                return acceptedArticles;
            }
        }

        // Track if this is the first crawl to be processed
        boolean isFirstCrawl = policy.isFirstCrawl();
        System.out.println("Starting crawl with firstCrawl=" + isFirstCrawl + " for URL: " + startUrl);

        try {
            crawlRecursive(UrlDomainUtils.normalizeUrl(startUrl), 0);

            // Update recrawl statistics only if this was a recrawl (has existing article)
            if (recrawledURL != null) {
                recrawlService.updateCrawlStatistics(recrawledURL, acceptedArticles.size());

                // Check if we should stop crawling this URL
                if (recrawledURL.shouldStopCrawling()) {
                    System.out.println("Stopping future crawls for URL: " + startUrl + " - criteria met for discontinuation");
                }
            }
        } catch (IOException e) {
            // Record the failure for recrawl URLs
            if (recrawledURL != null) {
                recrawlService.recordCrawlFailure(startUrl);
            }
            throw e; // Re-throw the exception
        }

        // If this was the first crawl, notify the handler
        if (isFirstCrawl) {
            System.out.println("Crawl complete - notifying RobotsTxtHandler that first crawl is done");
            robotsTxtHandler.completeFirstCrawl();
        } else {
            System.out.println("Crawl complete - not the first crawl, robots.txt rules applied");
        }

        if (recrawledURL != null) {
            long hoursUntilNextCrawl = java.time.Duration.between(LocalDateTime.now(), recrawledURL.getNextRecrawlTime()).toHours();
            System.out.println("Crawl statistics for " + startUrl + ": " +
                "Articles found: " + acceptedArticles.size() + 
                ", Total crawls: " + recrawledURL.getCrawlCount() +
                ", Next crawl in: " + hoursUntilNextCrawl + " hours" +
                ", Consecutive zero articles: " + recrawledURL.getConsecutiveZeroArticles() +
                ", Consecutive failures: " + recrawledURL.getConsecutiveFailures() +
                ", Active: " + recrawledURL.getIsActive());
        } else {
            System.out.println("First-time crawl for " + startUrl + ": " +
                "Articles found: " + acceptedArticles.size());
        }

        return acceptedArticles;
    }

    private void crawlRecursive(String url, int depth) throws IOException {
        url = UrlDomainUtils.normalizeUrl(url);
        if (url == null) return;
        if (!UrlDomainUtils.isHttpUrl(url)) return;
        if (!allowedBaseDomain.isBlank() && !UrlDomainUtils.isWithinBaseDomain(url, allowedBaseDomain)) return;
        if (shouldStopCrawling(depth)) return;
        if (visitedUrls.contains(url)) return;

        visitedUrls.add(url);

        try {
            if (!robotsTxtHandler.isAllowed(url)) return;

            Document doc = Jsoup.connect(url)
                    .userAgent("ScrapeBot/1.0")
                    .timeout(10000)
                    .get();

            String extractedTitle = extractTitle(doc);
            String extractedContent = extractContent(doc);

            if (articleClassifier.classifyArticle(url, extractedTitle)) {
                // Extract content for change detection
                // Use content change detection service to process the article
                Article article = contentChangeDetectionService.processArticle(url, extractedTitle, extractedContent);

                // Only count as "new" if it's actually a new article (not an update)
                if (article.getCreatedAt().isAfter(article.getUpdatedAt().minusMinutes(1))) {
                    acceptedArticles.add(article);
                    articleCount++;
                }
            }

            Elements links = extractLinks(doc);
            for (Element link : links) {
                String absUrl = UrlDomainUtils.normalizeUrl(link.attr("abs:href"));
                if (absUrl == null) continue;
                if (!UrlDomainUtils.isHttpUrl(absUrl)) continue;
                if (!allowedBaseDomain.isBlank() && !UrlDomainUtils.isWithinBaseDomain(absUrl, allowedBaseDomain)) continue;
                if (!visitedUrls.contains(absUrl) && !discoveredUrls.contains(absUrl)) {
                    discoveredUrls.add(absUrl);
                    if (robotsTxtHandler.isAllowed(absUrl)) {
                        crawlRecursive(absUrl, depth + 1);
                    }
                }
            }
        } catch (IOException e) {
            if(depth == 0) {
                throw new IOException("Error crawling seed url", e);
            }
        }
    }

    private boolean shouldStopCrawling(int depth) {
        if (policy.shouldUseMaxArticles() && articleCount >= policy.getMaxArticles()) {
            return true;
        }
        if (policy.shouldUseMaxDepth() && depth > policy.getMaxDepth()) {
            return true;
        }
        return false;
    }

    private ParsingConfig parseParsingConfig(String json) {
        if (json == null || json.isBlank()) return new ParsingConfig();
        try {
            ParsingConfig cfg = OBJECT_MAPPER.readValue(json, ParsingConfig.class);
            return cfg != null ? cfg : new ParsingConfig();
        } catch (Exception e) {
            // Invalid config should not break crawling; fall back to defaults.
            return new ParsingConfig();
        }
    }

    private String extractTitle(Document doc) {
        if (parsingConfig != null) {
            String sel = parsingConfig.getTitleSelector();
            if (sel != null && !sel.isBlank()) {
                Element el = doc.selectFirst(sel);
                if (el != null) {
                    String text = el.text();
                    if (text != null && !text.isBlank()) return text;
                }
            }
        }
        return doc.title();
    }

    private String extractContent(Document doc) {
        Element contentEl = null;
        if (parsingConfig != null) {
            String sel = parsingConfig.getContentSelector();
            if (sel != null && !sel.isBlank()) {
                contentEl = doc.selectFirst(sel);
            }
        }
        if (contentEl == null) {
            contentEl = doc.body();
        }
        if (contentEl == null) return "";

        if (parsingConfig != null && parsingConfig.getRemoveSelectors() != null) {
            for (String removeSel : parsingConfig.getRemoveSelectors()) {
                if (removeSel == null || removeSel.isBlank()) continue;
                contentEl.select(removeSel).remove();
            }
        }
        return contentEl.text();
    }

    private Elements extractLinks(Document doc) {
        String linkSelector = "a[href]";
        String linkScopeSelector = null;

        if (parsingConfig != null) {
            if (parsingConfig.getLinkSelector() != null && !parsingConfig.getLinkSelector().isBlank()) {
                linkSelector = parsingConfig.getLinkSelector();
            }
            if (parsingConfig.getLinkScopeSelector() != null && !parsingConfig.getLinkScopeSelector().isBlank()) {
                linkScopeSelector = parsingConfig.getLinkScopeSelector();
            }
        }

        if (linkScopeSelector != null) {
            Element scope = doc.selectFirst(linkScopeSelector);
            if (scope != null) {
                return scope.select(linkSelector);
            }
        }
        return doc.select(linkSelector);
    }
} 