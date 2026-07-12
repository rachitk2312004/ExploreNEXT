package com.explorenext.trip.ai.providers;

import com.explorenext.trip.ai.spi.AiCompletionRequest;
import com.explorenext.trip.config.AppProperties;
import com.explorenext.trip.exception.TripException;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class OpenAiProviderTest {

    private MockWebServer server;
    private OpenAiProvider provider;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        AppProperties props = new AppProperties();
        props.getAi().setTimeoutMs(3000);
        props.getAi().setMaxTokens(256);
        props.getAi().getOpenai().setApiKey("sk-test");
        props.getAi().getOpenai().setBaseUrl(server.url("/v1").toString().replaceAll("/$", ""));
        props.getAi().getOpenai().setModel("gpt-4o-mini");
        provider = new OpenAiProvider(props, WebClient.builder(), new ObjectMapper());
    }

    @AfterEach
    void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    void complete_success() {
        server.enqueue(new MockResponse()
                .setBody("""
                        {"choices":[{"message":{"content":"{\\"destination\\":\\"Goa\\"}"}}]}
                        """)
                .addHeader("Content-Type", "application/json"));
        String out = provider.complete(new AiCompletionRequest("sys", "user", 100));
        assertTrue(out.contains("Goa"));
    }

    @Test
    void complete_rateLimited() {
        server.enqueue(new MockResponse().setResponseCode(429).setBody("rate"));
        server.enqueue(new MockResponse().setResponseCode(429).setBody("rate"));
        TripException ex = assertThrows(TripException.class,
                () -> provider.complete(new AiCompletionRequest("s", "u", 50)));
        assertEquals("AI_RATE_LIMITED", ex.getErrorCode());
    }

    @Test
    void complete_malformedResponse() {
        server.enqueue(new MockResponse()
                .setBody("{\"choices\":[]}")
                .addHeader("Content-Type", "application/json"));
        TripException ex = assertThrows(TripException.class,
                () -> provider.complete(new AiCompletionRequest("s", "u", 50)));
        assertEquals("AI_INVALID_RESPONSE", ex.getErrorCode());
    }

    @Test
    void complete_missingApiKey() {
        AppProperties props = new AppProperties();
        props.getAi().getOpenai().setApiKey("");
        OpenAiProvider broken = new OpenAiProvider(props, WebClient.builder(), new ObjectMapper());
        TripException ex = assertThrows(TripException.class,
                () -> broken.complete(new AiCompletionRequest("s", "u", 50)));
        assertEquals("AI_UNAVAILABLE", ex.getErrorCode());
    }

    @Test
    void complete_timeout() {
        server.enqueue(new MockResponse()
                .setBody("{}")
                .setBodyDelay(5, TimeUnit.SECONDS)
                .addHeader("Content-Type", "application/json"));
        AppProperties props = new AppProperties();
        props.getAi().setTimeoutMs(200);
        props.getAi().getOpenai().setApiKey("sk-test");
        props.getAi().getOpenai().setBaseUrl(server.url("/v1").toString().replaceAll("/$", ""));
        OpenAiProvider slow = new OpenAiProvider(props, WebClient.builder(), new ObjectMapper());
        TripException ex = assertThrows(TripException.class,
                () -> slow.complete(new AiCompletionRequest("s", "u", 50)));
        assertTrue(
                "AI_TIMEOUT".equals(ex.getErrorCode()) || "AI_UNAVAILABLE".equals(ex.getErrorCode()),
                ex.getErrorCode());
    }
}
