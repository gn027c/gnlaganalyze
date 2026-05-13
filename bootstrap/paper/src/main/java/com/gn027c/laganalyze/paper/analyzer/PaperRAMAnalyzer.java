package com.gn027c.laganalyze.paper.analyzer;

import com.gn027c.laganalyze.api.AnalysisResult;
import com.gn027c.laganalyze.api.ILagAnalyzer;
import com.gn027c.laganalyze.api.LagType;
import org.bukkit.Bukkit;
import org.bukkit.World;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Phân tích RAM chi tiết cho Paper, xác định World nào đang chiếm dụng nhiều tài nguyên.
 */
public class PaperRAMAnalyzer implements ILagAnalyzer {

    @Override
    public String getName() {
        return "RAM Details (Paper)";
    }

    @Override
    public CompletableFuture<AnalysisResult> analyze() {
        return CompletableFuture.supplyAsync(() -> {
            Runtime runtime = Runtime.getRuntime();
            long maxMemory = runtime.maxMemory();
            long usedMemory = runtime.totalMemory() - runtime.freeMemory();
            double ramPercent = (usedMemory * 100.0) / maxMemory;

            // Thống kê World
            String topWorld = "None";
            int maxLoad = -1;
            int totalEntities = 0;
            int totalChunks = 0;

            for (World world : Bukkit.getWorlds()) {
                int entities = world.getEntityCount();
                int chunks = world.getLoadedChunks().length;
                totalEntities += entities;
                totalChunks += chunks;

                int load = entities + (chunks * 10); // Trọng số ước tính
                if (load > maxLoad) {
                    maxLoad = load;
                    topWorld = world.getName();
                }
            }

            Map<String, Object> metadata = new HashMap<>();
            metadata.put("used_mb", usedMemory / 1048576);
            metadata.put("max_mb", maxMemory / 1048576);
            metadata.put("top_world", topWorld);
            metadata.put("total_entities", totalEntities);
            metadata.put("total_chunks", totalChunks);

            String msg = String.format("Used: %dMB, Top: %s (%d Ent, %d Chk)", 
                usedMemory / 1048576, topWorld, totalEntities, totalChunks);

            return new AnalysisResult() {
                @Override public LagType getType() { return LagType.RAM; }
                @Override public double getScore() { return Math.min(100, ramPercent); }
                @Override public String getMessage() { return msg; }
                @Override public Map<String, Object> getMetadata() { return metadata; }
            };
        });
    }

    @Override
    public LagType getTargetType() {
        return LagType.RAM;
    }
}
