package com.example.scrape.service;

import com.example.scrape.crawler.RecrawledURL;
import com.example.scrape.repository.RecrawledURLRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class RecrawlService {

    @Autowired
    private RecrawledURLRepository recrawledURLRepository;
    
    /**
     * Get or create a RecrawledURL entry for a specific URL
     */
    public RecrawledURL getOrCreateRecrawledURL(String url) {
        Optional<RecrawledURL> existing = recrawledURLRepository.findByUrl(url);
        if (existing.isPresent()) {
            return existing.get();
        }
        
        RecrawledURL newRecrawledURL = new RecrawledURL(url);
        return recrawledURLRepository.save(newRecrawledURL);
    }

    /**
     * Update crawl statistics and apply exponential decay
     */
    public void updateCrawlStatistics(RecrawledURL recrawledURL, int articleCount) {
        recrawledURL.incrementCrawlCount();
        recrawledURL.updateArticleCount(articleCount);
        recrawledURL.applyExponentialDecay();
        
        recrawledURLRepository.save(recrawledURL);
    }

    /**
     * Record a crawl failure and deactivate URL if max failures reached
     */
    public void recordCrawlFailure(String url) {
        Optional<RecrawledURL> optionalRecrawledURL = recrawledURLRepository.findByUrl(url);
        if (optionalRecrawledURL.isPresent()) {
            RecrawledURL recrawledURL = optionalRecrawledURL.get();
            recrawledURL.recordFailure();
            
            if (!recrawledURL.getIsActive()) {
                System.out.println("URL deactivated due to " + recrawledURL.getConsecutiveFailures() + 
                    " consecutive failures: " + url);
            }
            
            recrawledURLRepository.save(recrawledURL);
        } else {
            // Create new entry for failed URL
            RecrawledURL recrawledURL = new RecrawledURL(url);
            recrawledURL.recordFailure();
            recrawledURLRepository.save(recrawledURL);
        }
    }


}