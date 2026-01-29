package com.example.scrape.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Value;

@Service
public class ArticleClassifierService {
    private final RestTemplate restTemplate;
    private final String classifierUrl;

    public ArticleClassifierService(
            @Value("${article.classifier.url:http://localhost:8081/classify}") String classifierUrl) {
        this.restTemplate = new RestTemplate();
        this.classifierUrl = classifierUrl;
    }

    public boolean classifyArticle(String url, String title) {
        try {
            // For now, return random boolean
            return Math.random() > 0.5;
            
            // Uncomment this when the actual classifier service is ready
            // ClassifierRequest request = new ClassifierRequest(url, title);
            // ClassifierResponse response = restTemplate.postForObject(
            //     classifierUrl,
            //     request,
            //     ClassifierResponse.class
            // );
            // return response != null && response.isArticle();
        } catch (Exception e) {
            // Log error and return false in case of failure
            e.printStackTrace();
            return false;
        }
    }

    // Request and Response classes for the classifier service
    private static class ClassifierRequest {
        private final String url;
        private final String title;

        public ClassifierRequest(String url, String title) {
            this.url = url;
            this.title = title;
        }

        public String getUrl() { return url; }
        public String getTitle() { return title; }
    }

    private static class ClassifierResponse {
        private boolean isArticle;

        public boolean isArticle() { return isArticle; }
        public void setArticle(boolean article) { isArticle = article; }
    }
} 