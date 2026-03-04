package com.example.aicustomer.controller;

import com.example.aicustomer.service.AgentService;
import com.example.aicustomer.service.tool.TicketTool;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/agent")
@Slf4j
public class AgentController {

    private final AgentService agentService;
    private final TicketTool ticketTool;

    public AgentController(AgentService agentService, TicketTool ticketTool) {
        this.agentService = agentService;
        this.ticketTool = ticketTool;
    }

    /**
     * Agent 对话
     */
    @PostMapping("/chat")
    public Map<String, Object> chat(@RequestBody AgentRequest request) {
        log.info("Agent请求: {}", request);
        
        Map<String, Object> response = new HashMap<>();
        
        try {
            String sessionId = request.getSessionId();
            if (sessionId == null || sessionId.isEmpty()) {
                sessionId = "agent-" + System.currentTimeMillis();
            }
            String userId = request.getUserId() != null ? request.getUserId() : "anonymous";
            String userName = request.getUserName() != null ? request.getUserName() : "用户";

            // String answer = agentService.chat(sessionId, request.getMessage());
            String answer = agentService.chatWithUser(
                sessionId, userId, userName, request.getMessage()
            );
            
            response.put("success", true);
            response.put("sessionId", sessionId);
            response.put("answer", answer);
            
        } catch (Exception e) {
            log.error("Agent处理失败", e);
            response.put("success", false);
            response.put("message", e.getMessage());
        }
        
        return response;
    }

    /**
     * 查询工单状态
     */
    @GetMapping("/ticket/{ticketId}")
    public Map<String, Object> queryTicket(@PathVariable String ticketId) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            String result = ticketTool.queryTicket(ticketId);
            response.put("success", true);
            response.put("result", result);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
        }
        
        return response;
    }

    /**
     * 获取所有工具列表
     */
    @GetMapping("/tools")
    public Map<String, Object> getTools() {
        Map<String, Object> response = new HashMap<>();
        response.put("tools", agentService.getClass()); // 简化
        return response;
    }

    @Data
    public static class AgentRequest {
        private String sessionId;
        private String userId;
        private String userName;
        private String message;
    }
}