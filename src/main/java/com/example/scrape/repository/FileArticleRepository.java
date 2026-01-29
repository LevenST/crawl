package com.example.scrape.repository;

import com.example.scrape.Article;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;
import org.springframework.stereotype.Repository;
import org.springframework.context.annotation.Profile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

@Repository
@Profile("file")
public class FileArticleRepository implements ArticleRepository {
    private final ObjectMapper objectMapper;
    private final Path storagePath;

    public FileArticleRepository(
            @Value("${article.storage.file.path:articles.json}") String filePath) {
        this.objectMapper = new ObjectMapper();
        this.storagePath = Paths.get(filePath);
        ensureStorageFileExists();
    }

    private void ensureStorageFileExists() {
        try {
            if (!Files.exists(storagePath)) {
                // Create parent directories if they don't exist
                Path parent = storagePath.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                Files.createFile(storagePath);
                objectMapper.writeValue(storagePath.toFile(), new ArrayList<Article>());
                System.out.println("Created new article storage file at: " + storagePath.toAbsolutePath());
            }
        } catch (IOException e) {
            System.err.println("Failed to initialize article storage file: " + e.getMessage());
            throw new RuntimeException("Failed to initialize article storage file", e);
        }
    }

    @Override
    public <S extends Article> S save(S entity) {
        try {
            List<Article> articles = findAll();
            
            // Generate ID if needed
            if (entity.getId() == null) {
                long nextId = 1;
                if (!articles.isEmpty()) {
                    nextId = articles.stream()
                        .mapToLong(article -> article.getId() != null ? article.getId() : 0)
                        .max()
                        .orElse(0) + 1;
                }
                entity.setId(nextId);
            }
            
            articles.add(entity);
            objectMapper.writeValue(storagePath.toFile(), articles);
            System.out.println("Saved article with ID " + entity.getId() + " to " + storagePath.toAbsolutePath());
            return entity;
        } catch (IOException e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to save article", e);
        }
    }

    @Override
    public <S extends Article> List<S> saveAll(Iterable<S> entities) {
        try {
            // Get existing articles
            List<Article> existingArticles;
            try {
                existingArticles = findAll();
            } catch (Exception e) {
                existingArticles = new ArrayList<>();
            }
            
            // Generate IDs for new articles if needed
            long nextId = 1;
            if (!existingArticles.isEmpty()) {
                // Find the highest ID
                nextId = existingArticles.stream()
                    .mapToLong(article -> article.getId() != null ? article.getId() : 0)
                    .max()
                    .orElse(0) + 1;
            }
            
            // Add new articles to the list and assign IDs
            List<S> savedEntities = new ArrayList<>();
            for (S entity : entities) {
                if (entity.getId() == null) {
                    entity.setId(nextId++);
                }
                existingArticles.add(entity);
                savedEntities.add(entity);
            }
            
            // Save to file
            if (!savedEntities.isEmpty()) {
                objectMapper.writeValue(storagePath.toFile(), existingArticles);
                System.out.println("Saved " + savedEntities.size() + " articles to " + storagePath.toAbsolutePath());
            }
            
            return savedEntities;
        } catch (IOException e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to save articles: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Article> findById(Long aLong) {
        return Optional.empty();
    }

    @Override
    public boolean existsById(Long aLong) {
        return false;
    }

    @Override
    public List<Article> findAll() {
        try {
            if (!Files.exists(storagePath) || Files.size(storagePath) == 0) {
                return new ArrayList<>();
            }
            
            try {
                return objectMapper.readValue(
                    storagePath.toFile(),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, Article.class)
                );
            } catch (IOException e) {
                System.err.println("Error reading file: " + e.getMessage());
                // If there's a parsing error, return empty list and reinitialize the file
                objectMapper.writeValue(storagePath.toFile(), new ArrayList<Article>());
                return new ArrayList<>();
            }
        } catch (IOException e) {
            System.err.println("Error accessing file: " + e.getMessage());
            return new ArrayList<>();
        }
    }

    @Override
    public List<Article> findAllById(Iterable<Long> longs) {
        return null;
    }

    @Override
    public long count() {
        return 0;
    }

    @Override
    public void deleteById(Long aLong) {

    }

    @Override
    public void delete(Article entity) {

    }

    @Override
    public void deleteAllById(Iterable<? extends Long> longs) {

    }

    @Override
    public void deleteAll(Iterable<? extends Article> entities) {

    }

    @Override
    public void deleteAll() {

    }

    @Override
    public Optional<Article> findByUrl(String url) {
        return Optional.empty();
    }

    @Override
    public List<Article> findByUrlSince(String url, LocalDateTime since) {
        return null;
    }

    @Override
    public List<Article> findRecentlyUpdated(LocalDateTime since) {
        return null;
    }

    @Override
    public int countNewArticlesByDomainSince(String urlPattern, LocalDateTime since) {
        return 0;
    }

    @Override
    public void flush() {

    }

    @Override
    public <S extends Article> S saveAndFlush(S entity) {
        return null;
    }

    @Override
    public <S extends Article> List<S> saveAllAndFlush(Iterable<S> entities) {
        return null;
    }

    @Override
    public void deleteAllInBatch(Iterable<Article> entities) {

    }

    @Override
    public void deleteAllByIdInBatch(Iterable<Long> longs) {

    }

    @Override
    public void deleteAllInBatch() {

    }

    @Override
    public Article getOne(Long aLong) {
        return null;
    }

    @Override
    public Article getById(Long aLong) {
        return null;
    }

    @Override
    public Article getReferenceById(Long aLong) {
        return null;
    }

    @Override
    public <S extends Article> Optional<S> findOne(Example<S> example) {
        return Optional.empty();
    }

    @Override
    public <S extends Article> List<S> findAll(Example<S> example) {
        return null;
    }

    @Override
    public <S extends Article> List<S> findAll(Example<S> example, Sort sort) {
        return null;
    }

    @Override
    public <S extends Article> Page<S> findAll(Example<S> example, Pageable pageable) {
        return null;
    }

    @Override
    public <S extends Article> long count(Example<S> example) {
        return 0;
    }

    @Override
    public <S extends Article> boolean exists(Example<S> example) {
        return false;
    }

    @Override
    public <S extends Article, R> R findBy(Example<S> example, Function<FluentQuery.FetchableFluentQuery<S>, R> queryFunction) {
        return null;
    }

    @Override
    public List<Article> findAll(Sort sort) {
        return null;
    }

    @Override
    public Page<Article> findAll(Pageable pageable) {
        return null;
    }
}