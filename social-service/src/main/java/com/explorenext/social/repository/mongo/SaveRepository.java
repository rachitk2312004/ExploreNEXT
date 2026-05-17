package com.explorenext.social.repository.mongo;

import com.explorenext.social.document.Save;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;
import java.util.UUID;

public interface SaveRepository extends MongoRepository<Save, String> {
    Optional<Save> findByUserIdAndPostId(UUID userId, String postId);
    boolean existsByUserIdAndPostId(UUID userId, String postId);
}
