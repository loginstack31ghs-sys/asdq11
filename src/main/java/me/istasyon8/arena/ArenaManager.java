package me.istasyon8.arena;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.util.LocUtil;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class ArenaManager {

    private final Istasyon8Plugin plugin;
    private final File file;
    private final Map<String, Arena> arenas = new LinkedHashMap<>();
    private Location lobby;

    public ArenaManager(Istasyon8Plugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "arenas.yml");
    }

    public void load() {
        arenas.clear();
        lobby = null;
        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        lobby = LocUtil.deserialize(cfg.getString("lobby"));

        ConfigurationSection root = cfg.getConfigurationSection("arenas");
        if (root == null) return;
        for (String name : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(name);
            if (s == null) continue;
            Arena a = new Arena(name);
            a.setSpawn(LocUtil.deserialize(s.getString("spawn")));
            a.setSign(LocUtil.deserialize(s.getString("sign")));
            a.setForward(Region.parse(s.getString("forward")));
            a.setBackward(Region.parse(s.getString("backward")));

            ConfigurationSection an = s.getConfigurationSection("anomalies");
            if (an != null) {
                for (String id : an.getKeys(false)) {
                    List<AnomalyPoint> list = new ArrayList<>();
                    for (String raw : an.getStringList(id)) {
                        AnomalyPoint p = AnomalyPoint.parse(raw);
                        if (p != null) list.add(p);
                    }
                    a.setPoints(id, list);
                }
            }
            arenas.put(name.toLowerCase(Locale.ROOT), a);
        }
    }

    public void save() {
        YamlConfiguration cfg = new YamlConfiguration();
        if (lobby != null) cfg.set("lobby", LocUtil.serialize(lobby));
        for (Arena a : arenas.values()) {
            String base = "arenas." + a.getName() + ".";
            if (a.getSpawn() != null) cfg.set(base + "spawn", LocUtil.serialize(a.getSpawn()));
            if (a.getSign() != null) cfg.set(base + "sign", LocUtil.serialize(a.getSign()));
            if (a.getForward() != null) cfg.set(base + "forward", a.getForward().serialize());
            if (a.getBackward() != null) cfg.set(base + "backward", a.getBackward().serialize());
            for (Map.Entry<String, List<AnomalyPoint>> e : a.getAnomalies().entrySet()) {
                List<String> out = new ArrayList<>();
                for (AnomalyPoint p : e.getValue()) out.add(p.serialize());
                cfg.set(base + "anomalies." + e.getKey(), out);
            }
        }
        try {
            plugin.getDataFolder().mkdirs();
            cfg.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("arenas.yml kaydedilemedi: " + ex.getMessage());
        }
    }

    public Arena get(String name) {
        return name == null ? null : arenas.get(name.toLowerCase(Locale.ROOT));
    }

    public Arena create(String name) {
        Arena a = new Arena(name);
        arenas.put(name.toLowerCase(Locale.ROOT), a);
        return a;
    }

    public void delete(String name) {
        arenas.remove(name.toLowerCase(Locale.ROOT));
    }

    public Collection<Arena> getArenas() { return arenas.values(); }
    public Location getLobby() { return lobby; }
    public void setLobby(Location lobby) { this.lobby = lobby; }
}
