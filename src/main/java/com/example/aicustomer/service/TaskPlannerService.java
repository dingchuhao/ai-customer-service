package com.example.aicustomer.service;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.regex.Pattern;

@Service
@Slf4j
public class TaskPlannerService {

    // 任务模板
    private final List<TaskTemplate> taskTemplates = new ArrayList<>();
    
    public TaskPlannerService() {
        initTemplates();
    }

    @Data
    public static class TaskTemplate {
        private String name;
        private String description;
        private List<String> keywords;
        private List<SubTask> subTasks;
        private int priority; // 1-5，越高越优先匹配
    }

    @Data
    public static class SubTask {
        private String description;
        private String requiredTool;
        private String expectedOutput;
        private boolean optional;
    }

    @Data
    public static class TaskPlan {
        private String originalRequest;
        private List<PlannedStep> steps = new ArrayList<>();
        private Map<String, Object> context = new HashMap<>();
        private int currentStep = 0;
    }

    @Data
    public static class PlannedStep {
        private int stepNumber;
        private String description;
        private String toolName;
        private String input;
        private String result;
        private boolean completed;
        private boolean skipped;
    }

    /**
     * 初始化任务模板
     */
    private void initTemplates() {
        // 模板1：天气+计算组合任务
        TaskTemplate weatherCalc = new TaskTemplate();
        weatherCalc.setName("天气查询和计算");
        weatherCalc.setDescription("先查天气再计算");
        weatherCalc.setKeywords(Arrays.asList("天气", "计算", "气温", "温度", "多少度"));
        weatherCalc.setPriority(3);
        
        List<SubTask> weatherCalcSubtasks = new ArrayList<>();
        
        SubTask weatherTask = new SubTask();
        weatherTask.setDescription("查询指定城市的天气");
        weatherTask.setRequiredTool("天气查询");
        weatherTask.setExpectedOutput("城市天气信息");
        weatherTask.setOptional(false);
        
        SubTask calcTask = new SubTask();
        calcTask.setDescription("执行数学计算");
        calcTask.setRequiredTool("计算器");
        calcTask.setExpectedOutput("计算结果");
        calcTask.setOptional(false);
        
        weatherCalcSubtasks.add(weatherTask);
        weatherCalcSubtasks.add(calcTask);
        weatherCalc.setSubTasks(weatherCalcSubtasks);
        
        taskTemplates.add(weatherCalc);

        // 模板2：创建工单
        TaskTemplate createTicket = new TaskTemplate();
        createTicket.setName("创建客服工单");
        createTicket.setDescription("创建新的客服工单");
        createTicket.setKeywords(Arrays.asList("工单", "创建", "投诉", "问题", "反馈"));
        createTicket.setPriority(5);
        
        List<SubTask> ticketSubtasks = new ArrayList<>();
        
        SubTask parseTicket = new SubTask();
        parseTicket.setDescription("解析工单信息（问题、客户、优先级）");
        parseTicket.setRequiredTool("工单管理");
        parseTicket.setExpectedOutput("工单创建成功信息");
        parseTicket.setOptional(false);
        
        ticketSubtasks.add(parseTicket);
        createTicket.setSubTasks(ticketSubtasks);
        
        taskTemplates.add(createTicket);

        // 模板3：组合查询
        TaskTemplate comboQuery = new TaskTemplate();
        comboQuery.setName("组合查询");
        comboQuery.setDescription("查询多个信息");
        comboQuery.setKeywords(Arrays.asList("同时", "并且", "然后", "再", "分别"));
        comboQuery.setPriority(4);
        
        List<SubTask> comboSubtasks = new ArrayList<>();
        
        SubTask firstQuery = new SubTask();
        firstQuery.setDescription("第一个查询任务");
        firstQuery.setRequiredTool("未知");
        firstQuery.setOptional(false);
        
        SubTask secondQuery = new SubTask();
        secondQuery.setDescription("第二个查询任务");
        secondQuery.setRequiredTool("未知");
        secondQuery.setOptional(true);
        
        comboSubtasks.add(firstQuery);
        comboSubtasks.add(secondQuery);
        comboQuery.setSubTasks(comboSubtasks);
        
        taskTemplates.add(comboQuery);
    }

    /**
     * 分析用户请求，生成任务计划
     */
    public TaskPlan analyzeRequest(String userId, String request) {
        log.info("分析用户请求 [{}]: {}", userId, request);
        
        TaskPlan plan = new TaskPlan();
        plan.setOriginalRequest(request);
        
        // 1. 查找匹配的任务模板
        TaskTemplate matchedTemplate = findMatchingTemplate(request);
        
        if (matchedTemplate != null) {
            log.info("匹配到任务模板: {}", matchedTemplate.getName());
            buildPlanFromTemplate(plan, matchedTemplate, request);
        } else {
            // 2. 如果没有匹配的模板，简单分解
            log.info("未匹配到模板，使用默认分解");
            buildSimplePlan(plan, request);
        }
        
        return plan;
    }

