package com.example.scrape.crawler;

import java.util.List;

/**
 * Domain-specific jsoup parsing configuration.
 *
 * Stored as JSON in {@link CrawlPolicy#getParsingConfig()}.
 */
public class ParsingConfig {
    /**
     * CSS selector for title. If null/blank, falls back to {@code doc.title()}.
     */
    private String titleSelector;

    /**
     * CSS selector for main content container. If null/blank, falls back to {@code doc.body()}.
     */
    private String contentSelector;

    /**
     * CSS selector for link elements. Defaults to {@code a[href]} when null/blank.
     */
    private String linkSelector;

    /**
     * Optional selector that scopes where links are collected from.
     * If set, links will be collected from inside this element (plus {@link #linkSelector}).
     */
    private String linkScopeSelector;

    /**
     * Optional list of selectors to remove before extracting text (e.g. nav/aside/footer).
     */
    private List<String> removeSelectors;

    public String getTitleSelector() {
        return titleSelector;
    }

    public void setTitleSelector(String titleSelector) {
        this.titleSelector = titleSelector;
    }

    public String getContentSelector() {
        return contentSelector;
    }

    public void setContentSelector(String contentSelector) {
        this.contentSelector = contentSelector;
    }

    public String getLinkSelector() {
        return linkSelector;
    }

    public void setLinkSelector(String linkSelector) {
        this.linkSelector = linkSelector;
    }

    public String getLinkScopeSelector() {
        return linkScopeSelector;
    }

    public void setLinkScopeSelector(String linkScopeSelector) {
        this.linkScopeSelector = linkScopeSelector;
    }

    public List<String> getRemoveSelectors() {
        return removeSelectors;
    }

    public void setRemoveSelectors(List<String> removeSelectors) {
        this.removeSelectors = removeSelectors;
    }
}

