package com.gn027c.laganalyze.api;

import java.util.List;

/**
 * Interface for plugin configuration.
 */
public interface ILagAnalyzeConfig {

    String getString(String path);

    String getString(String path, String def);

    int getInt(String path);

    int getInt(String path, int def);

    boolean getBoolean(String path);

    boolean getBoolean(String path, boolean def);

    List<String> getStringList(String path);

    Object get(String path);
}
