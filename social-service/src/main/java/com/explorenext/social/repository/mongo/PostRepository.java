package com.explorenext.social.repository.mongo;

import com.explorenext.social.document.Post;
import com.explorenext.social.enums.PostStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PostRepository extends MongoRepository<Post, String> {
    List<Post> findByStatusOrderByCreatedAtDesc(PostStatus status, Pageable pageable);
    List<Post> findByStatusAndCreatedAtBeforeOrderByCreatedAtDesc(PostStatus status, Instant cursor, Pageable pageable);
    Optional<Post> findByIdAndStatus(String id, PostStatus status);
}
