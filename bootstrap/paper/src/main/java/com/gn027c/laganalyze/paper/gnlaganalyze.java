package com.gn027c.laganalyze.paper;

import com.gn027c.laganalyze.core.config.LanguageManager;
import com.gn027c.laganalyze.core.config.MessageService;
import com.gn027c.laganalyze.core.manager.ModuleManager;
import com.gn027c.laganalyze.paper.config.PaperConfig;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public class gnlaganalyze extends JavaPlugin {
    private static gnlaganalyze instance;
    private BukkitAudiences adventure;

    private MessageService messageService;
    private LanguageManager languageManager;
    private ModuleManager moduleManager;
    private PaperConfig mainConfig;

    @Override
    public void onEnable() {
        instance = this;
        this.adventure = BukkitAudiences.create(this);

        try {
            getLogger().info("--- Starting gnlaganalyze ---");

            // 1. Setup Config & Language
            saveDefaultConfig();
            this.mainConfig = new PaperConfig(getConfig());

            this.messageService = new MessageService();
            this.languageManager = new LanguageManager(messageService);
            loadLanguage();

            // 2. Setup Modules
            this.moduleManager = new ModuleManager();
            this.moduleManager.registerModule(new AnalyzeModule(this));
            this.moduleManager.registerModule(new com.gn027c.laganalyze.paper.gui.GUIModule(this));
            
            this.moduleManager.enableModules();

            // 3. Register Commands
            revxrsal.commands.bukkit.BukkitCommandHandler handler = revxrsal.commands.bukkit.BukkitCommandHandler.create(this);
            handler.register(new com.gn027c.laganalyze.paper.command.LagAnalyzeCommand(this));
            handler.registerBrigadier();
            
            getLogger().info("--- gnlaganalyze is ready! ---");
        } catch (Exception e) {
            getLogger().severe("Failed to enable gnlaganalyze!");
            e.printStackTrace();
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (this.moduleManager != null) {
            this.moduleManager.disableModules();
        }

        if (this.adventure != null) {
            this.adventure.close();
            this.adventure = null;
        }

        instance = null;
    }

    public void loadLanguage() {
        String lang = mainConfig.getString("settings.language", "vi");
        String fileName = "languages/" + lang + ".yml";
        File file = new File(getDataFolder(), fileName);

        if (!file.exists()) {
            saveResource(fileName, false);
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        this.languageManager.setLangConfig(new PaperConfig(yaml));
    }

    public void reloadPlugin() {
        reloadConfig();
        this.mainConfig = new PaperConfig(getConfig());
        loadLanguage();
        getLogger().info("Plugin has been reloaded.");
    }

    public static gnlaganalyze getInstance() {
        return instance;
    }

    public BukkitAudiences adventure() {
        return this.adventure;
    }

    public Audience getAudience(Object obj) {
        if (obj instanceof Audience) return (Audience) obj;
        return adventure().sender((org.bukkit.command.CommandSender) obj);
    }

    public MessageService getMessageService() {
        return messageService;
    }

    public LanguageManager getLanguageManager() {
        return languageManager;
    }

    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    public PaperConfig getMainConfig() {
        return mainConfig;
    }
}
