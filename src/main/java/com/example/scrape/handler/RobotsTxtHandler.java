package com.example.scrape.handler;

import org.springframework.stereotype.Component;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RobotsTxtHandler {

    private Set<String> disallowedUrls = ConcurrentHashMap.newKeySet();
    private Set<String> checkedDomains = ConcurrentHashMap.newKeySet();
    private boolean isFirstCrawl = true;
    
    /**
     * Check if a URL is allowed to be crawled based on robots.txt rules
     * Ignores robots.txt on the first crawl but enforces it on subsequent crawls
     */
    public boolean isAllowed(String url) {
        // First crawl always allowed, but we still parse robots.txt for future use
        if (isFirstCrawl) {
            System.out.println("First crawl - allowing URL: " + url);
            String domain = getDomain(url);
            if (!checkedDomains.contains(domain)) {
                checkRobotsTxt(url, true); // Parse robots.txt but don't enforce
                checkedDomains.add(domain);
            }
            return true;
        }
        
        // Subsequent crawls - check against disallowed URLs
        boolean allowed = !disallowedUrls.contains(url);
        String domain = getDomain(url);
        if (!checkedDomains.contains(domain)) {
            checkRobotsTxt(url, false); // Parse and enforce robots.txt
            checkedDomains.add(domain);
            allowed = !disallowedUrls.contains(url); // Re-check after parsing robots.txt
        }
        
        System.out.println((allowed ? "Allowing: " : "Blocking: ") + url);
        return allowed;
    }
    
    /**
     * Mark the end of the first crawl, enabling robots.txt enforcement
     */
    public void completeFirstCrawl() {
        System.out.println("*** completeFirstCrawl called - switching to enforcement mode ***");
        isFirstCrawl = false;
        System.out.println("First crawl completed. Robots.txt enforcement enabled for subsequent crawls.");
        System.out.println("Disallowed " + disallowedUrls.size() + " URLs from robots.txt rules:");
        
        // Print the first 5 disallowed URLs to verify they were parsed correctly
        int count = 0;
        for (String url : disallowedUrls) {
            System.out.println(" - " + url);
            if (++count >= 5) {
                System.out.println(" - ... and " + (disallowedUrls.size() - 5) + " more");
                break;
            }
        }
    }

    private void checkRobotsTxt(String url, boolean parseOnly) {
        try {
            String domain = getDomain(url);
            String protocol = url.startsWith("https") ? "https://" : "http://";
            String robotsTxtUrl = protocol + domain + "/robots.txt";
            
            System.out.println("Checking robots.txt at: " + robotsTxtUrl);
            
            try {
                Document doc = Jsoup.connect(robotsTxtUrl)
                        .userAgent("ScrapeBot/1.0")
                        .timeout(5000)
                        .get();
                
                String robotsTxt = doc.body().text();
                parseRobotsTxt(domain, robotsTxt, protocol);
                
            } catch (IOException e) {
                System.out.println("Could not fetch robots.txt for " + domain + ": " + e.getMessage());
            }
        } catch (Exception e) {
            System.err.println("Error processing robots.txt: " + e.getMessage());
        }
    }
    
    private void parseRobotsTxt(String domain, String robotsTxt, String protocol) {
        // Proper parsing of robots.txt
        String[] lines = robotsTxt.split("\n");
        boolean relevantUserAgent = false;
        
        for (String line : lines) {
            line = line.trim();
            
            // Skip empty lines and comments
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            
            // Check for User-agent line
            if (line.toLowerCase().startsWith("user-agent:")) {
                String agent = line.substring("user-agent:".length()).trim().toLowerCase();
                // We only care about rules for everyone (*) or our specific bot
                relevantUserAgent = agent.equals("*") || agent.equals("scrapebot");
            }
            
            // Process Disallow directives for relevant user agents
            if (relevantUserAgent && line.toLowerCase().startsWith("disallow:")) {
                String path = line.substring("disallow:".length()).trim();
                
                if (!path.isEmpty()) {
                    // Create the full URL and add to disallowed set
                    String disallowedUrl = protocol + domain + path;
                    disallowedUrls.add(disallowedUrl);
                    System.out.println("Added disallowed URL pattern: " + disallowedUrl);
                }
            }
        }
    }

    private String getDomain(String url) {
        try {
            // Extract domain from URL
            if (url.startsWith("http")) {
                String[] parts = url.split("/");
                if (parts.length >= 3) {
                    return parts[2];
                }
            }
            return url.split("/")[0];
        } catch (Exception e) {
            System.err.println("Error extracting domain from URL: " + url);
            return "";
        }
    }
} 