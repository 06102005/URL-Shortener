package com.linklite.controller;

import com.google.zxing.*;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import com.linklite.dto.UrlDtos.*;
import com.linklite.model.*;
import com.linklite.service.UrlService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.time.Instant;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class UrlController {
  private final UrlService service;

  public UrlController(UrlService s) {
    service = s;
  }

  private String user(org.springframework.security.core.Authentication a) {
    return (String) a.getPrincipal();
  }

  @PostMapping("/api/urls")
  public UrlResponse create(
      @Valid @RequestBody CreateRequest r, org.springframework.security.core.Authentication a) {
    return service.create(user(a), r);
  }

  @GetMapping("/api/urls")
  public List<UrlResponse> list(org.springframework.security.core.Authentication a) {
    return service.list(user(a));
  }

  @GetMapping("/api/urls/{id}")
  public UrlResponse get(
      @PathVariable String id, org.springframework.security.core.Authentication a) {
    return service.get(id, user(a));
  }

  @PutMapping("/api/urls/{id}")
  public UrlResponse update(
      @PathVariable String id,
      @Valid @RequestBody UpdateRequest r,
      org.springframework.security.core.Authentication a) {
    return service.update(id, user(a), r);
  }

  @DeleteMapping("/api/urls/{id}")
  public ResponseEntity<?> delete(
      @PathVariable String id, org.springframework.security.core.Authentication a) {
    service.delete(id, user(a));
    return ResponseEntity.noContent().build();
  }

  @PatchMapping("/api/urls/{id}/status")
  public UrlResponse status(
      @PathVariable String id,
      @RequestBody StatusRequest r,
      org.springframework.security.core.Authentication a) {
    return service.status(id, user(a), r.active());
  }

  @PatchMapping("/api/urls/{id}/reactivate")
  public UrlResponse reactivate(
      @PathVariable String id,
      @RequestBody ReactivateRequest r,
      org.springframework.security.core.Authentication a) {
    return service.reactivate(id, user(a), r.expiresAt());
  }

  @GetMapping("/api/urls/check-alias")
  public Map<String, Boolean> alias(@RequestParam String alias) {
    return Map.of(
        "available",
        alias.matches("[A-Za-z0-9_-]{3,30}")
            && !Set.of("api", "login", "register", "dashboard", "analytics", "assets", "error")
                .contains(alias.toLowerCase())
            && !serviceAliasExists(alias));
  }

  private boolean serviceAliasExists(String a) {
    try {
      service.findCode(a);
      return true;
    } catch (ResponseStatusException e) {
      return false;
    }
  }

  @GetMapping("/{code:[A-Za-z0-9_-]{3,30}}")
  public ResponseEntity<Void> redirect(@PathVariable String code, HttpServletRequest req) {
    if (!code.matches("[A-Za-z0-9_-]{3,30}"))
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invalid short code");
    ShortUrl s = service.findCode(code);
    if (!s.isActive())
      throw new ResponseStatusException(HttpStatus.GONE, "This link has been deactivated");
    if (s.getExpiresAt() != null && !s.getExpiresAt().isAfter(Instant.now()))
      throw new ResponseStatusException(HttpStatus.GONE, "This link has expired");
    service.recordClick(s, req.getHeader("Referer"), req.getHeader("User-Agent"));
    return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(s.getOriginalUrl())).build();
  }

  @GetMapping(value = "/api/urls/{id}/qr", produces = MediaType.IMAGE_PNG_VALUE)
  public byte[] qr(@PathVariable String id, org.springframework.security.core.Authentication a)
      throws Exception {
    var url = service.get(id, user(a));
    var matrix = new QRCodeWriter().encode(url.shortUrl(), BarcodeFormat.QR_CODE, 320, 320);
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    MatrixToImageWriter.writeToStream(matrix, "PNG", out);
    return out.toByteArray();
  }

  @GetMapping("/api/urls/{id}/analytics")
  public Map<String, Object> analytics(
      @PathVariable String id, org.springframework.security.core.Authentication a) {
    var s = service.owned(id, user(a));
    var events = service.clicks().findByUrlIdOrderByClickedAtDesc(id);
    Map<String, Long> days = new TreeMap<>(), devices = new TreeMap<>(), refs = new TreeMap<>();
    events.forEach(
        e -> {
          String day = e.getClickedAt().toString().substring(0, 10);
          days.merge(day, 1L, Long::sum);
          devices.merge(e.getDevice() == null ? "Unknown" : e.getDevice(), 1L, Long::sum);
          refs.merge(
              e.getReferrer() == null || e.getReferrer().isBlank() ? "Direct" : e.getReferrer(),
              1L,
              Long::sum);
        });
    return Map.of(
        "totalClicks",
        s.getTotalClicks(),
        "daily",
        days,
        "devices",
        devices,
        "referrers",
        refs,
        "events",
        events.stream()
            .limit(100)
            .map(
                e ->
                    Map.of(
                        "clickedAt",
                        e.getClickedAt(),
                        "device",
                        e.getDevice() == null ? "Unknown" : e.getDevice()))
            .toList());
  }

  @GetMapping("/api/dashboard/summary")
  public Map<String, Object> summary(org.springframework.security.core.Authentication a) {
    var all = service.list(user(a));
    long clicks = all.stream().mapToLong(UrlResponse::totalClicks).sum();
    long active = all.stream().filter(x -> x.status().equals("ACTIVE")).count();
    return Map.of(
        "totalUrls",
        all.size(),
        "totalClicks",
        clicks,
        "activeLinks",
        active,
        "inactiveOrExpired",
        all.size() - active);
  }
}
