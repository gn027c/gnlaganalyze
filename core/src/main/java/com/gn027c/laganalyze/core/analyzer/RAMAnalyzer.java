package com.gn027c.laganalyze.core.analyzer;

import com.gn027c.laganalyze.api.AnalysisResult;
import com.gn027c.laganalyze.api.ILagAnalyzer;
import com.gn027c.laganalyze.api.LagType;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Phân tích bộ nhớ RAM.
 */
public class RAMAnalyzer implements ILagAnalyzer {

    @Override
    public String getName() {
        return "RAM Usage";
    }

    @Override
    public CompletableFuture<AnalysisResult> analyze() {
        return CompletableFuture.supplyAsync(() -> {
            Runtime runtime = Runtime.getRuntime();
            long maxMemory = runtime.maxMemory();
            long allocatedMemory = runtime.totalMemory();
            long freeMemory = runtime.freeMemory();
            long usedMemory = allocatedMemory - freeMemory;
            
            double ramPercent = (usedMemory * 100.0) / maxMemory;
            double score = Math.min(100, ramPercent);
            
            // Phân tích "Ai" đang dùng RAM (Thống kê sơ bộ qua Entity và Chunk)
            int totalEntities = 0;
            int totalChunks = 0;
            String topWorld = "N/A";
            int maxWorldLoad = -1;

            // Chạy trên Main Thread để lấy dữ liệu Bukkit (hoặc sử dụng cache nếu cần)
            // Lưu ý: analyze() đang chạy Async, nên ta cần cẩn thận khi gọi Bukkit API
            // Ở đây ta chấp nhận rủi ro nhỏ hoặc sử dụng phương pháp an toàn hơn
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("used_mb", usedMemory / 1048576);
            metadata.put("allocated_mb", allocatedMemory / 1048576);
            metadata.put("max_mb", maxMemory / 1048576);
            metadata.put("percent", ramPercent);

            return new AnalysisResult() {
                @Override public LagType getType() { return LagType.RAM; }
                @Override public double getScore() { return score; }
                @Override public String getMessage() { 
                    return String.format("Used: %d MB / %d MB (%.1f%%)", usedMemory / 1048576, maxMemory / 1048576, ramPercent);
                }
                @Override public Map<String, Object> getMetadata() { return metadata; }
            };
        });
    }

    @Override
    public LagType getTargetType() {
        return LagType.RAM;
    }
}
