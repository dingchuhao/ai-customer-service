package com.example.aicustomer.service;

import com.example.aicustomer.entity.ChatMessage;
import com.example.aicustomer.entity.DocumentChunk;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.output.Response;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class AIService {

    private final ChatLanguageModel chatModel;
    private final ChatSessionService sessionService;
    private final VectorStoreService vectorStoreService;

    public AIService(ChatLanguageModel chatModel, ChatSessionService sessionService,VectorStoreService vectorStoreService) {
        this.chatModel = chatModel;
        this.sessionService = sessionService;
        this.vectorStoreService = vectorStoreService;
    }

    public String chat(String sessionId, String message) {
        log.info("========== 开始处理会话[{}] ==========", sessionId);
        log.info("用户消息: {}", message);
        
        // 1. 保存用户消息
        sessionService.addMessage(sessionId, "user", message);

        // 2. 检索相关知识
        List<DocumentChunk> relevantDocs = vectorStoreService.search(message, 3);

        // 3. 构建增强的提示词
        String enhancedPrompt = buildEnhancedPrompt(message, relevantDocs);
        log.info("增强后的提示词: {}", enhancedPrompt);
        
        // 2. 获取会话历史
        List<ChatMessage> history = sessionService.getMessages(sessionId);
        log.info("会话历史共 {} 条消息", history.size());
        
        // 3. 转换为LangChain4j消息格式
        List<dev.langchain4j.data.message.ChatMessage> messages = history.stream()
            .map(msg -> {
                log.debug("转换消息: role={}, content={}", msg.getRole(), msg.getContent());
                switch (msg.getRole()) {
                    case "system":
                        return new SystemMessage(msg.getContent());
                    case "user":
                        return new UserMessage(msg.getContent());
                    case "assistant":
                        return new AiMessage(msg.getContent());
                    default:
                        return new UserMessage(msg.getContent());
                }
            })
            .collect(Collectors.toList());
        
        log.info("发送给模型的请求消息数: {}", messages.size());
        
        // 4. 调用模型
        long start = System.currentTimeMillis();
        try {
            Response<AiMessage> response = chatModel.generate(messages);
            long duration = System.currentTimeMillis() - start;
            
            String answer = response.content().text();
            log.info("AI回复耗时: {}ms", duration);
            log.info("AI回复内容: {}", answer);
            
            // 5. 保存AI回复
            sessionService.addMessage(sessionId, "assistant", answer);
            
            return answer;
            
        } catch (Exception e) {
            log.error("调用AI模型失败", e);
            throw new RuntimeException("AI服务暂时不可用", e);
        } finally {
            log.info("========== 会话[{}]处理完成 ==========", sessionId);
        }
    }
    /**
     * 构建增强的提示词（把知识库内容加进去）
     */
    private String buildEnhancedPrompt(String userMessage, List<DocumentChunk> relevantDocs) {
        if (relevantDocs.isEmpty()) {
            return userMessage;
        }
        
        StringBuilder context = new StringBuilder();
        context.append("基于以下知识库内容回答用户问题。如果知识库中没有相关信息，请如实告知。\n\n");
        context.append("【知识库内容】\n");
        
        for (int i = 0; i < relevantDocs.size(); i++) {
            DocumentChunk doc = relevantDocs.get(i);
            context.append("--- 参考资料 ").append(i + 1).append(" ---\n");
            context.append("来源: ").append(doc.getDocumentName()).append("\n");
            context.append(doc.getContent()).append("\n\n");
        }
        
        context.append("【用户问题】\n").append(userMessage).append("\n\n");
        context.append("【你的回答】");
        
        return context.toString();
    }
    
    public String chat(String message) {
        String sessionId = sessionService.createSession();
        return chat(sessionId, message);
    }
}