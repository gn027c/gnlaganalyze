package com.gn027c.laganalyze.paper.command;

import com.gn027c.laganalyze.paper.gnlaganalyze;
import com.gn027c.laganalyze.paper.gui.GUIModule;
import revxrsal.commands.annotation.Command;
import revxrsal.commands.annotation.Default;
import revxrsal.commands.annotation.Description;
import revxrsal.commands.bukkit.annotation.CommandPermission;
import org.bukkit.entity.Player;

/**
 * Các lệnh điều khiển gnlaganalyze.
 */
public class LagAnalyzeCommand {
    private final gnlaganalyze plugin;

    public LagAnalyzeCommand(gnlaganalyze plugin) {
        this.plugin = plugin;
    }

    @Command({"laganalyze", "lag", "gnlag"})
    @Description("Mở Dashboard phân tích Lag")
    @CommandPermission("gnlaganalyze.admin")
    public void main(Player player) {
        plugin.getModuleManager().getModule(GUIModule.class).ifPresent(gui -> {
            gui.getDashboard().open(player);
        });
    }

    @Command("laganalyze reload")
    @Description("Reload plugin configuration")
    @CommandPermission("gnlaganalyze.admin")
    public void reload(Player player) {
        plugin.reloadPlugin();
        plugin.getAudience(player).sendMessage(plugin.getMessageService().parse("§aPlugin đã được reload!"));
    }
}
