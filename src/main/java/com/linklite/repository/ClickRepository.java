package com.linklite.repository;

import com.linklite.model.ClickEvent;
import java.util.*;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ClickRepository extends MongoRepository<ClickEvent, String> {
  List<ClickEvent> findByUrlIdOrderByClickedAtDesc(String urlId);

  long countByUrlId(String urlId);

  List<ClickEvent> findByUrlIdIn(Collection<String> ids);
}
