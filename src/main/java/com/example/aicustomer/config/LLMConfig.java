package com.example.aicustomer.config;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Duration;

@Configuration
public class LLMConfig {

    @Bean
    public ChatLanguageModel chatLanguageModel(DeepSeekConfig deepSeekConfig) {
        // DeepSeek 兼容 OpenAI 的接口
        return OpenAiChatModel.builder()
                .apiKey(deepSeekConfig.getApiKey())
                .baseUrl(deepSeekConfig.getBaseUrl())
                .modelName(deepSeekConfig.getModel())
                .temperature(deepSeekConfig.getTemperature())
                .timeout(Duration.ofSeconds(60))
                .logRequests(true)   // 开发时开启，方便调试
                .logResponses(true)  // 开发时开启
                .build();
    }
}