package com.explorenext.auth.security;

import com.explorenext.auth.config.AppProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class ClientIpResolverTest {

    private AppProperties appProperties;
    private ClientIpResolver resolver;

    @BeforeEach
    void setUp() {
        appProperties = new AppProperties();
        resolver = new ClientIpResolver(appProperties);
    }

    @Test
    void ignoresSpoofedForwardedHeaderWhenProxyTrustDisabled() {
        appProperties.getTrustedProxy().setEnabled(false);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.10");
        request.addHeader("X-Forwarded-For", "1.2.3.4");

        assertThat(resolver.resolve(request)).isEqualTo("203.0.113.10");
    }

    @Test
    void honorsForwardedHeaderOnlyFromTrustedPeer() {
        appProperties.getTrustedProxy().setEnabled(true);
        appProperties.getTrustedProxy().setTrustedProxies("10.0.0.0/8,127.0.0.1");

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.5");
        request.addHeader("X-Forwarded-For", "198.51.100.20, 10.0.0.5");

        assertThat(resolver.resolve(request)).isEqualTo("198.51.100.20");
    }

    @Test
    void untrustedPeerCannotSpoofViaForwardedHeader() {
        appProperties.getTrustedProxy().setEnabled(true);
        appProperties.getTrustedProxy().setTrustedProxies("10.0.0.0/8");

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.99");
        request.addHeader("X-Forwarded-For", "1.1.1.1");

        assertThat(resolver.resolve(request)).isEqualTo("203.0.113.99");
    }
}