    /**
     * 查找匹配的任务模板
     */
    private TaskTemplate findMatchingTemplate(String request) {
        String lowerRequest = request.toLowerCase();
        
        return taskTemplates.stream()
            .sorted((a, b) -> Integer.compare(b.getPriority(), a.getPriority()))
            .filter(template -> {
                // 检查是否包含所有必需的关键词（至少匹配2个）
                long matchCount = template.getKeywords().stream()
                    .filter(keyword -> lowerRequest.contains(keyword.toLowerCase()))
                    .count();
                return matchCount >= 2;
            })
            .findFirst()
            .orElse(null);
    }

    /**
     * 从模板构建计划
     */
    private void buildPlanFromTemplate(TaskPlan plan, TaskTemplate template, String request) {
        int stepNum = 1;
        
        for (SubTask subTask : template.getSubTasks()) {
            PlannedStep step = new PlannedStep();
            step.setStepNumber(stepNum++);
            step.setDescription(subTask.getDescription());
            
            // 如果不是"未知"工具，设置工具名
            if (!"未知".equals(subTask.getRequiredTool())) {
                step.setToolName(subTask.getRequiredTool());
            }
            
            // 尝试提取输入参数
            step.setInput(extractInputForTool(request, subTask.getRequiredTool()));
            
            plan.getSteps().add(step);
        }
    }

    /**
     * 简单任务分解（默认）
     */
    private void buildSimplePlan(TaskPlan plan, String request) {
        PlannedStep step = new PlannedStep();
        step.setStepNumber(1);
        step.setDescription("理解并回答用户问题");
        
        // 根据关键词猜测需要的工具
        if (request.contains("天气") || request.contains("气温")) {
            step.setToolName("天气查询");
        } else if (request.contains("计算") || request.contains("加减乘除")) {
            step.setToolName("计算器");
        } else if (request.contains("工单") || request.contains("投诉")) {
            step.setToolName("工单管理");
        }
        
        step.setInput(request);
        plan.getSteps().add(step);
    }

    /**
     * 提取工具输入（简化版）
     */
    private String extractInputForTool(String request, String toolName) {
        if ("天气查询".equals(toolName)) {
            // 提取城市名
            Pattern cityPattern = Pattern.compile("([\\u4e00-\\u9fa5]{2,}?(?:市|省|区)?)(?:天气|气温)");
            var matcher = cityPattern.matcher(request);
            if (matcher.find()) {
                return matcher.group(1);
            }
        } else if ("计算器".equals(toolName)) {
            // 提取数学表达式
            Pattern calcPattern = Pattern.compile("(\\d+\\s*[+\\-*/]\\s*\\d+)");
            var matcher = calcPattern.matcher(request);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        
        return request;
    }

    /**
     * 获取下一步要执行的任务
     */
    public PlannedStep getNextStep(TaskPlan plan) {
        if (plan.getCurrentStep() < plan.getSteps().size()) {
            return plan.getSteps().get(plan.getCurrentStep());
        }
        return null;
    }

    /**
     * 标记步骤完成
     */
    public void completeStep(TaskPlan plan, String result) {
        if (plan.getCurrentStep() < plan.getSteps().size()) {
            PlannedStep step = plan.getSteps().get(plan.getCurrentStep());
            step.setCompleted(true);
            step.setResult(result);
            plan.setCurrentStep(plan.getCurrentStep() + 1);
            
            // 保存到上下文
            plan.getContext().put("step" + step.getStepNumber() + "_result", result);
        }
    }

    /**
     * 检查任务是否完成
     */
    public boolean isPlanComplete(TaskPlan plan) {
        return plan.getCurrentStep() >= plan.getSteps().size();
    }

    /**
     * 生成任务摘要
     */
    public String generatePlanSummary(TaskPlan plan) {
        StringBuilder sb = new StringBuilder();
        sb.append("📋 任务计划 (").append(plan.getSteps().size()).append("步)\n");
        
        for (PlannedStep step : plan.getSteps()) {
            sb.append(step.getStepNumber()).append(". ");
            if (step.getToolName() != null) {
                sb.append("【").append(step.getToolName()).append("】");
            }
            sb.append(step.getDescription());
            if (step.isCompleted()) {
                sb.append(" ✅");
            }
            sb.append("\n");
        }
        
        return sb.toString();
    }
}