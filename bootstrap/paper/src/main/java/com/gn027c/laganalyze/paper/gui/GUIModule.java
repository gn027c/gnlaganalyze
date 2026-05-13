package com.gn027c.laganalyze.paper.gui;

import com.gn027c.laganalyze.core.manager.AbstractModule;
import com.gn027c.laganalyze.paper.gnlaganalyze;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.scheduler.BukkitTask;

/**
 * Module quản lý các giao diện người dùng.
 */
public class GUIModule extends AbstractModule implements Listener {
    private final gnlaganalyze plugin;
    private DashboardGUI dashboard;
    private BukkitTask refreshTask;

    public GUIModule(gnlaganalyze plugin) {
        super("GUIModule");
        this.plugin = plugin;
    }

    @Override
    protected void onEnable() {
        this.dashboard = new DashboardGUI(plugin);
        plugin.getServer().getPluginManager().registerEvents(this, plugin);

        // Tự động làm mới Dashboard mỗi giây nếu có người đang mở
        this.refreshTask = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            if (dashboard != null) {
                dashboard.refresh();
            }
        }, 20L, 20L);
    }

    @Override
    protected void onDisable() {
        if (refreshTask != null) {
            refreshTask.cancel();
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (event.getView().getTitle().contains("gnLagAnalyze")) {
            event.setCancelled(true);
        }
    }

    public DashboardGUI getDashboard() {
        return dashboard;
    }
}
