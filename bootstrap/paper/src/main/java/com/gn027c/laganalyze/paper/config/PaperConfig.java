package com.gn027c.laganalyze.paper.config;

import com.gn027c.laganalyze.api.ILagAnalyzeConfig;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;

/**
 * Wrapper for Bukkit ConfigurationSection, implements ILagAnalyzeConfig.
 */
public class PaperConfig implements ILagAnalyzeConfig {
    private final ConfigurationSection config;

    public PaperConfig(ConfigurationSection config) {
        this.config = config;
    }

    @Override
    public String getString(String path) {
        return config.getString(path);
    }

    @Override
    public String getString(String path, String def) {
        return config.getString(path, def);
    }

    @Override
    public int getInt(String path) {
        return config.getInt(path);
    }

    @Override
    public int getInt(String path, int def) {
        return config.getInt(path, def);
    }

    @Override
    public boolean getBoolean(String path) {
        return config.getBoolean(path);
    }

    @Override
    public boolean getBoolean(String path, boolean def) {
        return config.getBoolean(path, def);
    }

    @Override
    public List<String> getStringList(String path) {
        return config.getStringList(path);
    }

    @Override
    public Object get(String path) {
        return config.get(path);
    }

    public ConfigurationSection getSection(String path) {
        return config.getConfigurationSection(path);
    }

    public ConfigurationSection getConfig() {
        return config;
    }
}
