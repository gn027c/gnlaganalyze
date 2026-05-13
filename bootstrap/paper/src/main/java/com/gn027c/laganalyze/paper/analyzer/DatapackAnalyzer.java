package com.gn027c.laganalyze.paper.analyzer;

import com.gn027c.laganalyze.api.AnalysisResult;
import com.gn027c.laganalyze.api.ILagAnalyzer;
import com.gn027c.laganalyze.api.LagType;
import org.bukkit.Bukkit;
import io.papermc.paper.datapack.Datapack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Phân tích tác động của các Datapack.
 */
public class DatapackAnalyzer implements ILagAnalyzer {

    @Override
    public String getName() {
        return "Datapack Analysis";
    }

    @Override
    public CompletableFuture<AnalysisResult> analyze() {
        return CompletableFuture.supplyAsync(() -> {
            Collection<Datapack> enabledPacks = Bukkit.getServer().getDatapackManager().getEnabledPacks();
            int count = enabledPacks.size();
            
            // Điểm số cơ bản dựa trên số lượng datapack (tạm thời vì không thể đo MSPT riêng cho từng pack)
            // > 20 datapacks là bắt đầu có nguy cơ lag nếu không tối ưu.
            double score = Math.min(100, (count / 50.0) * 100);
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("enabled_count", count);
            
            List<String> names = new ArrayList<>();
            for (Datapack pack : enabledPacks) {
                names.add(pack.getName());
            }
            metadata.put("pack_names", names);
            
            String message = count + " Datapacks đang hoạt động.";

            return new AnalysisResult() {
                @Override public LagType getType() { return LagType.DATAPACK; }
                @Override public double getScore() { return score; }
                @Override public String getMessage() { return message; }
                @Override public Map<String, Object> getMetadata() { return metadata; }
            };
        });
    }

    @Override
    public LagType getTargetType() {
        return LagType.DATAPACK;
    }
}
