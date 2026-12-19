package com.linklite.service;

import com.linklite.dto.UrlDtos.*;
import com.linklite.model.*;
import com.linklite.repository.*;
import java.net.URI;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UrlService {
  private final ShortUrlRepository urls;
  private final ClickRepository clicks;
  private final String base;
  private static final String CHARS =
      "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
  private static final Pattern ALIAS = Pattern.compile("[A-Za-z0-9_-]{3,30}");
  private static final Set<String> RESERVED =
      Set.of(
          "api",
          "login",
          "register",
          "dashboard",
          "analytics",
          "assets",
          "error",
          "health",
          "favicon.ico");

  public UrlService(ShortUrlRepository u, ClickRepository c, @Value("${app.base-url}") String b) {
    urls = u;
    clicks = c;
    base = b.replaceAll("/$", "");
  }

  public void validateUrl(String value) {
    try {
      URI u = URI.create(value);
      if (!("http".equalsIgnoreCase(u.getScheme()) || "https".equalsIgnoreCase(u.getScheme()))
          || u.getHost() == null) throw new Exception();
    } catch (Exception e) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid HTTP or HTTPS URL");
    }
  }

  public UrlResponse create(String owner, CreateRequest r) {
    validateUrl(r.originalUrl());
    String code;
    boolean custom = r.alias() != null && !r.alias().isBlank();
    if (custom) {
      code = r.alias().trim();
      if (!ALIAS.matcher(code).matches() || RESERVED.contains(code.toLowerCase()))
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Alias must be 3-30 letters, numbers, _ or - and cannot be reserved");
      if (urls.existsByShortCode(code))
        throw new ResponseStatusException(HttpStatus.CONFLICT, "Alias is already in use");
    } else {
      int attempts = 0;
      do {
        code = randomCode();
        if (++attempts > 8)
          throw new ResponseStatusException(
              HttpStatus.SERVICE_UNAVAILABLE, "Could not allocate a short code");
      } while (urls.existsByShortCode(code));
    }
    if (r.expiresAt() != null && !r.expiresAt().isAfter(Instant.now()))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expiration must be in the future");
    ShortUrl s = new ShortUrl();
    s.setOwnerId(owner);
    s.setOriginalUrl(r.originalUrl().trim());
    s.setShortCode(code);
    s.setCustomAlias(custom);
    s.setExpiresAt(r.expiresAt());
    try {
      return dto(urls.save(s));
    } catch (org.springframework.dao.DuplicateKeyException e) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Short code is already in use");
    }
  }

  private String randomCode() {
    StringBuilder b = new StringBuilder();
    var r = new java.security.SecureRandom();
    for (int i = 0; i < 7; i++) b.append(CHARS.charAt(r.nextInt(CHARS.length())));
    return b.toString();
  }

  public List<UrlResponse> list(String owner) {
    return urls.findByOwnerIdOrderByCreatedAtDesc(owner).stream().map(this::dto).toList();
  }

  public ShortUrl owned(String id, String owner) {
    return urls.findByIdAndOwnerId(id, owner)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Link not found"));
  }

  public UrlResponse get(String id, String owner) {
    return dto(owned(id, owner));
  }

  public UrlResponse update(String id, String owner, UpdateRequest r) {
    validateUrl(r.originalUrl());
    if (r.expiresAt() != null && !r.expiresAt().isAfter(Instant.now()))
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expiration must be in the future");
    var s = owned(id, owner);
    s.setOriginalUrl(r.originalUrl().trim());
    s.setExpiresAt(r.expiresAt());
    return dto(urls.save(s));
  }

  public void delete(String id, String owner) {
    var s = owned(id, owner);
    urls.delete(s);
    clicks.deleteAll(clicks.findByUrlIdOrderByClickedAtDesc(id));
  }

  public UrlResponse status(String id, String owner, boolean active) {
    var s = owned(id, owner);
    if (active && s.getExpiresAt() != null && !s.getExpiresAt().isAfter(Instant.now()))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Expired links cannot be reactivated");
    s.setActive(active);
    return dto(urls.save(s));
  }

  /**
   * Reactivates an expired link after its owner supplies a future expiry,
   * or null to make the link non-expiring. The short code and click history
   * are deliberately preserved.
   */
  public UrlResponse reactivate(String id, String owner, Instant expiresAt) {
    var s = owned(id, owner);
    if (expiresAt != null && !expiresAt.isAfter(Instant.now())) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Choose an expiration date and time in the future, or select no expiration");
    }
    s.setExpiresAt(expiresAt);
    s.setActive(true);
    return dto(urls.save(s));
  }

  public UrlResponse dto(ShortUrl s) {
    return new UrlResponse(
        s.getId(),
        s.getOriginalUrl(),
        s.getShortCode(),
        base + "/" + s.getShortCode(),
        s.getCreatedAt(),
        s.getExpiresAt(),
        s.getTotalClicks(),
        s.status(),
        s.isCustomAlias());
  }

  public ShortUrl findCode(String code) {
    return urls.findByShortCode(code)
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Short link not found"));
  }

  public void recordClick(ShortUrl s, String ref, String ua) {
    String device =
        ua == null ? "Unknown" : ua.toLowerCase().contains("mobile") ? "Mobile" : "Desktop";
    String browser =
        ua == null
            ? "Unknown"
            : ua.toLowerCase().contains("edg/")
                ? "Edge"
                : ua.toLowerCase().contains("firefox")
                    ? "Firefox"
                    : ua.toLowerCase().contains("chrome")
                        ? "Chrome"
                        : ua.toLowerCase().contains("safari") ? "Safari" : "Other";
    clicks.save(new ClickEvent(s.getId(), s.getShortCode(), ref, device, browser));
    s.setTotalClicks(s.getTotalClicks() + 1);
    urls.save(s);
  }

  public ClickRepository clicks() {
    return clicks;
  }

  public long totalClicks(String owner) {
    return urls.findByOwnerIdOrderByCreatedAtDesc(owner).stream()
        .mapToLong(s -> s.getTotalClicks())
        .sum();
  }
}
