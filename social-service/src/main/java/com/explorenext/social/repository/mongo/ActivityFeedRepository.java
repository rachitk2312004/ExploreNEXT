package com.explorenext.social.repository.mongo;

import com.explorenext.social.document.ActivityFeed;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.UUID;

public interface ActivityFeedRepository extends MongoRepository<ActivityFeed, String> {
    List<ActivityFeed> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable pageable);
}
