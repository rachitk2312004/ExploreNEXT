package com.explorenext.social.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class CommentResponse {
  private String id;
  private String postId;
  private UUID userId;
  private String authorName;
  private String content;
  private String parentId;
  private long likeCount;
  private Instant createdAt;
  private List<CommentResponse> replies;
}
