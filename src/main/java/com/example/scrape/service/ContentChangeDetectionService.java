package com.example.scrape.service;

import com.example.scrape.Article;
import com.example.scrape.repository.ArticleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ContentChangeDetectionService {

    @Autowired
    private ArticleRepository articleRepository;

    private static final double SIMILARITY_THRESHOLD = 0.8; // 80% similarity threshold

    public Article processArticle(String url, String title, String content) {
        Optional<Article> existingArticle = articleRepository.findByUrl(url);

        if (existingArticle.isPresent()) {
            Article article = existingArticle.get();

            // Check if content has changed significantly
            if (article.hasContentChanged(title, content)) {
                // Check if this is a live blog
                boolean isLiveBlogContent = isLiveBlog(title, content, article.getContent());
                
                if (isLiveBlogContent) {
                    // Live blog detected - always update content to preserve new updates
                    System.out.println("Live blog detected for " + url + ", updating with new content");
                    article.updateContent(title, content);
                    return articleRepository.save(article);
                }
                
                double similarity = calculateSimilarity(article.getContent(), content);

                if (similarity > SIMILARITY_THRESHOLD && isWithinLastDay(article.getUpdatedAt())) {
                    // Minor rewrite or regular update - overwrite content
                    System.out.println("Detected minor content change for " + url + " (similarity: " + similarity + "), updating content");
                    article.updateContent(title, content);
                    return articleRepository.save(article);
                } else if (similarity <= SIMILARITY_THRESHOLD) {
                    // Significant change - this might be a new article at the same URL
                    System.out.println("Detected significant content change for " + url + " (similarity: " + similarity + "), treating as new article");
                    Article newArticle = new Article(url, title, content);
                    return articleRepository.save(newArticle);
                } else {
                    // Minor change but not within last day - update anyway
                    System.out.println("Content changed for " + url + " but outside 24h window, updating");
                    article.updateContent(title, content);
                    return articleRepository.save(article);
                }
            } else {
                // No content change
                System.out.println("No content change detected for " + url);
                return article;
            }
        } else {
            // New article
            System.out.println("New article detected: " + url);
            Article newArticle = new Article(url, title, content);
            return articleRepository.save(newArticle);
        }
    }

    private boolean isWithinLastDay(LocalDateTime timestamp) {
        return timestamp.isAfter(LocalDateTime.now().minusDays(1));
    }

    private double calculateSimilarity(String content1, String content2) {
        if (content1 == null || content2 == null) {
            return content1 == content2 ? 1.0 : 0.0;
        }

        // Simple similarity calculation using Jaccard similarity on words
        String[] words1 = content1.toLowerCase().split("\\s+");
        String[] words2 = content2.toLowerCase().split("\\s+");

        java.util.Set<String> set1 = new java.util.HashSet<>(java.util.Arrays.asList(words1));
        java.util.Set<String> set2 = new java.util.HashSet<>(java.util.Arrays.asList(words2));

        java.util.Set<String> intersection = new java.util.HashSet<>(set1);
        intersection.retainAll(set2);

        java.util.Set<String> union = new java.util.HashSet<>(set1);
        union.addAll(set2);

        return union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();
    }

    /**
     * Detects if content is a live blog based on key indicators
     */
    public boolean isLiveBlog(String title, String content, String oldContent) {
        if (title == null || content == null) {
            return false;
        }

        String text = (title + " " + content).toLowerCase();
        
        // Check for live blog keywords
        if (text.contains("live blog") || text.contains("live updates") || 
            text.contains("live coverage") || text.contains("as it happens")) {
            System.out.println("Live blog keywords detected");
            return true;
        }

        // Check for multiple timestamps (indicates live updates)
        if (oldContent != null && hasMoreTimestamps(content, oldContent)) {
            return true;
        }

        // Check if content is only being added (not rewritten)
        if (oldContent != null && isOnlyAddingContent(content, oldContent)) {
            return true;
        }

        return false;
    }

    /**
     * Simple check for increasing timestamps
     */
    private boolean hasMoreTimestamps(String newContent, String oldContent) {
        // Simple timestamp pattern: HH:MM format
        Pattern timePattern = Pattern.compile("\\d{1,2}:\\d{2}");
        
        int newCount = 0;
        int oldCount = 0;
        
        Matcher newMatcher = timePattern.matcher(newContent);
        while (newMatcher.find()) newCount++;
        
        Matcher oldMatcher = timePattern.matcher(oldContent);
        while (oldMatcher.find()) oldCount++;
        
        boolean hasMore = newCount > oldCount + 2;
        if (hasMore) {
            System.out.println("More timestamps detected: " + newCount + " vs " + oldCount);
        }
        return hasMore;
    }

    /**
     * Check if new content just adds to old content
     */
    private boolean isOnlyAddingContent(String newContent, String oldContent) {
        // Normalize whitespace
        String oldNorm = oldContent.replaceAll("\\s+", " ").trim();
        String newNorm = newContent.replaceAll("\\s+", " ").trim();
        
        // Old content should still be in new content, and new should be significantly longer
        boolean preserved = newNorm.contains(oldNorm);
        boolean longer = newNorm.length() > oldNorm.length() * 1.3;
        
        if (preserved && longer) {
            System.out.println("Additive content detected - old preserved, new added");
            return true;
        }
        return false;
    }
}
