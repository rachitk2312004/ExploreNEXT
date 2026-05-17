package com.explorenext.social.repository.mongo;

import com.explorenext.social.document.SaveCollection;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.UUID;

public interface SaveCollectionRepository extends MongoRepository<SaveCollection, String> {
    List<SaveCollection> findByUserId(UUID userId);
}
