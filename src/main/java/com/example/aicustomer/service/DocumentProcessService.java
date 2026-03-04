package com.example.aicustomer.service;
import org.apache.pdfbox.Loader;
import com.example.aicustomer.entity.DocumentChunk;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class DocumentProcessService {

    // 每个块的大小（字符数）
    private static final int CHUNK_SIZE = 500;
    // 块重叠大小
    private static final int CHUNK_OVERLAP = 100;
    
    private final VectorStoreService vectorStoreService;
    
    public DocumentProcessService(VectorStoreService vectorStoreService) {
        this.vectorStoreService = vectorStoreService;
    }
    
    /**
     * 处理上传的文件
     */
    public void processFile(MultipartFile file) throws Exception {
        String fileName = file.getOriginalFilename();
        String content = extractContent(file);
        
        // 分割文档
        List<String> chunks = splitIntoChunks(content);
        
        // 创建文档块对象
        String documentId = UUID.randomUUID().toString();
        List<DocumentChunk> documentChunks = new ArrayList<>();
        
        for (int i = 0; i < chunks.size(); i++) {
            DocumentChunk chunk = new DocumentChunk();
            chunk.setDocumentId(documentId);
            chunk.setDocumentName(fileName);
            chunk.setContent(chunks.get(i));
            chunk.setChunkIndex(i);
            documentChunks.add(chunk);
        }
        
        // 存储到向量库
        vectorStoreService.addChunks(documentChunks);
        
        log.info("文件处理完成: {}, 分割为 {} 个块", fileName, chunks.size());
    }
    
    /**
     * 提取文件内容
     */
    private String extractContent(MultipartFile file) throws Exception {
        String fileName = file.getOriginalFilename();
        
        if (fileName == null) {
            throw new IllegalArgumentException("文件名不能为空");
        }
        
        // 根据文件类型处理
        if (fileName.endsWith(".txt")) {
            // 处理文本文件
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder content = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    content.append(line).append("\n");
                }
                return content.toString();
            }
        } else if (fileName.endsWith(".pdf")) {
            // 处理PDF文件
            try (PDDocument  document = Loader.loadPDF(file.getInputStream().readAllBytes())) {
                PDFTextStripper stripper = new PDFTextStripper();
                return stripper.getText(document);
            }
        } else {
            throw new IllegalArgumentException("不支持的文件类型: " + fileName);
        }
    }
    
    /**
     * 将文本分割成块
     */
    private List<String> splitIntoChunks(String text) {
        List<String> chunks = new ArrayList<>();
        
        // 按段落分割
        String[] paragraphs = text.split("\\n\\s*\\n");
        
        StringBuilder currentChunk = new StringBuilder();
        
        for (String paragraph : paragraphs) {
            // 如果当前段落加上当前块会超过大小，先保存当前块
            if (currentChunk.length() + paragraph.length() > CHUNK_SIZE) {
                if (currentChunk.length() > 0) {
                    chunks.add(currentChunk.toString().trim());
                    
                    // 保留重叠部分
                    String overlap = getLastNChars(currentChunk.toString(), CHUNK_OVERLAP);
                    currentChunk = new StringBuilder(overlap);
                } else {
                    // 如果段落本身就超过大小，强制分割
                    chunks.addAll(splitLongParagraph(paragraph));
                    continue;
                }
            }
            
            currentChunk.append(paragraph).append("\n\n");
        }
        
        // 添加最后一个块
        if (currentChunk.length() > 0) {
            chunks.add(currentChunk.toString().trim());
        }
        
        return chunks;
    }
    
    /**
     * 分割长段落
     */
    private List<String> splitLongParagraph(String paragraph) {
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < paragraph.length(); i += CHUNK_SIZE - CHUNK_OVERLAP) {
            int end = Math.min(i + CHUNK_SIZE, paragraph.length());
            String part = paragraph.substring(i, end);
            parts.add(part);
        }
        return parts;
    }
    
    /**
     * 获取字符串最后N个字符
     */
    private String getLastNChars(String str, int n) {
        if (str.length() <= n) {
            return str;
        }
        return str.substring(str.length() - n);
    }
}