package com.linklite;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import com.linklite.model.ShortUrl;
import java.time.Instant;
import com.linklite.repository.ClickRepository;
import com.linklite.repository.ShortUrlRepository;
import com.linklite.service.UrlService;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class LinkLiteApplicationTests {
  @Test
  void acceptsHttpAndHttpsUrls() {
    var service =
        new UrlService(
            mock(ShortUrlRepository.class), mock(ClickRepository.class), "http://localhost:8080");
    service.validateUrl("https://example.com/path");
    service.validateUrl("http://example.com");
  }

  @Test
  void rejectsNonHttpSchemes() {
    var service =
        new UrlService(
            mock(ShortUrlRepository.class), mock(ClickRepository.class), "http://localhost:8080");
    assertThrows(ResponseStatusException.class, () -> service.validateUrl("javascript:alert(1)"));
  }

  @Test
  void rejectsMalformedUrls() {
    var service =
        new UrlService(
            mock(ShortUrlRepository.class), mock(ClickRepository.class), "http://localhost:8080");
    assertThrows(ResponseStatusException.class, () -> service.validateUrl("not-a-url"));
  }
}
