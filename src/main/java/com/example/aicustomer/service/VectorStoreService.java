package com.example.aicustomer.service;

import com.example.aicustomer.entity.DocumentChunk;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@Slf4j
public class VectorStoreService {

    // 先用内存存储，后续可以改为 Redis/ChromaDB
    private final Map<String, DocumentChunk> chunkStore = new ConcurrentHashMap<>();
    private final Map<String, List<float[]>> documentVectors = new ConcurrentHashMap<>();
    
    // 嵌入模型（本地运行，不需要API）
    private final EmbeddingModel embeddingModel = new AllMiniLmL6V2EmbeddingModel();
    
    /**
     * 添加文档块
     */
    public void addChunks(List<DocumentChunk> chunks) {
        for (DocumentChunk chunk : chunks) {
            // 生成唯一ID
            String id = UUID.randomUUID().toString();
            chunk.setId(id);
            chunk.setCreateTime(java.time.LocalDateTime.now());
            
            // 生成向量
            Embedding embedding = embeddingModel.embed(chunk.getContent()).content();
            chunk.setEmbedding(embedding.vector());
            
            // 存储
            chunkStore.put(id, chunk);
            
            // 按文档组织向量
            documentVectors.computeIfAbsent(chunk.getDocumentId(), k -> new ArrayList<>())
                          .add(embedding.vector());
        }
        log.info("已添加 {} 个文档块", chunks.size());
    }
    
    /**
     * 语义搜索
     * @param query 查询文本
     * @param topK 返回结果数量
     * @return 最相似的文档块
     */
    public List<DocumentChunk> search(String query, int topK) {
        // 1. 生成查询向量
        Embedding queryEmbedding = embeddingModel.embed(query).content();
        float[] queryVector = queryEmbedding.vector();
        
        // 2. 计算所有块与查询的相似度
        List<ScoredChunk> scoredChunks = new ArrayList<>();
        
        for (DocumentChunk chunk : chunkStore.values()) {
            if (chunk.getEmbedding() == null) continue;
            
            double similarity = cosineSimilarity(queryVector, chunk.getEmbedding());
            scoredChunks.add(new ScoredChunk(chunk, similarity));
        }
        
        // 3. 排序并返回前topK个
        return scoredChunks.stream()
                .sorted((a, b) -> Double.compare(b.score, a.score))
                .limit(topK)
                .map(ScoredChunk::getChunk)
                .collect(Collectors.toList());
    }
    
    /**
     * 计算余弦相似度
     */
    private double cosineSimilarity(float[] a, float[] b) {
        double dotProduct = 0;
        double normA = 0;
        double normB = 0;
        
        for (int i = 0; i < a.length; i++) {
            dotProduct += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        
        if (normA == 0 || normB == 0) {
            return 0;
        }
        
        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }
    
    /**
     * 根据文档ID获取所有块
     */
    public List<DocumentChunk> getChunksByDocumentId(String documentId) {
        return chunkStore.values().stream()
                .filter(chunk -> documentId.equals(chunk.getDocumentId()))
                .collect(Collectors.toList());
    }
    
    /**
     * 删除文档
     */
    public void deleteDocument(String documentId) {
        List<String> idsToRemove = chunkStore.values().stream()
                .filter(chunk -> documentId.equals(chunk.getDocumentId()))
                .map(DocumentChunk::getId)
                .collect(Collectors.toList());
        
        idsToRemove.forEach(chunkStore::remove);
        documentVectors.remove(documentId);
        
        log.info("已删除文档 {}，共 {} 个块", documentId, idsToRemove.size());
    }
    
    /**
     * 统计信息
     */
    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalChunks", chunkStore.size());
        stats.put("totalDocuments", documentVectors.size());
        return stats;
    }
    
    // 辅助类：带分数的块
    @lombok.Data
    @lombok.AllArgsConstructor
    private static class ScoredChunk {
        private DocumentChunk chunk;
        private double score;
    }
}