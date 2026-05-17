package com.explorenext.social.dto.response;

import com.explorenext.social.document.MediaItem;
import com.explorenext.social.enums.PostStatus;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class PostResponse {
  private String id;
  private UUID userId;
  private String authorName;
  private String caption;
  private List<String> hashtags;
  private List<MediaItem> media;
  private UUID taggedPlaceId;
  private String taggedPlaceName;
  private String taggedPlaceSlug;
  private long likeCount;
  private long commentCount;
  private long saveCount;
  private long shareCount;
  private double trendingScore;
  private PostStatus status;
  private Instant createdAt;
}
