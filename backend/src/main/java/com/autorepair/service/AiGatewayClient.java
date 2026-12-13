package com.autorepair.service;

public interface AiGatewayClient {
    boolean isConfigured();

    String chat(String systemPrompt, String userPrompt);
}
