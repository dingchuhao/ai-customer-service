package com.example.aicustomer.service;

import com.example.aicustomer.service.tool.Tool;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.output.Response;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Slf4j
public class AgentService {

    private final ChatLanguageModel chatModel;
    private final ChatSessionService sessionService;
    private final List<Tool> tools;

    private final AgentMonitorService monitorService;
    private final UserMemoryService userMemoryService;
    private final TaskPlannerService taskPlannerService;
    private final PromptOptimizerService promptOptimizerService;

    // 工具映射表
    private final Map<String, Tool> toolMap = new HashMap<>();

    public AgentService(ChatLanguageModel chatModel,
            ChatSessionService sessionService,
            List<Tool> tools,
            AgentMonitorService monitorService,
            UserMemoryService userMemoryService,
            TaskPlannerService taskPlannerService,
            PromptOptimizerService promptOptimizerService) {
        this.chatModel = chatModel;
        this.sessionService = sessionService;
        this.tools = tools;
        this.monitorService = monitorService;
        this.userMemoryService = userMemoryService;
        this.taskPlannerService = taskPlannerService;
        this.promptOptimizerService = promptOptimizerService;

        // 构建工具映射
        for (Tool tool : tools) {
            toolMap.put(tool.getName(), tool);
            log.info("注册工具: {}", tool.getName());
        }
    }

    /**
    //  * 处理带工具的对话
    //  */
    // public String chat(String sessionId, String message) {
    //     log.info("========== Agent处理开始 [{}] ==========", sessionId);
    //     log.info("用户消息: {}", message);

    //     // 1. 保存用户消息
    //     sessionService.addMessage(sessionId, "user", message);

    //     // 2. 构建系统提示词（告诉AI有哪些工具可用）
    //     String systemPrompt = buildSystemPrompt();
    //     log.debug("系统提示词:\n{}", systemPrompt);

    //     // 3. 获取会话历史
    //     var history = sessionService.getMessages(sessionId);

    //     // 4. 转换为LangChain4j消息
    //     List<dev.langchain4j.data.message.ChatMessage> messages = new ArrayList<>();
    //     messages.add(new SystemMessage(systemPrompt));

    //     for (var msg : history) {
    //         if ("user".equals(msg.getRole())) {
    //             messages.add(new UserMessage(msg.getContent()));
    //         } else if ("assistant".equals(msg.getRole())) {
    //             messages.add(new AiMessage(msg.getContent()));
    //         }
    //     }

    //     // 5. Agent 主循环（最多5轮工具调用）
    //     int maxIterations = 5;
    //     for (int i = 0; i < maxIterations; i++) {
    //         log.info("Agent 思考轮次 {}/{}", i + 1, maxIterations);

    //         // 调用模型
    //         Response<AiMessage> response = chatModel.generate(messages);
    //         String aiResponse = response.content().text();

    //         // 检查是否需要调用工具
    //         ToolCall toolCall = parseToolCall(aiResponse);

    //         if (toolCall == null) {
    //             // 不需要调用工具，返回最终回答
    //             log.info("Agent 最终回答: {}", aiResponse);
    //             sessionService.addMessage(sessionId, "assistant", aiResponse);
    //             monitorService.recordMessage(sessionId);
    //             return aiResponse;
    //         }

    //         // 执行工具调用
    //         log.info("调用工具: {} ({})", toolCall.toolName, toolCall.input);
    //         messages.add(new AiMessage(aiResponse));

    //         Tool tool = toolMap.get(toolCall.toolName);
    //         long startTime = System.currentTimeMillis();
    //         boolean success = false;
    //         try {
    //             if (tool == null) {
    //                 String errorMsg = String.format("工具不存在: %s", toolCall.toolName);
    //                 log.error(errorMsg);
    //                 messages.add(new UserMessage("工具调用失败：" + errorMsg));
    //                 monitorService.recordError(toolCall.toolName, toolCall.input,
    //                         errorMsg, sessionId);
    //             } else {
    //                 String toolResult = tool.execute(toolCall.input);
    //                 long duration = System.currentTimeMillis() - startTime;
    //                 success = true;

    //                 log.info("工具返回 ({}ms): {}", duration, toolResult);
    //                 messages.add(new UserMessage("工具返回结果：\n" + toolResult));

    //                 monitorService.recordToolCall(toolCall.toolName, duration,
    //                         true, sessionId);
    //             }
    //         } catch (Exception e) {
    //             long duration = System.currentTimeMillis() - startTime;
    //             log.error("工具执行异常", e);
    //             messages.add(new UserMessage("工具执行失败：" + e.getMessage()));
    //             monitorService.recordToolCall(toolCall.toolName, duration,
    //                     false, sessionId);
    //             monitorService.recordError(toolCall.toolName, toolCall.input,
    //                     e.getMessage(), sessionId);
    //         }
    //         monitorService.recordMessage(sessionId);
    //     }

