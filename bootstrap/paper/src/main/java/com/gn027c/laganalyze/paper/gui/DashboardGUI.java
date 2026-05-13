package com.gn027c.laganalyze.paper.gui;

import com.gn027c.laganalyze.api.AnalysisResult;
import com.gn027c.laganalyze.api.ILagAnalyzer;
import com.gn027c.laganalyze.api.LagType;
import com.gn027c.laganalyze.paper.AnalyzeModule;
import com.gn027c.laganalyze.paper.gnlaganalyze;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Giao diện Dashboard chính hiển thị các chỉ số Lag.
 */
public class DashboardGUI {
    private final gnlaganalyze plugin;
    private final Inventory inventory;

    public DashboardGUI(gnlaganalyze plugin) {
        this.plugin = plugin;
        this.inventory = Bukkit.createInventory(null, 54,
                plugin.getMessageService().parse("§8» §6§lgnLagAnalyze §8| §fDashboard"));
        setupBorder();
    }

    private void setupBorder() {
        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) {
            if (i < 9 || i >= 45 || i % 9 == 0 || i % 9 == 8) {
                inventory.setItem(i, filler);
            }
        }
    }

    public void open(Player player) {
        player.openInventory(inventory);
        refresh();
    }

    public void refresh() {
        AnalyzeModule analyzeModule = plugin.getModuleManager().getModule(AnalyzeModule.class).orElse(null);
        if (analyzeModule == null)
            return;

        List<ILagAnalyzer> analyzers = analyzeModule.getAnalyzers();
        List<CompletableFuture<AnalysisResult>> futures = new ArrayList<>();
        for (ILagAnalyzer analyzer : analyzers) {
            futures.add(analyzer.analyze());
        }

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).thenAccept(v -> {
            List<AnalysisResult> results = new ArrayList<>();
            for (CompletableFuture<AnalysisResult> future : futures) {
                try {
                    results.add(future.join());
                } catch (Exception ignored) {
                }
            }

            Bukkit.getScheduler().runTask(plugin, () -> {
                int[] slots = { 20, 21, 22, 23, 24, 29, 30, 31, 32, 33 };
                for (int i = 0; i < results.size(); i++) {
                    int slot = slots[i % slots.length];
                    inventory.setItem(slot, createAnalyzerItem(results.get(i), results));
                }
            });
        });
    }

    private ItemStack createAnalyzerItem(AnalysisResult result, List<AnalysisResult> allResults) {
        Material material = getMaterialForType(result.getType());
        String color = result.getScore() > 70 ? "§c" : (result.getScore() > 40 ? "§e" : "§a");

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(plugin.getMessageService().parse(color + "§l" + result.getType().name()));

        List<Component> lore = new ArrayList<>();
        lore.add(plugin.getMessageService().parse("§8§m-----------------------"));
        lore.add(plugin.getMessageService().parse(" §fTrạng thái: " + color + getStatus(result.getScore())));
        lore.add(plugin.getMessageService().parse(" §fĐiểm số: " + color + String.format("%.1f", result.getScore())));

        // Xóa các mã cũ và thay thế bằng định dạng mới sạch sẽ hơn
        if (result.getType() == LagType.RAM) {
            lore.add(plugin.getMessageService().parse(" "));
            lore.add(plugin.getMessageService().parse(" §8» §7§m-------------------§f §8«"));

            if (result.getMetadata().containsKey("top_world")) {
                lore.add(plugin.getMessageService().parse(" §fWorld tải nhất: §6" +
                        result.getMetadata().get("top_world")));
            }
            if (result.getMetadata().containsKey("total_entities")) {
                lore.add(plugin.getMessageService().parse(" §fTổng thực thể: §b" +
                        result.getMetadata().get("total_entities")));
            }
            if (result.getMetadata().containsKey("total_chunks")) {
                lore.add(plugin.getMessageService().parse(" §fTổng Chunk: §b" +
                        result.getMetadata().get("total_chunks")));
            }
        }

        // Bảng CPU (Process vs System)
        if (result.getType() == LagType.CPU && result.getMetadata().containsKey("process_load")) {
            lore.add(plugin.getMessageService().parse(" "));

            double process = (double) result.getMetadata().get("process_load");
            double system = (double) result.getMetadata().get("system_load");
            double gc = (double) result.getMetadata().getOrDefault("gc_usage", 0.0);
            int threads = (int) result.getMetadata().getOrDefault("thread_count", 0);

            String pStr = String.format("%.1f%%", process);
            String sStr = String.format("%.1f%%", system);
            String gStr = String.format("%.1f%%", gc);

            int maxPercentWidth = getPixelWidth("CPU (%)");
            maxPercentWidth = Math.max(maxPercentWidth, getPixelWidth(pStr));
            maxPercentWidth = Math.max(maxPercentWidth, getPixelWidth(sStr));
            maxPercentWidth = Math.max(maxPercentWidth, getPixelWidth(gStr));

            lore.add(plugin.getMessageService()
                    .parse(" §7CPU (%)" + getPadding("CPU (%)", maxPercentWidth) + " §8| §7Loại"));
            lore.add(plugin.getMessageService().parse(" §8» §7§m-------------------§f §8«"));

            lore.add(plugin.getMessageService()
                    .parse(" §e" + pStr + getPadding(pStr, maxPercentWidth) + " §8| §aTiến trình (JVM)"));
            lore.add(plugin.getMessageService()
                    .parse(" §e" + sStr + getPadding(sStr, maxPercentWidth) + " §8| §6Hệ thống (OS)"));
            lore.add(plugin.getMessageService()
                    .parse(" §e" + gStr + getPadding(gStr, maxPercentWidth) + " §8| §bDọn rác (GC)"));
            
            // Bảng phân bổ CPU chi tiết (100% max của toàn máy)
            List<String> catList = (List<String>) result.getMetadata().get("cat_list");
            if (catList != null && !catList.isEmpty()) {
                lore.add(plugin.getMessageService().parse(" "));
                lore.add(plugin.getMessageService().parse(" §e» §fChi tiết các luồng JVM:"));
                
                int cores = (int) result.getMetadata().getOrDefault("processors", 1);
                
                // Thu thập và chuẩn hóa dữ liệu (về % của tổng máy)
                Map<String, Double> normalizedCats = new HashMap<>();
                for (String cat : catList) {
                    double rawPct = (double) result.getMetadata().get("cat_" + cat);
                    normalizedCats.put(cat, rawPct / cores);
                }
                // Thêm GC vào danh sách nếu có
                normalizedCats.put("Dọn rác (GC)", gc / cores);

                int mw = getPixelWidth("CPU (%)");
                for (double val : normalizedCats.values()) {
                    mw = Math.max(mw, getPixelWidth(String.format("%.1f%%", val)));
                }
                final int finalMw = mw;

                lore.add(plugin.getMessageService().parse(" §7CPU (%)" + getPadding("CPU (%)", mw) + " §8| §7Thành phần"));
                lore.add(plugin.getMessageService().parse(" §8» §7§m-------------------§f §8«"));
                
                // Hiển thị các nhóm luồng
                normalizedCats.entrySet().stream()
                    .sorted((e1, e2) -> Double.compare(e2.getValue(), e1.getValue()))
                    .forEach(entry -> {
                        String pctStr = String.format("%.1f%%", entry.getValue());
                        String threadColor = entry.getKey().contains("Main") ? "§d" : 
                                      entry.getKey().contains("GC") ? "§b" : "§f";
                        lore.add(plugin.getMessageService().parse(String.format(" %s%s%s §8| %s%s", 
                            threadColor, pctStr, getPadding(pctStr, finalMw), threadColor, entry.getKey())));
                    });
            }

            lore.add(plugin.getMessageService().parse(" "));
            lore.add(plugin.getMessageService().parse(" §fTổng số luồng: §b" + threads));

            // Bổ sung: Các tác vụ nội tại Minecraft (Internal) từ Profiler
            allResults.stream()
                    .filter(r -> r.getMetadata().containsKey("internal_list"))
                    .findFirst()
                    .ifPresent(profilerResult -> {
                        List<String> internals = (List<String>) profilerResult.getMetadata().get("internal_list");
                        if (!internals.isEmpty()) {
                            lore.add(plugin.getMessageService().parse(" "));

                            int maxIntWidth = getPixelWidth("CPU (%)");
                            for (int i = 0; i < internals.size(); i++) {
                                double pct = (double) profilerResult.getMetadata().get("internal_pct_" + i);
                                maxIntWidth = Math.max(maxIntWidth, getPixelWidth(String.format("%.1f%%", pct)));
                            }

                            lore.add(plugin.getMessageService()
                                    .parse(" §7CPU (%)" + getPadding("CPU (%)", maxIntWidth) + " §8| §7Tác vụ"));
                            lore.add(plugin.getMessageService().parse(" §8» §7§m-------------------§f §8«"));

                            for (int i = 0; i < internals.size(); i++) {
                                String name = internals.get(i);
                                double pct = (double) profilerResult.getMetadata().get("internal_pct_" + i);
                                String pctStr = String.format("%.1f%%", pct);
                                lore.add(plugin.getMessageService().parse(String.format(" §e%s%s §8| §d%s", pctStr,
                                        getPadding(pctStr, maxIntWidth), name.replace("§dInternal: ", ""))));
                            }
                        }
                    });
            
            lore.add(plugin.getMessageService().parse(" "));
            lore.add(plugin.getMessageService().parse(" §8» §7Ghi chú: Profiler chỉ đo luồng chính"));
            lore.add(plugin.getMessageService().parse(" §8  §7(Main Thread). Các luồng khác như"));
            lore.add(plugin.getMessageService().parse(" §8  §7GC, Async, Network không nằm trong đây."));
        }

        // Bảng Plugin (Chỉ hiển thị plugin thực tế)
        if (result.getType() == LagType.PLUGIN && result.getMetadata().containsKey("plugin_list")) {
            List<String> plugins = (List<String>) result.getMetadata().get("plugin_list");
            if (!plugins.isEmpty()) {
                lore.add(plugin.getMessageService().parse(" "));

                int maxPercentWidth = getPixelWidth("CPU (%)");
                for (int i = 0; i < plugins.size(); i++) {
                    double usage = (double) result.getMetadata().get("plugin_pct_" + i);
                    maxPercentWidth = Math.max(maxPercentWidth, getPixelWidth(String.format("%.1f%%", usage)));
                }

                lore.add(plugin.getMessageService()
                        .parse(" §7CPU (%)" + getPadding("CPU (%)", maxPercentWidth) + " §8| §7Plugin"));
                lore.add(plugin.getMessageService().parse(" §8» §7§m------------------- §8«"));

                for (int i = 0; i < plugins.size(); i++) {
                    String name = plugins.get(i);
                    double usage = (double) result.getMetadata().get("plugin_pct_" + i);
                    String pctStr = String.format("%.1f%%", usage);
                    lore.add(plugin.getMessageService().parse(
                            String.format(" §e%s%s §8| §6%s", pctStr, getPadding(pctStr, maxPercentWidth), name)));
                }
            }
        }

        // Bảng Datapack
        if (result.getType() == LagType.DATAPACK && result.getMetadata().containsKey("pack_names")) {
            List<String> packs = (List<String>) result.getMetadata().get("pack_names");
            if (!packs.isEmpty()) {
                lore.add(plugin.getMessageService().parse(" "));
                lore.add(plugin.getMessageService().parse(" §8» §7§m------------------- §8«"));
                for (int i = 0; i < Math.min(5, packs.size()); i++) {
                    lore.add(plugin.getMessageService().parse("   §a" + packs.get(i)));
                }
                if (packs.size() > 5) {
                    lore.add(plugin.getMessageService().parse("   §8... và " + (packs.size() - 5) + " gói khác"));
                }
            }
        }

        // Bảng Entity Types
        if (result.getType() == LagType.ENTITY && result.getMetadata().containsKey("entity_types_list")) {
            lore.add(plugin.getMessageService().parse(" "));
            List<String> types = (List<String>) result.getMetadata().get("entity_types_list");

            // Tính toán độ rộng tối đa của cột Số lượng
            int maxCountWidth = getPixelWidth("Số lượng");
            for (String type : types) {
                int count = (int) result.getMetadata().get("entity_type_" + type);
                maxCountWidth = Math.max(maxCountWidth, getPixelWidth(String.valueOf(count)));
            }

            lore.add(plugin.getMessageService()
                    .parse(" §7Số lượng" + getPadding("Số lượng", maxCountWidth) + " §8| §7Loại thực thể"));
            lore.add(plugin.getMessageService().parse(" §8» §7§m------------------- §8«"));

            for (String type : types) {
                int count = (int) result.getMetadata().get("entity_type_" + type);
                String countStr = String.valueOf(count);
                String padding = getPadding(countStr, maxCountWidth);
                lore.add(plugin.getMessageService()
                        .parse(String.format(" §e%s%s §8| §b%s", countStr, padding, type)));
            }
        }

        lore.add(plugin.getMessageService().parse("§8§m-----------------------"));

        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private Material getMaterialForType(LagType type) {
        return switch (type) {
            case CPU -> Material.NETHER_STAR;
            case RAM -> Material.KNOWLEDGE_BOOK;
            case ENTITY -> Material.ZOMBIE_HEAD;
            case PLUGIN -> Material.COMMAND_BLOCK;
            case DATAPACK -> Material.CHEST;
            case WORLD -> Material.GRASS_BLOCK;
            case CHUNK -> Material.MAP;
            case PLAYER -> Material.PLAYER_HEAD;
            default -> Material.PAPER;
        };
    }

    private String getStatus(double score) {
        if (score > 70)
            return "Cực kỳ tệ (LAG)";
        if (score > 40)
            return "Cảnh báo";
        return "Ổn định";
    }

    private ItemStack createItem(Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(plugin.getMessageService().parse(name));
        item.setItemMeta(meta);
        return item;
    }

    private int getPixelWidth(String text) {
        int width = 0;
        for (char c : text.toCharArray()) {
            switch (c) {
                case 'i':
                case '!':
                case '.':
                case ',':
                case ':':
                case ';':
                case '|':
                case '\'':
                case '`':
                    width += 2;
                    break;
                case 'l':
                    width += 3;
                    break;
                case 'I':
                case 't':
                case ' ':
                case '(':
                case ')':
                case '[':
                case ']':
                case '*':
                case '"':
                    width += 4;
                    break;
                case 'f':
                case 'k':
                case '<':
                case '>':
                    width += 5;
                    break;
                case '@':
                case '~':
                    width += 7;
                    break;
                default:
                    width += 6;
                    break;
            }
        }
        return width;
    }

    private String getPadding(String text, int targetPixelWidth) {
        int width = getPixelWidth(text);
        int neededSpaces = Math.max(0, (targetPixelWidth - width) / 4);
        return " ".repeat(neededSpaces);
    }
}
