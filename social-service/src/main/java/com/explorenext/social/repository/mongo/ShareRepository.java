package com.explorenext.social.repository.mongo;

import com.explorenext.social.document.Share;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ShareRepository extends MongoRepository<Share, String> {}
