package com.linklite.repository;

import com.linklite.model.ShortUrl;
import java.util.*;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ShortUrlRepository extends MongoRepository<ShortUrl, String> {
  Optional<ShortUrl> findByShortCode(String code);

  boolean existsByShortCode(String code);

  List<ShortUrl> findByOwnerIdOrderByCreatedAtDesc(String ownerId);

  Optional<ShortUrl> findByIdAndOwnerId(String id, String ownerId);

  long countByOwnerId(String ownerId);

  long countByOwnerIdAndActiveTrue(String ownerId);
}
