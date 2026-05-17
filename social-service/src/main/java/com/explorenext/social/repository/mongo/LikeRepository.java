package com.explorenext.social.repository.mongo;

import com.explorenext.social.document.Like;
import com.explorenext.social.enums.LikeTargetType;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;
import java.util.UUID;

public interface LikeRepository extends MongoRepository<Like, String> {
    Optional<Like> findByUserIdAndTargetTypeAndTargetId(UUID userId, LikeTargetType targetType, String targetId);
    boolean existsByUserIdAndTargetTypeAndTargetId(UUID userId, LikeTargetType targetType, String targetId);
}
