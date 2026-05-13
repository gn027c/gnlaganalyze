package com.gn027c.laganalyze.paper.profiler;

import com.gn027c.laganalyze.api.AnalysisResult;
import com.gn027c.laganalyze.api.ILagAnalyzer;
import com.gn027c.laganalyze.api.LagType;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Lấy mẫu Stack Trace của Main Thread để xác định plugin chiếm dụng CPU.
 */
public class PluginProfiler implements ILagAnalyzer {
    private final Plugin plugin;
    private final Thread mainThread;
    private final Map<String, AtomicInteger> pluginHits = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> internalHits = new ConcurrentHashMap<>();
    private final AtomicInteger totalSamples = new AtomicInteger(0);
    private final java.util.concurrent.ScheduledExecutorService executor;
    private java.util.concurrent.ScheduledFuture<?> future;
    private boolean active = false;

    public PluginProfiler(Plugin plugin) {
        this.plugin = plugin;
        this.mainThread = Thread.currentThread(); 
        this.executor = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "gnLagAnalyze-Profiler");
            t.setDaemon(true);
            return t;
        });
    }

    public void startProfiling() {
        if (active) return;
        active = true;
        pluginHits.clear();
        internalHits.clear();
        totalSamples.set(0);

        // Lấy mẫu mỗi 10ms (100 lần mỗi giây) để có độ chính xác cao hơn
        future = executor.scheduleAtFixedRate(() -> {
            if (!active) return;
            
            try {
                StackTraceElement[] stackTrace = mainThread.getStackTrace();
                totalSamples.incrementAndGet();
                
                String name = identifyPlugin(stackTrace);
                if (name != null) {
                    if (name.startsWith("§dInternal:")) {
                        internalHits.computeIfAbsent(name, k -> new AtomicInteger(0)).incrementAndGet();
                    } else {
                        pluginHits.computeIfAbsent(name, k -> new AtomicInteger(0)).incrementAndGet();
                    }
                }
            } catch (Exception ignored) {}
        }, 10, 10, java.util.concurrent.TimeUnit.MILLISECONDS);
    }

    public void stopProfiling() {
        active = false;
        if (future != null) {
            future.cancel(false);
        }
    }

    private String identifyPlugin(StackTraceElement[] stackTrace) {
        for (StackTraceElement element : stackTrace) {
            String className = element.getClassName();
            String methodName = element.getMethodName();

            // Nhận diện các tác vụ nội tại của Minecraft Server
            if (className.contains("Entity") && methodName.contains("tick")) return "§dInternal: Entity Ticking";
            if (className.contains("BlockEntity") && methodName.contains("tick")) return "§dInternal: TileEntity Ticking";
            if (className.contains("ChunkGenerator") || className.contains("ChunkMap") || className.contains("ChunkProvider")) return "§dInternal: World Loading";
            if (className.contains("Level") && methodName.contains("tick")) return "§dInternal: World Ticking";
            if (className.contains("PacketListener") || className.contains("network.protocol.Packet")) return "§dInternal: Network/Packets";

            // Bỏ qua các lớp hệ thống và java
            if (className.startsWith("java.") || className.startsWith("sun.") || 
                className.startsWith("jdk.")) {
                continue;
            }

            // Tìm kiếm plugin sở hữu class này
            for (Plugin p : Bukkit.getPluginManager().getPlugins()) {
                String mainClass = p.getDescription().getMain();
                int lastDot = mainClass.lastIndexOf(".");
                if (lastDot == -1) continue;
                String basePackage = mainClass.substring(0, lastDot);
                if (className.startsWith(basePackage)) {
                    return p.getName();
                }
            }
        }
        return null;
    }

    @Override
    public String getName() {
        return "CPU Profiler";
    }

    @Override
    public CompletableFuture<AnalysisResult> analyze() {
        return CompletableFuture.supplyAsync(() -> {
            int total = totalSamples.get();
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("total_samples", total);

            if (total > 0) {
                // Xử lý Plugin Hits
                List<Map.Entry<String, AtomicInteger>> plugins = new ArrayList<>(pluginHits.entrySet());
                plugins.sort((a, b) -> b.getValue().get() - a.getValue().get());
                List<String> pluginList = new ArrayList<>();
                for (int i = 0; i < Math.min(5, plugins.size()); i++) {
                    String name = plugins.get(i).getKey();
                    double pct = (plugins.get(i).getValue().get() * 100.0) / total;
                    metadata.put("plugin_" + i, name);
                    metadata.put("plugin_pct_" + i, pct);
                    pluginList.add(name);
                }
                metadata.put("plugin_list", pluginList);

                // Xử lý Internal Hits
                List<Map.Entry<String, AtomicInteger>> internals = new ArrayList<>(internalHits.entrySet());
                internals.sort((a, b) -> b.getValue().get() - a.getValue().get());
                List<String> internalList = new ArrayList<>();
                for (int i = 0; i < Math.min(5, internals.size()); i++) {
                    String name = internals.get(i).getKey();
                    double pct = (internals.get(i).getValue().get() * 100.0) / total;
                    metadata.put("internal_" + i, name);
                    metadata.put("internal_pct_" + i, pct);
                    internalList.add(name);
                }
                metadata.put("internal_list", internalList);
            }

            return new AnalysisResult() {
                @Override public LagType getType() { return LagType.PLUGIN; }
                @Override public double getScore() { return 0; }
                @Override public String getMessage() { return "CPU Profiling Data"; }
                @Override public Map<String, Object> getMetadata() { return metadata; }
            };
        });
    }

    @Override
    public LagType getTargetType() {
        return LagType.PLUGIN;
    }

    private static class SimpleAnalysisResult implements AnalysisResult {
        private final LagType type;
        private final double score;
        private final String message;

        public SimpleAnalysisResult(LagType type, double score, String message) {
            this.type = type;
            this.score = score;
            this.message = message;
        }

        @Override public LagType getType() { return type; }
        @Override public double getScore() { return score; }
        @Override public String getMessage() { return message; }
        @Override public Map<String, Object> getMetadata() { return Collections.emptyMap(); }
    }
}
