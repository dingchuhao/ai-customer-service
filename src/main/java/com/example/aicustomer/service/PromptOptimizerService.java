package com.example.aicustomer.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.regex.Pattern;

@Service
@Slf4j
public class PromptOptimizerService {

    // 提示词模板库
    private final Map<String, String> promptTemplates = new HashMap<>();
    
    // 优化历史
    private final List<PromptOptimization> optimizationHistory = new ArrayList<>();

    public PromptOptimizerService() {
        initTemplates();
    }

    public static class PromptOptimization {
        private String originalPrompt;
        private String optimizedPrompt;
        private String taskType;
        private double improvement;
        private Date timestamp;
    }

    /**
     * 初始化提示词模板
     */
    private void initTemplates() {
        // 工具调用模板
        promptTemplates.put("tool_call_base", 
            "当需要使用工具时，请按以下格式输出：\n" +
            "TOOL_CALL: {工具名称}\n" +
            "TOOL_INPUT: {输入参数}\n\n" +
            "可用工具列表：\n{tools_list}"
        );

        // 复杂任务分解模板
        promptTemplates.put("task_decomposition",
            "这是一个复杂任务，需要分解成多个步骤：\n" +
            "1. 理解用户意图：{intent}\n" +
            "2. 确定需要的工具：{tools_needed}\n" +
            "3. 按顺序执行：\n{steps}\n" +
            "4. 汇总结果并回答"
        );

        // 记忆增强模板
        promptTemplates.put("memory_enhanced",
            "【用户上下文】\n{user_context}\n\n" +
            "【历史对话摘要】\n{conversation_summary}\n\n" +
            "【当前问题】\n{user_message}\n\n" +
            "请基于以上上下文回答问题。"
        );

        // 情绪识别模板
        promptTemplates.put("sentiment_aware",
            "用户情绪：{sentiment}\n" +
            "请根据用户情绪调整回答语气。\n" +
            "如果用户情绪消极，请更加耐心和体贴。"
        );
    }

    /**
     * 优化提示词
     */
    public String optimizePrompt(String originalPrompt, String taskType, 
                                  Map<String, Object> context) {
        log.info("优化提示词，任务类型: {}", taskType);
        
        String optimized = originalPrompt;
        
        // 1. 清理无关内容
        optimized = cleanPrompt(optimized);
        
        // 2. 添加任务特定模板
        if (promptTemplates.containsKey(taskType)) {
            String template = promptTemplates.get(taskType);
            optimized = applyTemplate(template, optimized, context);
        }
        
        // 3. 添加示例
        optimized = addExamples(optimized, taskType);
        
        // 4. 添加约束条件
        optimized = addConstraints(optimized, taskType);
        
        // 记录优化
        recordOptimization(originalPrompt, optimized, taskType);
        
        return optimized;
    }

    /**
     * 清理提示词
     */
    private String cleanPrompt(String prompt) {
        // 移除多余空格
        prompt = prompt.replaceAll("\\s+", " ").trim();
        
        // 移除特殊字符
        prompt = prompt.replaceAll("[\\p{Cntrl}]", "");
        
        // 确保有标点
        if (!prompt.endsWith(".") && !prompt.endsWith("?") && !prompt.endsWith("!")) {
            prompt += ".";
        }
        
        return prompt;
    }

    /**
     * 应用模板
     */
    private String applyTemplate(String template, String original, 
                                  Map<String, Object> context) {
        String result = template;
        
        // 替换模板变量
        for (Map.Entry<String, Object> entry : context.entrySet()) {
            String placeholder = "{" + entry.getKey() + "}";
            String value = entry.getValue() != null ? entry.getValue().toString() : "";
            result = result.replace(placeholder, value);
        }
        
        // 如果没有被替换的变量，保留原意
        if (result.contains("{user_message}")) {
            result = result.replace("{user_message}", original);
        }
        
        return result;
    }

    /**
     * 添加示例
     */
    private String addExamples(String prompt, String taskType) {
        StringBuilder enhanced = new StringBuilder(prompt);
        
        switch (taskType) {
            case "weather":
                enhanced.append("\n\n示例：用户询问“北京天气怎么样？”\n");
                enhanced.append("你应该调用天气查询工具，输入“北京”。");
                break;
                
            case "calculation":
                enhanced.append("\n\n示例：用户询问“计算 123*456”\n");
                enhanced.append("你应该调用计算器工具，输入“123*456”。");
                break;
                
            case "ticket":
                enhanced.append("\n\n示例：用户想创建工单“账号无法登录”\n");
                enhanced.append("你应该调用工单管理工具，格式如“账号无法登录 | 张三 | 高”。");
                break;
                
            case "composite":
                enhanced.append("\n\n示例：用户想“先查北京天气，再计算2^10”\n");
                enhanced.append("你应该分步执行：先用天气工具，再用计算器工具。");
                break;
        }
        
        return enhanced.toString();
    }

    /**
     * 添加约束条件
     */
    private String addConstraints(String prompt, String taskType) {
        StringBuilder constrained = new StringBuilder(prompt);
        
        constrained.append("\n\n【约束条件】\n");
        constrained.append("- 回答必须使用中文\n");
        constrained.append("- 如果工具调用失败，请告知用户并提供建议\n");
        constrained.append("- 保持回答简洁，避免冗余信息\n");
        
        if ("composite".equals(taskType)) {
            constrained.append("- 必须按顺序执行多个工具调用\n");
            constrained.append("- 完成所有步骤后再回答\n");
        }
        
        return constrained.toString();
    }

    /**
     * 记录优化
     */
    private void recordOptimization(String original, String optimized, 
                                     String taskType) {
        PromptOptimization opt = new PromptOptimization();
        opt.originalPrompt = original;
        opt.optimizedPrompt = optimized;
        opt.taskType = taskType;
        opt.timestamp = new Date();
        
        // 简单评估改进
        opt.improvement = evaluateImprovement(original, optimized);
        
        optimizationHistory.add(opt);
        
        // 保留最近50条记录
        if (optimizationHistory.size() > 50) {
            optimizationHistory.remove(0);
        }
    }

    /**
     * 评估改进程度（简化版）
     */
    private double evaluateImprovement(String original, String optimized) {
        // 基于长度、结构等简单评估
        double score = 0;
        
        // 更长的提示词通常包含更多指导
        if (optimized.length() > original.length() * 1.5) {
            score += 0.3;
        }
        
        // 包含示例
        if (optimized.contains("示例")) {
            score += 0.4;
        }
        
        // 包含约束
        if (optimized.contains("约束条件")) {
            score += 0.3;
        }
        
        return score;
    }

    /**
     * 获取优化统计
     */
    public Map<String, Object> getOptimizationStats() {
        Map<String, Object> stats = new HashMap<>();
        
        stats.put("totalOptimizations", optimizationHistory.size());
        
        // 按任务类型统计
        Map<String, Long> byType = new HashMap<>();
        for (PromptOptimization opt : optimizationHistory) {
            byType.put(opt.taskType, byType.getOrDefault(opt.taskType, 0L) + 1);
        }
        stats.put("byTaskType", byType);
        
        // 平均改进
        double avgImprovement = optimizationHistory.stream()
            .mapToDouble(o -> o.improvement)
            .average()
            .orElse(0);
        stats.put("avgImprovement", Math.round(avgImprovement * 100) / 100.0);
        
        return stats;
    }
}