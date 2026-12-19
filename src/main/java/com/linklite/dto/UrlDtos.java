package com.linklite.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;

public class UrlDtos {
  public record CreateRequest(
      @NotBlank @Size(max = 2048) String originalUrl,
      @Size(min = 3, max = 30) String alias,
      Instant expiresAt) {}

  public record UpdateRequest(@NotBlank @Size(max = 2048) String originalUrl, Instant expiresAt) {}

  public record StatusRequest(boolean active) {}

  /** A null expiresAt means the reactivated link will not expire automatically. */
  public record ReactivateRequest(Instant expiresAt) {}

  public record UrlResponse(
      String id,
      String originalUrl,
      String shortCode,
      String shortUrl,
      Instant createdAt,
      Instant expiresAt,
      long totalClicks,
      String status,
      boolean customAlias) {}
}
