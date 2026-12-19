package com.linklite.model;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("clicks")
@CompoundIndex(name = "url_time_idx", def = "{'urlId':1,'clickedAt':-1}")
public class ClickEvent {
  @Id private String id;
  private String urlId;
  private String shortCode;
  private Instant clickedAt = Instant.now();
  private String referrer;
  private String device;
  private String browser;

  public ClickEvent() {}

  public ClickEvent(String id, String code, String ref, String device, String browser) {
    this.urlId = id;
    this.shortCode = code;
    this.referrer = ref;
    this.device = device;
    this.browser = browser;
  }

  public String getId() {
    return id;
  }

  public String getUrlId() {
    return urlId;
  }

  public String getShortCode() {
    return shortCode;
  }

  public Instant getClickedAt() {
    return clickedAt;
  }

  public String getReferrer() {
    return referrer;
  }

  public String getDevice() {
    return device;
  }

  public String getBrowser() {
    return browser;
  }
}