    //     // 超过最大轮次
    //     String timeoutMsg = "处理超时，请简化您的问题或稍后重试。";
    //     sessionService.addMessage(sessionId, "assistant", timeoutMsg);
    //     return timeoutMsg;
    // }

    // /**
    //  * 构建系统提示词
    //  */
    // private String buildSystemPrompt() {
    //     StringBuilder sb = new StringBuilder();
    //     sb.append("你是一个智能助手，可以使用以下工具来帮助用户完成任务。\n\n");
    //     sb.append("可用工具列表：\n");

    //     for (Tool tool : tools) {
    //         sb.append("- ").append(tool.getName()).append("：").append(tool.getDescription()).append("\n");
    //         if (!tool.getExample().isEmpty()) {
    //             sb.append("  示例：").append(tool.getExample()).append("\n");
    //         }
    //     }

    //     sb.append("\n");
    //     sb.append("当你需要使用工具时，请严格按照以下格式输出：\n");
    //     sb.append("TOOL_CALL: 工具名称\n");
    //     sb.append("TOOL_INPUT: 工具输入参数\n\n");
    //     sb.append("例如：\n");
    //     sb.append("TOOL_CALL: 天气查询\n");
    //     sb.append("TOOL_INPUT: 北京\n\n");
    //     sb.append("收到工具返回结果后，请继续回答用户问题。\n");
    //     sb.append("如果不需要使用工具，直接给出回答即可。\n");

    //     return sb.toString();
    // }

    /**
     * 处理带工具的对话（增强版）
     */
    public String chat(String sessionId, String userId, String userName, String message) {
        log.info("========== Agent增强版处理开始 [{}] ==========", sessionId);
        log.info("用户[{}]消息: {}", userId, message);

        // 1. 获取/创建用户档案
        var userProfile = userMemoryService.getOrCreateProfile(userId, userName);

        // 2. 分析情绪
        userMemoryService.analyzeSentiment(userId, message);

        // 3. 保存用户消息
        sessionService.addMessage(sessionId, "user", message);

        // 4. 任务规划
        TaskPlannerService.TaskPlan plan = taskPlannerService.analyzeRequest(userId, message);
        String planSummary = taskPlannerService.generatePlanSummary(plan);
        log.info("任务计划:\n{}", planSummary);

        // 5. 获取用户上下文
        String userContext = userMemoryService.getUserContextPrompt(userId);

        // 6. 构建系统提示词
        String baseSystemPrompt = buildEnhancedSystemPrompt(userContext, planSummary);

        // 7. 优化提示词
        Map<String, Object> promptContext = new HashMap<>();
        promptContext.put("user_context", userContext);
        promptContext.put("conversation_summary", planSummary);
        promptContext.put("user_message", message);
        promptContext.put("tools_list", buildToolsList());
        promptContext.put("sentiment", userMemoryService.getSentimentSummary(userId));

        String optimizedPrompt = promptOptimizerService.optimizePrompt(
                baseSystemPrompt,
                plan.getSteps().size() > 1 ? "composite" : "single",
                promptContext);

        // 8. 获取会话历史
        var history = sessionService.getMessages(sessionId);

        // 9. 转换为LangChain4j消息
        List<dev.langchain4j.data.message.ChatMessage> messages = new ArrayList<>();
        messages.add(new SystemMessage(optimizedPrompt));

        for (var msg : history) {
            if ("user".equals(msg.getRole()) && msg.getContent().equals(message)) {
                // 当前消息已经处理，跳过
            } else if ("user".equals(msg.getRole())) {
                messages.add(new UserMessage(msg.getContent()));
            } else if ("assistant".equals(msg.getRole())) {
                messages.add(new AiMessage(msg.getContent()));
            }
        }

        // 添加当前用户消息
        messages.add(new UserMessage(message));

        // 10. Agent 主循环
        int maxIterations = plan.getSteps().size() * 2 + 2; // 动态计算最大轮次
        List<String> toolsUsed = new ArrayList<>();

        for (int i = 0; i < maxIterations; i++) {
            log.info("Agent 思考轮次 {}/{}", i + 1, maxIterations);

            Response<AiMessage> response = chatModel.generate(messages);
            String aiResponse = response.content().text();

            // 检查是否需要调用工具
            ToolCall toolCall = parseToolCall(aiResponse);

            if (toolCall == null) {
                // 不需要调用工具，返回最终回答
                log.info("Agent 最终回答: {}", aiResponse);
                sessionService.addMessage(sessionId, "assistant", aiResponse);

                // 记录对话摘要
                userMemoryService.recordConversation(userId,
                        message,
                        extractTopics(message),
                        toolsUsed);

                monitorService.recordMessage(sessionId);
                return aiResponse;
            }

            // 执行工具调用
            log.info("调用工具: {} ({})", toolCall.toolName, toolCall.input);
            messages.add(new AiMessage(aiResponse));
            toolsUsed.add(toolCall.toolName);

            Tool tool = toolMap.get(toolCall.toolName);
            long startTime = System.currentTimeMillis();
            boolean success = false;

            try {
                if (tool == null) {
                    String errorMsg = String.format("工具不存在: %s", toolCall.toolName);
                    log.error(errorMsg);
                    messages.add(new UserMessage("工具调用失败：" + errorMsg));
                    monitorService.recordError(toolCall.toolName, toolCall.input,
                            errorMsg, sessionId);
                } else {
                    String toolResult = tool.execute(toolCall.input);
                    long duration = System.currentTimeMillis() - startTime;
                    success = true;

                    log.info("工具返回 ({}ms): {}", duration, toolResult);
                    messages.add(new UserMessage("工具返回结果：\n" + toolResult));

                    monitorService.recordToolCall(toolCall.toolName, duration,
                            true, sessionId);
                }
            } catch (Exception e) {
                long duration = System.currentTimeMillis() - startTime;
                log.error("工具执行异常", e);
                messages.add(new UserMessage("工具执行失败：" + e.getMessage()));
                monitorService.recordToolCall(toolCall.toolName, duration,
                        false, sessionId);
                monitorService.recordError(toolCall.toolName, toolCall.input,
                        e.getMessage(), sessionId);
            }
        }

        // 超过最大轮次
        String timeoutMsg = "处理超时，请简化您的问题或稍后重试。";
        sessionService.addMessage(sessionId, "assistant", timeoutMsg);

        // 记录偏好
        if (message.contains("喜欢") || message.contains("偏好")) {
            userMemoryService.recordPreference(userId, message);
        }

        monitorService.recordMessage(sessionId);
        return timeoutMsg;
    }

