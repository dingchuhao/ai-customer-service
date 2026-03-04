package com.example.aicustomer.service.tool;

import com.example.aicustomer.service.TicketService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import java.time.format.DateTimeFormatter;

@Component
@Slf4j
public class TicketTool implements Tool {

    private final TicketService ticketService;

    public TicketTool(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @Override
    public String getName() {
        return "工单管理";
    }

    @Override
    public String getDescription() {
        return "创建和查询客服工单。\n" +
               "创建格式：问题描述 | 客户姓名 | 优先级(低/中/高/紧急) | 联系方式(可选)\n" +
               "查询格式：查询工单 | 工单号\n" +
               "状态更新：更新状态 | 工单号 | 新状态(处理中/已完成/已关闭) | 原因";
    }

    @Override
    public String execute(String input) {
        log.info("调用工单工具，输入: {}", input);
        
        try {
            String[] parts = input.split("\\|");
            String command = parts[0].trim();
            
            if ("查询工单".equals(command) && parts.length >= 2) {
                return queryTicket(parts[1].trim());
            } else if ("更新状态".equals(command) && parts.length >= 4) {
                return updateStatus(parts[1].trim(), parts[2].trim(), 
                                    parts[3].trim());
            } else {
                // 默认为创建工单
                return createTicket(parts);
            }
            
        } catch (Exception e) {
            log.error("工单工具执行失败", e);
            return "工单操作失败：" + e.getMessage();
        }
    }

    private String createTicket(String[] parts) {
        if (parts.length < 2) {
            return "格式错误：请提供问题描述和客户姓名";
        }
        
        String description = parts[0].trim();
        String customerName = parts[1].trim();
        String priority = parts.length >= 3 ? parts[2].trim() : "中";
        String contactInfo = parts.length >= 4 ? parts[3].trim() : "";
        
        var ticket = ticketService.createTicket(
            description, customerName, priority, contactInfo
        );
        
        return String.format(
            "✅ 工单创建成功！\n" +
            "工单号：%s\n" +
            "标题：%s\n" +
            "客户：%s\n" +
            "优先级：%s\n" +
            "状态：%s\n" +
            "创建时间：%s\n" +
            "您可以使用「查询工单 | %s」查看最新状态",
            ticket.getId(),
            ticket.getTitle(),
            ticket.getCustomerName(),
            ticket.getPriority(),
            ticket.getStatus(),
            ticket.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
            ticket.getId()
        );
    }

    public String queryTicket(String ticketId) {
        var ticket = ticketService.getTicket(ticketId);
        if (ticket == null) {
            return "未找到工单：" + ticketId;
        }
        
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(
            "📋 工单 %s\n" +
            "标题：%s\n" +
            "客户：%s\n" +
            "状态：%s\n" +
            "优先级：%s\n" +
            "创建时间：%s\n",
            ticket.getId(),
            ticket.getTitle(),
            ticket.getCustomerName(),
            ticket.getStatus(),
            ticket.getPriority(),
            ticket.getCreateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))
        ));
        
        if (ticket.getAssignedTo() != null) {
            sb.append("分配给：").append(ticket.getAssignedTo()).append("\n");
        }
        
        if (!ticket.getComments().isEmpty()) {
            sb.append("\n最新留言：\n");
            ticket.getComments().stream()
                .limit(3)
                .forEach(c -> sb.append(String.format("  %s: %s\n", 
                    c.getAuthor(), c.getContent())));
        }
        
        return sb.toString();
    }

    private String updateStatus(String ticketId, String newStatus, String reason) {
        boolean success = ticketService.updateStatus(
            ticketId, newStatus, "system", reason
        );
        
        if (success) {
            return String.format("工单 %s 状态已更新为：%s", ticketId, newStatus);
        } else {
            return "工单不存在：" + ticketId;
        }
    }

    @Override
    public String getExample() {
        return "无法登录系统 | 张三 | 高 | 13800138000";
    }
}