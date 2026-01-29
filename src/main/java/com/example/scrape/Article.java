package com.example.scrape;

import jakarta.persistence.*;
import org.springframework.stereotype.Indexed;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "articles",
        indexes = {@Index(name = "article_url",  columnList="url", unique = true)})
public class Article {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 2048)
    private String url;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(name = "content_hash")
    private String contentHash;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Column(name = "number_crawls")
    private Integer numberCrawls;

    // Constructors
    public Article() {}

    public Article(String url, String title) {
        this.url = url;
        this.title = title;
    }

    public Article(String url, String title, String content) {
        this.url = url;
        this.title = title;
        this.content = content;
        this.contentHash = generateContentHash(title, content);
    }

    // Generate a simple hash for content comparison
    private String generateContentHash(String title, String content) {
        String combined = (title != null ? title : "") + (content != null ? content : "");
        return String.valueOf(combined.hashCode());
    }

    public void updateContent(String newTitle, String newContent) {
        String newHash = generateContentHash(newTitle, newContent);
        if (!Objects.equals(this.contentHash, newHash)) {
            this.title = newTitle;
            this.content = newContent;
            this.contentHash = newHash;
            this.updatedAt = LocalDateTime.now();
        }
    }

    public boolean hasContentChanged(String newTitle, String newContent) {
        String newHash = generateContentHash(newTitle, newContent);
        return !Objects.equals(this.contentHash, newHash);
    }

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getContentHash() { return contentHash; }
    public void setContentHash(String contentHash) { this.contentHash = contentHash; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public Integer getNumberCrawls() {
        return numberCrawls;
    }

    public void setNumberCrawls(Integer numberCrawls) {
        this.numberCrawls = numberCrawls;
    }
}