    /**
     * 构建增强的系统提示词
     */
    private String buildEnhancedSystemPrompt(String userContext, String planSummary) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一个智能助手，可以使用以下工具来帮助用户完成任务。\n\n");

        sb.append("可用工具列表：\n");
        for (Tool tool : tools) {
            sb.append("- ").append(tool.getName()).append("：").append(tool.getDescription()).append("\n");
            if (!tool.getExample().isEmpty()) {
                sb.append("  示例：").append(tool.getExample()).append("\n");
            }
        }

        sb.append("\n");
        sb.append("当前任务计划：\n").append(planSummary).append("\n");

        if (!userContext.isEmpty()) {
            sb.append("\n").append(userContext).append("\n");
        }

        sb.append("\n");
        sb.append("执行规则：\n");
        sb.append("1. 严格按照任务计划步骤执行\n");
        sb.append("2. 一次只调用一个工具\n");
        sb.append("3. 等待工具返回结果后再决定下一步\n");
        sb.append("4. 所有步骤完成后汇总回答\n\n");

        sb.append("工具调用格式：\n");
        sb.append("TOOL_CALL: 工具名称\n");
        sb.append("TOOL_INPUT: 工具输入参数\n\n");

        return sb.toString();
    }

    /**
     * 构建工具列表字符串
     */
    private String buildToolsList() {
        StringBuilder sb = new StringBuilder();
        for (Tool tool : tools) {
            sb.append("- ").append(tool.getName()).append("\n");
        }
        return sb.toString();
    }

    /**
     * 提取话题（简化）
     */
    private List<String> extractTopics(String message) {
        List<String> topics = new ArrayList<>();
        if (message.contains("天气"))
            topics.add("天气");
        if (message.contains("计算"))
            topics.add("计算");
        if (message.contains("工单") || message.contains("投诉"))
            topics.add("工单");
        if (message.contains("偏好") || message.contains("喜欢"))
            topics.add("偏好");
        return topics;
    }

    // 修改原有的 chat 方法，添加用户信息
    public String chat(String sessionId, String message) {
        return chat(sessionId, "anonymous", "匿名用户", message);
    }

    // 新增带用户信息的接口
    public String chatWithUser(String sessionId, String userId,
            String userName, String message) {
        return chat(sessionId, userId, userName, message);
    }

    /**
     * 解析工具调用
     */
    private ToolCall parseToolCall(String text) {
        Pattern toolPattern = Pattern.compile("TOOL_CALL:\\s*(.+?)(?:\\n|\\r\\n?)TOOL_INPUT:\\s*(.+)",
                Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
        Matcher matcher = toolPattern.matcher(text);

        if (matcher.find()) {
            String toolName = matcher.group(1).trim();
            String toolInput = matcher.group(2).trim();
            return new ToolCall(toolName, toolInput);
        }

        return null;
    }

    /**
     * 工具调用封装
     */
    private static class ToolCall {
        String toolName;
        String input;

        ToolCall(String toolName, String input) {
            this.toolName = toolName;
            this.input = input;
        }
    }
}