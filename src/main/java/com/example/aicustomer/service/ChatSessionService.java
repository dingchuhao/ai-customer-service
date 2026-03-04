package com.example.aicustomer.service;

import com.example.aicustomer.entity.ChatMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class ChatSessionService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    // 会话过期时间：1小时
    private static final long SESSION_TIMEOUT = 60;
    private static final TimeUnit TIME_UNIT = TimeUnit.MINUTES;
    
    // 每个会话保存的最大消息数
    private static final int MAX_MESSAGES = 20;
    
    /**
     * 创建新会话
     */
    public String createSession() {
        String sessionId = UUID.randomUUID().toString();
        List<ChatMessage> messages = new ArrayList<>();
        
        // 添加系统提示词（可选）
        messages.add(new ChatMessage("system", "你是一个友好的AI助手，用中文回答用户问题。"));
        
        saveMessages(sessionId, messages);
        log.info("创建新会话: {}", sessionId);
        return sessionId;
    }
    
    /**
     * 获取会话消息列表
     */
    @SuppressWarnings("unchecked")
    public List<ChatMessage> getMessages(String sessionId) {
        String key = "session:" + sessionId;
        Object value = redisTemplate.opsForValue().get(key);
        
        if (value instanceof List) {
            return (List<ChatMessage>) value;
        }
        return new ArrayList<>();
    }
    
    /**
     * 保存消息列表
     */
    public void saveMessages(String sessionId, List<ChatMessage> messages) {
        String key = "session:" + sessionId;
        redisTemplate.opsForValue().set(key, messages, SESSION_TIMEOUT, TIME_UNIT);
    }
    
    /**
     * 添加一条消息到会话
     */
    public void addMessage(String sessionId, String role, String content) {
        List<ChatMessage> messages = getMessages(sessionId);
        
        // 如果消息太多，删除最早的（不包括system消息）
        if (messages.size() >= MAX_MESSAGES) {
            // 找到第一条非system消息删除
            for (int i = 0; i < messages.size(); i++) {
                if (!"system".equals(messages.get(i).getRole())) {
                    messages.remove(i);
                    break;
                }
            }
        }
        
        messages.add(new ChatMessage(role, content));
        saveMessages(sessionId, messages);
        
        log.debug("会话 {} 添加 {} 消息: {}", sessionId, role, content);
    }
    
    /**
     * 清空会话
     */
    public void clearSession(String sessionId) {
        String key = "session:" + sessionId;
        redisTemplate.delete(key);
        log.info("清空会话: {}", sessionId);
    }
    
    /**
     * 检查会话是否存在
     */
    public boolean sessionExists(String sessionId) {
        String key = "session:" + sessionId;
        Boolean exists = redisTemplate.hasKey(key);
        return exists != null && exists;
    }
}