package com.example.aicustomer.controller;

import com.example.aicustomer.service.AIService;
import com.example.aicustomer.service.ChatSessionService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/ai")
@Slf4j
public class AIController {

    private final AIService aiService;
    private final ChatSessionService sessionService;

    public AIController(AIService aiService, ChatSessionService sessionService) {
        this.aiService = aiService;
        this.sessionService = sessionService;
    }

    /**
     * 带会话的聊天
     */
    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        log.info("收到聊天请求: sessionId={}, message={}", 
            request.getSessionId(), request.getMessage());
        
        // 如果没有sessionId，创建新会话
        String sessionId = request.getSessionId();
        if (sessionId == null || !sessionService.sessionExists(sessionId)) {
            sessionId = sessionService.createSession();
            log.info("创建新会话: {}", sessionId);
        }
        
        long start = System.currentTimeMillis();
        String answer = aiService.chat(sessionId, request.getMessage());
        long duration = System.currentTimeMillis() - start;
        
        log.info("会话[{}] 总耗时: {}ms", sessionId, duration);
        
        return new ChatResponse(sessionId, answer, duration);
    }

    /**
     * 获取会话历史
     */
    @GetMapping("/history/{sessionId}")
    public HistoryResponse getHistory(@PathVariable String sessionId) {
        if (!sessionService.sessionExists(sessionId)) {
            throw new RuntimeException("会话不存在");
        }
        
        var messages = sessionService.getMessages(sessionId);
        return new HistoryResponse(sessionId, messages);
    }

    /**
     * 清空会话
     */
    @DeleteMapping("/session/{sessionId}")
    public void clearSession(@PathVariable String sessionId) {
        sessionService.clearSession(sessionId);
    }

    @Data
    public static class ChatRequest {
        private String sessionId;  // 可选，如果不传则创建新会话
        private String message;
    }

    @Data
    public static class ChatResponse {
        private final String sessionId;
        private final String answer;
        private final long duration;
    }

    @Data
    public static class HistoryResponse {
        private final String sessionId;
        private final List<?> messages;
    }
}