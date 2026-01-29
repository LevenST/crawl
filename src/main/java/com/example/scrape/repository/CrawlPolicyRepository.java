package com.example.scrape.repository;

import com.example.scrape.crawler.CrawlPolicy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CrawlPolicyRepository extends JpaRepository<CrawlPolicy, Long> {

    Optional<CrawlPolicy> findByUrl(String url);

    @Query("SELECT s FROM CrawlPolicy s WHERE s.nextCrawl <= :now")
    List<CrawlPolicy> findUrlsReadyForCrawling(LocalDateTime now);

    @Query("SELECT s FROM CrawlPolicy s ")
    List<CrawlPolicy> findActiveUrls();

    @Query("SELECT s FROM CrawlPolicy s")
    List<CrawlPolicy> findUrlsAtMaxCrawls();
}
