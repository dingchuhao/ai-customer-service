package com.example.aicustomer.controller;

import com.example.aicustomer.service.AgentMonitorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/monitor")
@Slf4j
public class MonitorController {

    private final AgentMonitorService monitorService;

    public MonitorController(AgentMonitorService monitorService) {
        this.monitorService = monitorService;
    }

    @GetMapping("/tools")
    public Map<String, Object> getToolStats() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", monitorService.getToolStats());
        return response;
    }

    @GetMapping("/sessions")
    public Map<String, Object> getSessionStats() {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", monitorService.getSessionStats());
        return response;
    }

    @GetMapping("/errors")
    public Map<String, Object> getRecentErrors(@RequestParam(defaultValue = "10") int limit) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("data", monitorService.getRecentErrors(limit));
        return response;
    }
}