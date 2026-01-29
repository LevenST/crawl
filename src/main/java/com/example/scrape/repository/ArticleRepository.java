package com.example.scrape.repository;

import com.example.scrape.Article;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ArticleRepository extends JpaRepository<Article, Long> {

    Optional<Article> findByUrl(String url);

    @Query("SELECT a FROM Article a WHERE a.url = :url AND a.createdAt >= :since")
    List<Article> findByUrlSince(@Param("url") String url, @Param("since") LocalDateTime since);

    @Query("SELECT a FROM Article a WHERE a.updatedAt >= :since")
    List<Article> findRecentlyUpdated(@Param("since") LocalDateTime since);

    @Query("SELECT COUNT(a) FROM Article a WHERE a.url LIKE :urlPattern AND a.createdAt >= :since")
    int countNewArticlesByDomainSince(@Param("urlPattern") String urlPattern, @Param("since") LocalDateTime since);
}
