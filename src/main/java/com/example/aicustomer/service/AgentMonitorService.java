package com.example.aicustomer.service;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
@Slf4j
public class AgentMonitorService {

    // 工具调用统计
    private final Map<String, ToolStats> toolStats = new ConcurrentHashMap<>();
    
    // 会话统计
    private final Map<String, SessionStats> sessionStats = new ConcurrentHashMap<>();
    
    // 错误日志
    private final List<ErrorLog> errorLogs = new ArrayList<>();

    @Data
    public static class ToolStats {
        private String toolName;
        private AtomicLong callCount = new AtomicLong(0);
        private AtomicLong successCount = new AtomicLong(0);
        private AtomicLong failCount = new AtomicLong(0);
        private List<Long> responseTimes = new ArrayList<>(); // 最近10次响应时间
        private LocalDateTime lastCallTime;
    }

    @Data
    public static class SessionStats {
        private String sessionId;
        private AtomicLong messageCount = new AtomicLong(0);
        private AtomicLong toolCallCount = new AtomicLong(0);
        private LocalDateTime startTime;
        private LocalDateTime lastActiveTime;
        private List<String> toolsUsed = new ArrayList<>();
    }

    @Data
    public static class ErrorLog {
        private String id;
        private LocalDateTime time;
        private String toolName;
        private String input;
        private String error;
        private String sessionId;
    }

    /**
     * 记录工具调用
     */
    public void recordToolCall(String toolName, long responseTime, 
                               boolean success, String sessionId) {
        ToolStats stats = toolStats.computeIfAbsent(toolName, 
            k -> new ToolStats());
        
        stats.setToolName(toolName);
        stats.getCallCount().incrementAndGet();
        if (success) {
            stats.getSuccessCount().incrementAndGet();
        } else {
            stats.getFailCount().incrementAndGet();
        }
        
        List<Long> times = stats.getResponseTimes();
        times.add(responseTime);
        if (times.size() > 10) {
            times.remove(0);
        }
        
        stats.setLastCallTime(LocalDateTime.now());
        
        // 记录会话统计
        SessionStats sessionStat = sessionStats.computeIfAbsent(sessionId,
            k -> {
                SessionStats s = new SessionStats();
                s.setSessionId(sessionId);
                s.setStartTime(LocalDateTime.now());
                return s;
            });
        
        sessionStat.setLastActiveTime(LocalDateTime.now());
        sessionStat.getToolCallCount().incrementAndGet();
        if (!sessionStat.getToolsUsed().contains(toolName)) {
            sessionStat.getToolsUsed().add(toolName);
        }
    }

    /**
     * 记录错误
     */
    public void recordError(String toolName, String input, 
                            String error, String sessionId) {
        ErrorLog log = new ErrorLog();
        log.setId(UUID.randomUUID().toString());
        log.setTime(LocalDateTime.now());
        log.setToolName(toolName);
        log.setInput(input);
        log.setError(error);
        log.setSessionId(sessionId);
        
        errorLogs.add(log);
        
        // 保留最近100条错误
        if (errorLogs.size() > 100) {
            errorLogs.remove(0);
        }
    }

    /**
     * 记录消息
     */
    public void recordMessage(String sessionId) {
        SessionStats stats = sessionStats.computeIfAbsent(sessionId,
            k -> {
                SessionStats s = new SessionStats();
                s.setSessionId(sessionId);
                s.setStartTime(LocalDateTime.now());
                return s;
            });
        
        stats.getMessageCount().incrementAndGet();
        stats.setLastActiveTime(LocalDateTime.now());
    }

    /**
     * 获取工具统计
     */
    public List<Map<String, Object>> getToolStats() {
        List<Map<String, Object>> result = new ArrayList<>();
        
        for (ToolStats stats : toolStats.values()) {
            Map<String, Object> item = new HashMap<>();
            item.put("toolName", stats.getToolName());
            item.put("callCount", stats.getCallCount().get());
            item.put("successCount", stats.getSuccessCount().get());
            item.put("failCount", stats.getFailCount().get());
            
            double successRate = stats.getCallCount().get() > 0 ?
                (stats.getSuccessCount().get() * 100.0 / stats.getCallCount().get()) : 0;
            item.put("successRate", Math.round(successRate * 10) / 10.0);
            
            OptionalDouble avgTime = stats.getResponseTimes().stream()
                .mapToLong(Long::longValue)
                .average();
            item.put("avgResponseTime", avgTime.orElse(0));
            
            result.add(item);
        }
        
        return result;
    }

    /**
     * 获取会话统计
     */
    public Map<String, Object> getSessionStats() {
        Map<String, Object> stats = new HashMap<>();
        
        int activeSessions = (int) sessionStats.values().stream()
            .filter(s -> s.getLastActiveTime()
                .isAfter(LocalDateTime.now().minusMinutes(30)))
            .count();
        
        stats.put("totalSessions", sessionStats.size());
        stats.put("activeSessions", activeSessions);
        stats.put("totalMessages", sessionStats.values().stream()
            .mapToLong(s -> s.getMessageCount().get())
            .sum());
        stats.put("totalToolCalls", sessionStats.values().stream()
            .mapToLong(s -> s.getToolCallCount().get())
            .sum());
        
        return stats;
    }

    /**
     * 获取最近错误
     */
    public List<ErrorLog> getRecentErrors(int limit) {
        return errorLogs.stream()
            .sorted((a, b) -> b.getTime().compareTo(a.getTime()))
            .limit(limit)
            .toList();
    }
}