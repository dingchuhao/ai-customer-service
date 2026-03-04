package com.example.aicustomer.controller;

import com.example.aicustomer.service.DocumentProcessService;
import com.example.aicustomer.service.VectorStoreService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/document")
@Slf4j
public class DocumentController {

    private final DocumentProcessService documentProcessService;
    private final VectorStoreService vectorStoreService;

    public DocumentController(DocumentProcessService documentProcessService,
                              VectorStoreService vectorStoreService) {
        this.documentProcessService = documentProcessService;
        this.vectorStoreService = vectorStoreService;
    }

    /**
     * 上传文档
     */
    @PostMapping("/upload")
    public Map<String, Object> uploadDocument(@RequestParam("file") MultipartFile file) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            log.info("收到文件上传: {}", file.getOriginalFilename());
            
            documentProcessService.processFile(file);
            
            response.put("success", true);
            response.put("message", "文件上传成功: " + file.getOriginalFilename());
            response.put("fileName", file.getOriginalFilename());
            response.put("fileSize", file.getSize());
            
        } catch (Exception e) {
            log.error("文件处理失败", e);
            response.put("success", false);
            response.put("message", "文件处理失败: " + e.getMessage());
        }
        
        return response;
    }

    /**
     * 搜索文档
     */
    @GetMapping("/search")
    public Map<String, Object> search(@RequestParam String query,
                                      @RequestParam(defaultValue = "3") int topK) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            var results = vectorStoreService.search(query, topK);
            
            response.put("success", true);
            response.put("query", query);
            response.put("results", results);
            response.put("count", results.size());
            
        } catch (Exception e) {
            log.error("搜索失败", e);
            response.put("success", false);
            response.put("message", "搜索失败: " + e.getMessage());
        }
        
        return response;
    }

    /**
     * 获取统计信息
     */
    @GetMapping("/stats")
    public Map<String, Object> getStats() {
        return vectorStoreService.getStats();
    }
}