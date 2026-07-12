package com.explorenext.trip.ai.providers;

import com.explorenext.trip.ai.enums.AiProviderType;
import com.explorenext.trip.ai.spi.AiCompletionRequest;
import com.explorenext.trip.ai.spi.AiProvider;
import com.explorenext.trip.config.AppProperties;
import com.explorenext.trip.exception.TripException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.concurrent.TimeoutException;

/**
 * OpenAI Chat Completions provider. Credentials and model come from server config only.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OpenAiProvider implements AiProvider {
    private final AppProperties appProperties;
    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    @Override
    public AiProviderType providerType() {
        return AiProviderType.OPENAI;
    }

    @Override
    public String complete(AiCompletionRequest request) {
        AppProperties.OpenAiProperties openai = appProperties.getAi().getOpenai();
        if (!openai.isConfigured()) {
            throw new TripException(
                    "AI provider is not configured",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI_UNAVAILABLE");
        }

        int maxTokens = request.maxTokens() > 0
                ? Math.min(request.maxTokens(), appProperties.getAi().getMaxTokens())
                : appProperties.getAi().getMaxTokens();
        Duration timeout = Duration.ofMillis(Math.max(1000, appProperties.getAi().getTimeoutMs()));

        try {
            ObjectNode body = objectMapper.createObjectNode();
            body.put("model", openai.getModel());
            body.put("max_tokens", maxTokens);
            ArrayNode messages = body.putArray("messages");
            if (request.systemPrompt() != null && !request.systemPrompt().isBlank()) {
                ObjectNode system = messages.addObject();
                system.put("role", "system");
                system.put("content", request.systemPrompt());
            }
            ObjectNode user = messages.addObject();
            user.put("role", "user");
            user.put("content", request.userPrompt() != null ? request.userPrompt() : "");

            String baseUrl = trimTrailingSlash(openai.getBaseUrl());
            JsonNode root = webClientBuilder.build()
                    .post()
                    .uri(baseUrl + "/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + openai.getApiKey())
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .timeout(timeout)
                    .retryWhen(Retry.backoff(1, Duration.ofMillis(400))
                            .filter(this::isRetryable)
                            .onRetryExhaustedThrow((spec, signal) -> signal.failure()))
                    .block();

            if (root == null) {
                throw new TripException(
                        "AI provider returned an empty response",
                        HttpStatus.BAD_GATEWAY,
                        "AI_INVALID_RESPONSE");
            }
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            if (content.isMissingNode() || content.isNull() || content.asText().isBlank()) {
                throw new TripException(
                        "AI provider returned an invalid response",
                        HttpStatus.BAD_GATEWAY,
                        "AI_INVALID_RESPONSE");
            }
            return content.asText();
        } catch (TripException ex) {
            throw ex;
        } catch (WebClientResponseException.TooManyRequests ex) {
            throw new TripException(
                    "AI provider rate limit exceeded. Please try again shortly.",
                    HttpStatus.TOO_MANY_REQUESTS,
                    "AI_RATE_LIMITED");
        } catch (WebClientResponseException ex) {
            log.warn("OpenAI HTTP {}: {}", ex.getStatusCode().value(), ex.getResponseBodyAsString());
            throw new TripException(
                    "AI provider request failed",
                    HttpStatus.BAD_GATEWAY,
                    "AI_UNAVAILABLE");
        } catch (Exception ex) {
            if (isTimeout(ex)) {
                throw new TripException(
                        "AI provider timed out",
                        HttpStatus.GATEWAY_TIMEOUT,
                        "AI_TIMEOUT");
            }
            log.warn("OpenAI call failed: {}", ex.toString());
            throw new TripException(
                    "AI provider is temporarily unavailable",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI_UNAVAILABLE");
        }
    }

    private boolean isRetryable(Throwable t) {
        if (t instanceof WebClientResponseException.TooManyRequests) {
            return true;
        }
        if (t instanceof WebClientResponseException w && w.getStatusCode().is5xxServerError()) {
            return true;
        }
        return t instanceof WebClientRequestException;
    }

    private static boolean isTimeout(Throwable t) {
        Throwable cur = t;
        while (cur != null) {
            if (cur instanceof TimeoutException || cur instanceof java.util.concurrent.TimeoutException) {
                return true;
            }
            String name = cur.getClass().getName();
            if (name.contains("Timeout") || name.contains("ReadTimeout")) {
                return true;
            }
            cur = cur.getCause();
        }
        return false;
    }

    private static String trimTrailingSlash(String url) {
        if (url == null || url.isBlank()) {
            return "https://api.openai.com/v1";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
