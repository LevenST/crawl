package com.example.scrape.repository;

import com.example.scrape.Article;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.context.annotation.Profile;

@Repository
@Profile("database")
public interface JpaArticleRepository extends JpaRepository<Article, Long>, ArticleRepository {
    // All methods from ArticleRepository are already provided by JpaRepository
} 