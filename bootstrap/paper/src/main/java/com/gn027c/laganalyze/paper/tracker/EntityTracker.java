package com.gn027c.laganalyze.paper.tracker;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Theo dõi mật độ thực thể theo thời gian thực.
 */
public class EntityTracker implements Listener {
    private final Map<String, Integer> chunkEntityCounts = new ConcurrentHashMap<>();
    private final Map<org.bukkit.entity.EntityType, Integer> entityTypeCounts = new ConcurrentHashMap<>();

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawn(EntitySpawnEvent event) {
        updateCount(event.getLocation().getChunk(), 1);
        entityTypeCounts.compute(event.getEntityType(), (k, v) -> (v == null ? 0 : v) + 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent event) {
        updateCount(event.getEntity().getLocation().getChunk(), -1);
        entityTypeCounts.compute(event.getEntityType(), (k, v) -> Math.max(0, (v == null ? 0 : v) - 1));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent event) {
        chunkEntityCounts.put(toKey(event.getChunk()), event.getChunk().getEntities().length);
        // Cập nhật loại thực thể khi load chunk là việc tốn tài nguyên, 
        // tạm thời chấp nhận sai số nhỏ từ event spawn/death.
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkUnload(ChunkUnloadEvent event) {
        chunkEntityCounts.remove(toKey(event.getChunk()));
    }

    private void updateCount(Chunk chunk, int delta) {
        String key = toKey(chunk);
        chunkEntityCounts.compute(key, (k, v) -> (v == null ? 0 : v) + delta);
    }

    public Map<String, Integer> getChunkEntityCounts() {
        return chunkEntityCounts;
    }

    public Map<org.bukkit.entity.EntityType, Integer> getEntityTypeCounts() {
        return entityTypeCounts;
    }

    private String toKey(Chunk chunk) {
        return chunk.getWorld().getName() + ":" + chunk.getX() + ":" + chunk.getZ();
    }
}
