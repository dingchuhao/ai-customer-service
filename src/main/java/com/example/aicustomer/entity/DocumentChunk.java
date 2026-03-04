package com.example.aicustomer.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentChunk {
    private String id;              // 块ID
    private String documentId;       // 所属文档ID
    private String documentName;      // 文档名称
    private String content;          // 文本内容
    private int chunkIndex;          // 块索引
    private float[] embedding;       // 向量（暂时不用存Redis）
    private LocalDateTime createTime; // 创建时间
}