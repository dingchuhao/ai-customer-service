package com.example.aicustomer.service;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class UserMemoryService {

    // 用户偏好存储
    private final Map<String, UserProfile> userProfiles = new ConcurrentHashMap<>();
    
    // 对话历史摘要
    private final Map<String, List<ConversationSummary>> conversationSummaries = new ConcurrentHashMap<>();

    @Data
    public static class UserProfile {
        private String userId;
        private String userName;
        private List<String> preferences = new ArrayList<>();      // 偏好列表
        private Map<String, String> attributes = new HashMap<>();  // 属性键值对
        private List<String> frequentlyAsked = new ArrayList<>();  // 常问问题
        private LocalDateTime firstSeen;
        private LocalDateTime lastSeen;
        private int totalInteractions;
        
        // 情绪分析（简单统计）
        private int positiveCount;
        private int negativeCount;
    }

    @Data
    public static class ConversationSummary {
        private String summary;
        private List<String> topics;
        private List<String> toolsUsed;
        private LocalDateTime time;
        private int messageCount;
    }

    /**
     * 获取或创建用户档案
     */
    public UserProfile getOrCreateProfile(String userId, String userName) {
        return userProfiles.computeIfAbsent(userId, k -> {
            UserProfile profile = new UserProfile();
            profile.setUserId(userId);
            profile.setUserName(userName != null ? userName : "用户" + userId.substring(0, 4));
            profile.setFirstSeen(LocalDateTime.now());
            profile.setLastSeen(LocalDateTime.now());
            log.info("创建新用户档案: {}", profile.getUserName());
            return profile;
        });
    }

    /**
     * 记录用户偏好
     */
    public void recordPreference(String userId, String preference) {
        UserProfile profile = userProfiles.get(userId);
        if (profile != null) {
            if (!profile.getPreferences().contains(preference)) {
                profile.getPreferences().add(preference);
                log.info("记录用户偏好 [{}]: {}", userId, preference);
            }
            profile.setLastSeen(LocalDateTime.now());
            profile.setTotalInteractions(profile.getTotalInteractions() + 1);
        }
    }

    /**
     * 记录用户属性
     */
    public void recordAttribute(String userId, String key, String value) {
        UserProfile profile = userProfiles.get(userId);
        if (profile != null) {
            profile.getAttributes().put(key, value);
            profile.setLastSeen(LocalDateTime.now());
            log.info("记录用户属性 [{}]: {}={}", userId, key, value);
        }
    }

    /**
     * 记录对话摘要
     */
    public void recordConversation(String userId, String summary, 
                                   List<String> topics, List<String> toolsUsed) {
        List<ConversationSummary> summaries = conversationSummaries
            .computeIfAbsent(userId, k -> new ArrayList<>());
        
        ConversationSummary cs = new ConversationSummary();
        cs.setSummary(summary);
        cs.setTopics(topics);
        cs.setToolsUsed(toolsUsed);
        cs.setTime(LocalDateTime.now());
        cs.setMessageCount(1); // 简化，实际可以统计
        
        summaries.add(cs);
        
        // 保留最近10条摘要
        if (summaries.size() > 10) {
            summaries.remove(0);
        }
        
        // 更新用户档案
        UserProfile profile = userProfiles.get(userId);
        if (profile != null) {
            profile.setLastSeen(LocalDateTime.now());
            profile.setTotalInteractions(profile.getTotalInteractions() + 1);
        }
    }

    /**
     * 获取用户上下文提示
     */
    public String getUserContextPrompt(String userId) {
        UserProfile profile = userProfiles.get(userId);
        if (profile == null) {
            return "";
        }
        
        StringBuilder context = new StringBuilder();
        context.append("【用户上下文信息】\n");
        
        // 基本信息
        context.append("用户名称：").append(profile.getUserName()).append("\n");
        context.append("对话次数：").append(profile.getTotalInteractions()).append("\n");
        
        // 偏好
        if (!profile.getPreferences().isEmpty()) {
            context.append("用户偏好：").append(String.join("、", profile.getPreferences())).append("\n");
        }
        
        // 属性
        if (!profile.getAttributes().isEmpty()) {
            context.append("用户信息：\n");
            profile.getAttributes().forEach((k, v) -> 
                context.append("  - ").append(k).append("：").append(v).append("\n"));
        }
        
        // 最近话题
        List<ConversationSummary> recent = conversationSummaries.getOrDefault(userId, new ArrayList<>());
        if (!recent.isEmpty()) {
            context.append("最近讨论的话题：\n");
            recent.stream()
                .limit(3)
                .forEach(s -> context.append("  - ").append(s.getSummary()).append("\n"));
        }
        
        return context.toString();
    }

    /**
     * 分析情绪（简单实现）
     */
    public void analyzeSentiment(String userId, String message) {
        UserProfile profile = userProfiles.get(userId);
        if (profile == null) return;
        
        // 简单关键词分析
        String lowerMsg = message.toLowerCase();
        if (lowerMsg.contains("谢谢") || lowerMsg.contains("很棒") || 
            lowerMsg.contains("好用") || lowerMsg.contains("感谢")) {
            profile.setPositiveCount(profile.getPositiveCount() + 1);
        } else if (lowerMsg.contains("错误") || lowerMsg.contains("不行") || 
                   lowerMsg.contains("不好") || lowerMsg.contains("投诉")) {
            profile.setNegativeCount(profile.getNegativeCount() + 1);
        }
    }

    /**
     * 获取用户情绪摘要
     */
    public String getSentimentSummary(String userId) {
        UserProfile profile = userProfiles.get(userId);
        if (profile == null) return "暂无数据";
        
        int total = profile.getPositiveCount() + profile.getNegativeCount();
        if (total == 0) return "中性";
        
        double positiveRatio = profile.getPositiveCount() * 100.0 / total;
        if (positiveRatio > 70) return "非常满意";
        if (positiveRatio > 50) return "基本满意";
        if (positiveRatio > 30) return "中性";
        return "需要关注";
    }
}