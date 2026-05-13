package com.gn027c.laganalyze.paper.analyzer;

import com.gn027c.laganalyze.api.AnalysisResult;
import com.gn027c.laganalyze.api.ILagAnalyzer;
import com.gn027c.laganalyze.api.LagType;
import com.gn027c.laganalyze.paper.tracker.EntityTracker;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Phân tích thực thể dựa trên dữ liệu từ EntityTracker.
 */
public class EntityAnalyzer implements ILagAnalyzer {
    private final EntityTracker tracker;

    public EntityAnalyzer(EntityTracker tracker) {
        this.tracker = tracker;
    }

    @Override
    public String getName() {
        return "Entity Density";
    }

    @Override
    public CompletableFuture<AnalysisResult> analyze() {
        return CompletableFuture.supplyAsync(() -> {
            Map<String, Integer> counts = tracker.getChunkEntityCounts();
            
            int totalEntities = 0;
            String maxChunk = "N/A";
            int maxCount = 0;
            
            for (Map.Entry<String, Integer> entry : counts.entrySet()) {
                totalEntities += entry.getValue();
                if (entry.getValue() > maxCount) {
                    maxCount = entry.getValue();
                    maxChunk = entry.getKey();
                }
            }
            
            // Tính điểm: > 1000 thực thể toàn server hoặc > 100/chunk là cảnh báo
            double serverScore = Math.min(100, (totalEntities / 2000.0) * 100);
            double chunkScore = Math.min(100, (maxCount / 150.0) * 100);
            double finalScore = Math.max(serverScore, chunkScore);
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("total_entities", totalEntities);
            metadata.put("max_entities_chunk", maxChunk);
            metadata.put("max_entities_count", maxCount);

            // Top Entity Types
            tracker.getEntityTypeCounts().entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(5)
                .forEach(e -> {
                    metadata.put("entity_type_" + e.getKey().name(), e.getValue());
                    // Lưu lại danh sách key để GUI dễ duyệt
                    if (!metadata.containsKey("entity_types_list")) {
                        metadata.put("entity_types_list", new java.util.ArrayList<String>());
                    }
                    ((java.util.List<String>) metadata.get("entity_types_list")).add(e.getKey().name());
                });

            final double score = finalScore;
            final int total = totalEntities;
            final int maxC = maxCount;
            final String maxK = maxChunk;

            return new AnalysisResult() {
                @Override public LagType getType() { return LagType.ENTITY; }
                @Override public double getScore() { return score; }
                @Override public String getMessage() { 
                    return String.format("Total: %d, Max: %d (at %s)", total, maxC, maxK);
                }
                @Override public Map<String, Object> getMetadata() { return metadata; }
            };
        });
    }

    @Override
    public LagType getTargetType() {
        return LagType.ENTITY;
    }
}
