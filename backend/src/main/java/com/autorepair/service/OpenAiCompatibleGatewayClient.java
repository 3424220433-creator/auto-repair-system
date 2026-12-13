package com.autorepair.service;

import com.autorepair.common.BusinessException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Calls an OpenAI-compatible Chat Completions endpoint using AI_API_KEY from environment variables.
 */
@Component
public class OpenAiCompatibleGatewayClient implements AiGatewayClient {
    private final ObjectMapper objectMapper;
    private final boolean enabled;
    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final Duration timeout;
    private final HttpClient httpClient;

    public OpenAiCompatibleGatewayClient(ObjectMapper objectMapper,
                                         @Value("${app.ai.enabled:false}") boolean enabled,
                                         @Value("${app.ai.base-url:https://api.openai.com/v1}") String baseUrl,
                                         @Value("${app.ai.api-key:}") String apiKey,
                                         @Value("${app.ai.model:gpt-4o-mini}") String model,
                                         @Value("${app.ai.timeout-seconds:15}") long timeoutSeconds) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.baseUrl = baseUrl == null ? "" : baseUrl.replaceAll("/+$", "");
        this.apiKey = apiKey;
        this.model = model;
        this.timeout = Duration.ofSeconds(Math.max(3L, timeoutSeconds));
        this.httpClient = HttpClient.newBuilder().connectTimeout(this.timeout).build();
    }

    @Override
    public boolean isConfigured() {
        return enabled && StringUtils.hasText(apiKey) && StringUtils.hasText(baseUrl);
    }

    @Override
    public String chat(String systemPrompt, String userPrompt) {
        if (!isConfigured()) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "AI 大模型服务未启用");
        }
        try {
            String requestBody = objectMapper.writeValueAsString(Map.of(
                    "model", model,
                    "temperature", 0.2,
                    "messages", List.of(
                            Map.of("role", "system", "content", systemPrompt),
                            Map.of("role", "user", "content", userPrompt)
                    )
            ));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "AI 服务响应异常（HTTP " + response.statusCode() + "）");
            }
            JsonNode root = objectMapper.readTree(response.body());
            String content = root.at("/choices/0/message/content").asText();
            if (!StringUtils.hasText(content)) {
                throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "AI 服务未返回有效内容");
            }
            return content.trim();
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, "调用 AI 服务失败：" + ex.getMessage());
        }
    }
}
