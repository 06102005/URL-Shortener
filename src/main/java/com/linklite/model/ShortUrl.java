package com.linklite.model;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("urls")
public class ShortUrl {
  @Id private String id;
  private String ownerId;
  private String originalUrl;

  @Indexed(unique = true)
  private String shortCode;

  private boolean customAlias;
  private Instant createdAt = Instant.now();
  private Instant expiresAt;
  private boolean active = true;
  private long totalClicks = 0;

  public String getId() {
    return id;
  }

  public void setId(String v) {
    id = v;
  }

  public String getOwnerId() {
    return ownerId;
  }

  public void setOwnerId(String v) {
    ownerId = v;
  }

  public String getOriginalUrl() {
    return originalUrl;
  }

  public void setOriginalUrl(String v) {
    originalUrl = v;
  }

  public String getShortCode() {
    return shortCode;
  }

  public void setShortCode(String v) {
    shortCode = v;
  }

  public boolean isCustomAlias() {
    return customAlias;
  }

  public void setCustomAlias(boolean v) {
    customAlias = v;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getExpiresAt() {
    return expiresAt;
  }

  public void setExpiresAt(Instant v) {
    expiresAt = v;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean v) {
    active = v;
  }

  public long getTotalClicks() {
    return totalClicks;
  }

  public void setTotalClicks(long v) {
    totalClicks = v;
  }

  public String status() {
    if (expiresAt != null && !expiresAt.isAfter(Instant.now())) return "EXPIRED";
    return active ? "ACTIVE" : "DISABLED";
  }
}
