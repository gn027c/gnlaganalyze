package com.gn027c.laganalyze.core.analyzer;

import com.gn027c.laganalyze.api.AnalysisResult;
import com.gn027c.laganalyze.api.ILagAnalyzer;
import com.gn027c.laganalyze.api.LagType;

import java.lang.management.ManagementFactory;
import com.sun.management.OperatingSystemMXBean;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Phân tích CPU của tiến trình.
 */
public class CPUAnalyzer implements ILagAnalyzer {
    private final com.sun.management.OperatingSystemMXBean osBean;
    private final java.lang.management.ThreadMXBean threadBean;
    private final java.util.List<java.lang.management.GarbageCollectorMXBean> gcBeans;
    private volatile double lastProcessLoad = 0;
    private volatile double lastSystemLoad = 0;
    private volatile double gcUsage = 0;
    private long lastGCTime = 0;
    private long lastTimestamp = System.currentTimeMillis();
    private final Map<Long, Long> lastThreadCpuTimes = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, Double> threadCategoryUsage = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.concurrent.ScheduledExecutorService executor;

    public CPUAnalyzer() {
        this.osBean = (com.sun.management.OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
        this.threadBean = ManagementFactory.getThreadMXBean();
        this.gcBeans = ManagementFactory.getGarbageCollectorMXBeans();
        
        if (threadBean.isThreadCpuTimeSupported()) {
            threadBean.setThreadCpuTimeEnabled(true);
        }

        this.executor = java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "gnLagAnalyze-CPU-Sampler");
            t.setDaemon(true);
            return t;
        });
        
        this.executor.scheduleAtFixedRate(this::sample, 1, 1, java.util.concurrent.TimeUnit.SECONDS);
    }

    private void sample() {
        try {
            long now = System.currentTimeMillis();
            long wallTimeDiffNs = (now - lastTimestamp) * 1_000_000L;
            if (wallTimeDiffNs <= 0) return;

            double pLoad = osBean.getProcessCpuLoad();
            double sLoad = osBean.getSystemCpuLoad();
            int cores = osBean.getAvailableProcessors();

            // 1. Tính toán GC
            long totalGCTime = 0;
            for (java.lang.management.GarbageCollectorMXBean gc : gcBeans) {
                totalGCTime += gc.getCollectionTime();
            }
            long gcDiffMs = totalGCTime - lastGCTime;
            gcUsage = Math.min(100.0, (gcDiffMs * 100.0) / (now - lastTimestamp));
            lastGCTime = totalGCTime;

            // 2. Tính toán chi tiết Thread
            long[] ids = threadBean.getAllThreadIds();
            Map<String, Double> currentCategoryUsage = new HashMap<>();
            
            for (long id : ids) {
                long cpuTime = threadBean.getThreadCpuTime(id);
                if (cpuTime == -1) continue;

                Long lastTime = lastThreadCpuTimes.get(id);
                if (lastTime != null) {
                    long cpuDiffNs = cpuTime - lastTime;
                    // % của 1 core
                    double threadPct = Math.min(100.0, (cpuDiffNs * 100.0) / wallTimeDiffNs);
                    
                    java.lang.management.ThreadInfo info = threadBean.getThreadInfo(id);
                    if (info != null) {
                        String category = identifyCategory(info.getThreadName());
                        currentCategoryUsage.merge(category, threadPct, Double::sum);
                    }
                }
                lastThreadCpuTimes.put(id, cpuTime);
            }
            
            threadCategoryUsage.clear();
            threadCategoryUsage.putAll(currentCategoryUsage);

            lastTimestamp = now;
            if (pLoad >= 0) lastProcessLoad = pLoad * 100;
            if (sLoad >= 0) lastSystemLoad = sLoad * 100;

        } catch (Throwable ignored) {}
    }

    private String identifyCategory(String name) {
        if (name.contains("Server thread")) return "Luồng chính (Main)";
        if (name.contains("Netty") || name.contains("Network")) return "Mạng (Network)";
        if (name.contains("Worker") || name.contains("Pool") || name.contains("Parallel")) return "Xử lý ngầm (Async)";
        if (name.contains("Script") || name.contains("Skript")) return "Skript/Logic";
        return "Tác vụ khác";
    }

    @Override
    public String getName() {
        return "CPU Usage";
    }

    @Override
    public CompletableFuture<AnalysisResult> analyze() {
        return CompletableFuture.completedFuture(new AnalysisResult() {
            private final double pLoad = lastProcessLoad;
            private final double sLoad = lastSystemLoad;
            private final double gLoad = gcUsage;
            private final int processors = osBean.getAvailableProcessors();
            private final int threadCount = threadBean.getThreadCount();
            private final Map<String, Double> categories = new HashMap<>(threadCategoryUsage);

            @Override public LagType getType() { return LagType.CPU; }
            @Override public double getScore() { return Math.min(100, pLoad); }
            @Override public String getMessage() { 
                return String.format("Process: %.1f%%, System: %.1f%%", pLoad, sLoad);
            }
            @Override public Map<String, Object> getMetadata() { 
                Map<String, Object> metadata = new HashMap<>();
                metadata.put("process_load", pLoad);
                metadata.put("system_load", sLoad);
                metadata.put("gc_usage", gLoad);
                metadata.put("thread_count", threadCount);
                metadata.put("processors", processors);
                
                // Trả về danh sách các category
                for (Map.Entry<String, Double> entry : categories.entrySet()) {
                    metadata.put("cat_" + entry.getKey(), entry.getValue());
                }
                metadata.put("cat_list", new java.util.ArrayList<>(categories.keySet()));
                
                return metadata;
            }
        });
    }

    @Override
    public LagType getTargetType() {
        return LagType.CPU;
    }
}
