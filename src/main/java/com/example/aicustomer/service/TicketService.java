package com.example.aicustomer.service;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
@Slf4j
public class TicketService {

    // 工单存储
    private final Map<String, Ticket> ticketStore = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);
    
    // 状态流转记录
    private final List<StatusChangeLog> statusLogs = new ArrayList<>();

    @Data
    public static class Ticket {
        private String id;
        private String title;
        private String description;
        private String status;      // "待处理", "处理中", "已完成", "已关闭"
        private String priority;     // "低", "中", "高", "紧急"
        private String customerName;
        private String contactInfo;
        private String assignedTo;   // 分配给谁
        private LocalDateTime createTime;
        private LocalDateTime updateTime;
        private LocalDateTime resolveTime;
        private List<Comment> comments = new ArrayList<>();
        private Map<String, Object> customFields = new HashMap<>();
    }

    @Data
    public static class Comment {
        private String id;
        private String author;
        private String content;
        private LocalDateTime time;
        private boolean internal;    // 内部备注 vs 客户回复
    }

    @Data
    public static class StatusChangeLog {
        private String ticketId;
        private String fromStatus;
        private String toStatus;
        private String operator;
        private LocalDateTime time;
        private String reason;
    }

    /**
     * 创建工单
     */
    public Ticket createTicket(String description, String customerName, 
                               String priority, String contactInfo) {
        Ticket ticket = new Ticket();
        ticket.setId("TICKET-" + String.format("%06d", idGenerator.getAndIncrement()));
        ticket.setTitle(generateTitle(description));
        ticket.setDescription(description);
        ticket.setStatus("待处理");
        ticket.setPriority(priority != null ? priority : "中");
        ticket.setCustomerName(customerName);
        ticket.setContactInfo(contactInfo != null ? contactInfo : "");
        ticket.setCreateTime(LocalDateTime.now());
        ticket.setUpdateTime(LocalDateTime.now());
        
        ticketStore.put(ticket.getId(), ticket);
        
        log.info("工单创建成功: {}", ticket.getId());
        return ticket;
    }

    /**
     * 获取工单
     */
    public Ticket getTicket(String ticketId) {
        return ticketStore.get(ticketId);
    }

    /**
     * 更新工单状态
     */
    public boolean updateStatus(String ticketId, String newStatus, 
                                String operator, String reason) {
        Ticket ticket = ticketStore.get(ticketId);
        if (ticket == null) {
            return false;
        }
        
        String oldStatus = ticket.getStatus();
        ticket.setStatus(newStatus);
        ticket.setUpdateTime(LocalDateTime.now());
        
        if ("已完成".equals(newStatus) || "已关闭".equals(newStatus)) {
            ticket.setResolveTime(LocalDateTime.now());
        }
        
        // 记录状态变更
        StatusChangeLog log = new StatusChangeLog();
        log.setTicketId(ticketId);
        log.setFromStatus(oldStatus);
        log.setToStatus(newStatus);
        log.setOperator(operator);
        log.setTime(LocalDateTime.now());
        log.setReason(reason);
        statusLogs.add(log);
        
        return true;
    }

    /**
     * 分配工单
     */
    public boolean assignTicket(String ticketId, String assignee) {
        Ticket ticket = ticketStore.get(ticketId);
        if (ticket == null) {
            return false;
        }
        
        ticket.setAssignedTo(assignee);
        ticket.setUpdateTime(LocalDateTime.now());
        ticket.setStatus("处理中");
        return true;
    }

    /**
     * 添加评论
     */
    public Comment addComment(String ticketId, String author, 
                              String content, boolean internal) {
        Ticket ticket = ticketStore.get(ticketId);
        if (ticket == null) {
            return null;
        }
        
        Comment comment = new Comment();
        comment.setId("COMMENT-" + UUID.randomUUID().toString().substring(0, 8));
        comment.setAuthor(author);
        comment.setContent(content);
        comment.setTime(LocalDateTime.now());
        comment.setInternal(internal);
        
        ticket.getComments().add(comment);
        ticket.setUpdateTime(LocalDateTime.now());
        
        return comment;
    }

    /**
     * 查询工单列表（支持过滤）
     */
    public List<Ticket> queryTickets(String status, String priority, 
                                     String customerName, int limit) {
        return ticketStore.values().stream()
            .filter(t -> status == null || status.equals(t.getStatus()))
            .filter(t -> priority == null || priority.equals(t.getPriority()))
            .filter(t -> customerName == null || 
                        customerName.equals(t.getCustomerName()))
            .sorted((a, b) -> b.getCreateTime().compareTo(a.getCreateTime()))
            .limit(limit > 0 ? limit : 100)
            .collect(Collectors.toList());
    }

    /**
     * 获取统计信息
     */
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        
        // 按状态统计
        Map<String, Long> byStatus = ticketStore.values().stream()
            .collect(Collectors.groupingBy(Ticket::getStatus, Collectors.counting()));
        stats.put("byStatus", byStatus);
        
        // 按优先级统计
        Map<String, Long> byPriority = ticketStore.values().stream()
            .collect(Collectors.groupingBy(Ticket::getPriority, Collectors.counting()));
        stats.put("byPriority", byPriority);
        
        // 平均解决时间（已完成工单）
        double avgResolveTime = ticketStore.values().stream()
            .filter(t -> t.getResolveTime() != null)
            .mapToLong(t -> java.time.Duration.between(t.getCreateTime(), 
                                                       t.getResolveTime()).toHours())
            .average()
            .orElse(0);
        stats.put("avgResolveTimeHours", Math.round(avgResolveTime * 10) / 10.0);
        
        stats.put("totalTickets", ticketStore.size());
        stats.put("pendingTickets", byStatus.getOrDefault("待处理", 0L));
        stats.put("processingTickets", byStatus.getOrDefault("处理中", 0L));
        
        return stats;
    }

    private String generateTitle(String description) {
        if (description.length() <= 30) {
            return description;
        }
        return description.substring(0, 30) + "...";
    }
}