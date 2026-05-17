package com.explorenext.trip.security;

import com.explorenext.trip.config.AppProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtTokenProviderTest {

    private static final String SECRET = "gJhtnBIe+prcgMAeoL9IDGAYJJvoHg3xiF0EaGX2DKE=";

  @Test
  void validatesTokenSignedWithSameSecret() {
    AppProperties props = new AppProperties();
    props.getJwt().setSecret(SECRET);
    JwtTokenProvider provider = new JwtTokenProvider(props);

    String token =
        "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJlMWZjZmNkOC0yOTAyLTRkOGMtYmFmYS1kMzFiNWMxNmRkZWUiLCJlbWFpbCI6InV0NjA2MDEwQGdtYWlsLmNvbSIsInJvbGVzIjpbIlNVQlNDUklCRURfVVNFUiJdLCJzZXNzaW9uSWQiOiI4Y2FjNzkzMS02NjQ1LTQwM2QtYTViOS0xMTNlODRhNjc2NjUiLCJpYXQiOjE3NzkwMjA0MzQsImV4cCI6MTc3OTAyMTMzNH0.mtSMqYPluWKFmE0cJWHl5e61D4BTeaDwu_4Zi8AzL2U";

    assertTrue(provider.validate(token), "Token must validate when JWT_SECRET matches auth-service");
  }
}
