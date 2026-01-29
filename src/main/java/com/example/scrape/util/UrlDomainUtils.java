package com.example.scrape.util;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;

public final class UrlDomainUtils {
    private UrlDomainUtils() {}

    public static boolean isHttpUrl(String url) {
        if (url == null) return false;
        String lower = url.toLowerCase(Locale.ROOT);
        return lower.startsWith("http://") || lower.startsWith("https://");
    }

    /**
     * Normalizes a URL by removing fragments and trimming whitespace.
     * Keeps query parameters intact.
     */
    public static String normalizeUrl(String url) {
        if (url == null) return null;
        String trimmed = url.trim();
        if (trimmed.isEmpty()) return null;
        try {
            URI uri = new URI(trimmed);
            if (uri.getScheme() == null || uri.getHost() == null) return trimmed;
            URI normalized = new URI(
                    uri.getScheme(),
                    uri.getUserInfo(),
                    uri.getHost(),
                    uri.getPort(),
                    uri.getPath(),
                    uri.getQuery(),
                    null // drop fragment
            );
            return normalized.toString();
        } catch (URISyntaxException e) {
            return trimmed;
        }
    }

    public static Optional<String> extractHost(String url) {
        if (url == null) return Optional.empty();
        try {
            URI uri = new URI(url);
            String host = uri.getHost();
            if (host == null || host.isBlank()) return Optional.empty();
            return Optional.of(host.toLowerCase(Locale.ROOT));
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
    }

    /**
     * A pragmatic "base domain" normalization:
     * - lowercase
     * - strip leading "www."
     *
     * This is not full eTLD+1 parsing, but works well for common cases like
     * "bbc.co.uk" vs "www.bbc.co.uk" and general subdomain matching.
     */
    public static Optional<String> baseDomainFromUrl(String url) {
        return extractHost(url).map(UrlDomainUtils::normalizeHostToBaseDomain);
    }

    public static String normalizeHostToBaseDomain(String host) {
        if (host == null) return "";
        String h = host.trim().toLowerCase(Locale.ROOT);
        if (h.startsWith("www.")) {
            return h.substring("www.".length());
        }
        return h;
    }

    /**
     * Returns true if {@code candidateUrl}'s host is the same as, or a subdomain of,
     * {@code allowedBaseDomain}.
     */
    public static boolean isWithinBaseDomain(String candidateUrl, String allowedBaseDomain) {
        if (candidateUrl == null) return false;
        if (allowedBaseDomain == null || allowedBaseDomain.isBlank()) return false;
        String allowed = normalizeHostToBaseDomain(allowedBaseDomain);
        if (allowed.isBlank()) return false;

        Optional<String> candidateHostOpt = extractHost(candidateUrl);
        if (candidateHostOpt.isEmpty()) return false;
        String candidateHost = normalizeHostToBaseDomain(candidateHostOpt.get());

        return candidateHost.equals(allowed) || candidateHost.endsWith("." + allowed);
    }
}

