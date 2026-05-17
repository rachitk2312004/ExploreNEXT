package com.explorenext.social.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class AdminAnalyticsResponse {
  private String period;
  private Map<String, Object> metrics;
  private Map<String, Object> liveCounts;
}
