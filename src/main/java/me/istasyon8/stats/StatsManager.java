package me.istasyon8.stats;

import me.istasyon8.Istasyon8Plugin;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

public class StatsManager {

    public record Stats(int wins, int losses, int bestProgress, long bestTimeMs) {}

    private static final Object LOCK = new Object();

    private final Istasyon8Plugin plugin;
    private final File file;
    private final YamlConfiguration cfg;

    public StatsManager(Istasyon8Plugin plugin) {
        this.plugin = plugin;
        plugin.getDataFolder().mkdirs();
        this.file = new File(plugin.getDataFolder(), "data.yml");
        this.cfg = YamlConfiguration.loadConfiguration(file);
    }

    public Stats get(UUID id) {
        String b = "players." + id + ".";
        return new Stats(cfg.getInt(b + "wins"), cfg.getInt(b + "losses"),
                cfg.getInt(b + "best-progress"), cfg.getLong(b + "best-time", 0L));
    }

    public void recordWin(Player p, long timeMs) {
        String b = "players." + p.getUniqueId() + ".";
        cfg.set(b + "name", p.getName());
        cfg.set(b + "wins", cfg.getInt(b + "wins") + 1);
        cfg.set(b + "best-progress", Math.max(cfg.getInt(b + "best-progress"),
                plugin.getConfig().getInt("required-stations", 8)));
        long best = cfg.getLong(b + "best-time", 0L);
        if (best == 0L || timeMs < best) cfg.set(b + "best-time", timeMs);
        saveAsync();
    }

    public void recordFail(Player p, int progress) {
        String b = "players." + p.getUniqueId() + ".";
        cfg.set(b + "name", p.getName());
        cfg.set(b + "losses", cfg.getInt(b + "losses") + 1);
        cfg.set(b + "best-progress", Math.max(cfg.getInt(b + "best-progress"), progress));
        saveAsync();
    }

    /** En çok kazananlar: (isim -> galibiyet). */
    public List<Map.Entry<String, Integer>> top(int n) {
        List<Map.Entry<String, Integer>> list = new ArrayList<>();
        ConfigurationSection s = cfg.getConfigurationSection("players");
        if (s != null) {
            for (String key : s.getKeys(false)) {
                int wins = s.getInt(key + ".wins");
                if (wins > 0) list.add(Map.entry(s.getString(key + ".name", key), wins));
            }
        }
        list.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
        return list.size() > n ? list.subList(0, n) : list;
    }

    public void saveAsync() {
        String data = cfg.saveToString();
        if (!plugin.isEnabled()) {
            write(data);
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> write(data));
    }

    public void saveNow() {
        write(cfg.saveToString());
    }

    private void write(String data) {
        synchronized (LOCK) {
            try {
                Files.writeString(file.toPath(), data, StandardCharsets.UTF_8);
            } catch (IOException e) {
                plugin.getLogger().severe("data.yml kaydedilemedi: " + e.getMessage());
            }
        }
    }
}
