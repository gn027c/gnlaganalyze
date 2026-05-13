package com.gn027c.laganalyze.api;

/**
 * Định nghĩa các loại nguồn gây lag.
 */
public enum LagType {
    CPU,
    RAM,
    CHUNK,
    ENTITY,
    WORLD,
    PLUGIN,
    DATAPACK,
    PLAYER,
    OTHER
}
