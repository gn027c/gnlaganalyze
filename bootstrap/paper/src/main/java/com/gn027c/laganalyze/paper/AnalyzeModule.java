package com.gn027c.laganalyze.paper;

import com.gn027c.laganalyze.api.ILagAnalyzer;
import com.gn027c.laganalyze.core.manager.AbstractModule;
import com.gn027c.laganalyze.paper.analyzer.DatapackAnalyzer;
import com.gn027c.laganalyze.paper.analyzer.EntityAnalyzer;
import com.gn027c.laganalyze.paper.profiler.PluginProfiler;
import com.gn027c.laganalyze.paper.tracker.EntityTracker;

import java.util.ArrayList;
import java.util.List;

/**
 * Module quản lý toàn bộ quá trình phân tích lag.
 */
public class AnalyzeModule extends AbstractModule {
    private final gnlaganalyze plugin;
    private final List<ILagAnalyzer> analyzers = new ArrayList<>();
    private EntityTracker entityTracker;
    private PluginProfiler pluginProfiler;

    public AnalyzeModule(gnlaganalyze plugin) {
        super("AnalyzeModule");
        this.plugin = plugin;
    }

    @Override
    protected void onEnable() {
        // 1. Initialize Trackers
        this.entityTracker = new EntityTracker();
        plugin.getServer().getPluginManager().registerEvents(entityTracker, plugin);

        // 2. Initialize Profilers
        this.pluginProfiler = new PluginProfiler(plugin);
        this.pluginProfiler.startProfiling();

        // 3. Register Analyzers
        analyzers.add(new com.gn027c.laganalyze.core.analyzer.CPUAnalyzer());
        analyzers.add(new com.gn027c.laganalyze.paper.analyzer.PaperRAMAnalyzer());
        analyzers.add(new EntityAnalyzer(entityTracker));
        analyzers.add(pluginProfiler);
        analyzers.add(new DatapackAnalyzer());
        
        plugin.getLogger().info("AnalyzeModule enabled with " + analyzers.size() + " analyzers.");
    }

    @Override
    protected void onDisable() {
        if (pluginProfiler != null) {
            pluginProfiler.stopProfiling();
        }
        analyzers.clear();
    }

    public List<ILagAnalyzer> getAnalyzers() {
        return analyzers;
    }

    public EntityTracker getEntityTracker() {
        return entityTracker;
    }

    public PluginProfiler getPluginProfiler() {
        return pluginProfiler;
    }
}
