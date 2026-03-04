package com.example.aicustomer.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatMessage implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    private String role;      // "user" 或 "assistant"
    private String content;    // 消息内容
    private LocalDateTime time; // 发送时间
    
    public ChatMessage(String role, String content) {
        this.role = role;
        this.content = content;
        this.time = LocalDateTime.now();
    }
}