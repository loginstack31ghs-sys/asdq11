package me.istasyon8.game;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.arena.Arena;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class GameManager {

    private final Istasyon8Plugin plugin;
    private final Map<UUID, GameSession> sessions = new HashMap<>();
    private BukkitTask ticker;

    public GameManager(Istasyon8Plugin plugin) {
        this.plugin = plugin;
    }

    /** Ana döngü: tetikleyici kontrolü (2 tick) ve actionbar (her 20 tick). */
    public void start() {
        ticker = new BukkitRunnable() {
            int n = 0;

            @Override
            public void run() {
                n++;
                for (GameSession s : new ArrayList<>(sessions.values())) {
                    s.tick();
                    if (n % 10 == 0) s.sendActionBar();
                }
            }
        }.runTaskTimer(plugin, 20L, 2L);
    }

    public boolean isPlaying(Player p) {
        return sessions.containsKey(p.getUniqueId());
    }

    public GameSession getSession(Player p) {
        return sessions.get(p.getUniqueId());
    }

    /** @return hata mesajı, başarılıysa null */
    public String join(Player p, Arena arena) {
        if (isPlaying(p)) return "Zaten bir oyundasın. Çıkmak için /istasyon leave";
        if (!arena.isConfigured()) return "Arena hazır değil (spawn, forward ve backward ayarlanmalı).";
        if (arena.getPlayers().size() >= plugin.getConfig().getInt("max-players-per-arena", 8)) return "Arena dolu.";

        GameSession session = new GameSession(plugin, p, arena);
        sessions.put(p.getUniqueId(), session);

        // Aynı arenadaki oyuncular birbirini görmesin
        for (UUID other : arena.getPlayers()) {
            Player op = Bukkit.getPlayer(other);
            if (op == null) continue;
            p.hidePlayer(plugin, op);
            op.hidePlayer(plugin, p);
        }
        arena.getPlayers().add(p.getUniqueId());
        session.start();
        return null;
    }

    public void leave(Player p) {
        GameSession s = sessions.remove(p.getUniqueId());
        if (s == null) return;
        Arena arena = s.getArena();
        arena.getPlayers().remove(p.getUniqueId());

        for (UUID other : arena.getPlayers()) {
            Player op = Bukkit.getPlayer(other);
            if (op == null) continue;
            p.showPlayer(plugin, op);
            op.showPlayer(plugin, p);
        }
        s.end();
    }

    public void endAll() {
        for (GameSession s : new ArrayList<>(sessions.values())) leave(s.getPlayer());
    }

    public void shutdown() {
        if (ticker != null) ticker.cancel();
        endAll();
    }
}
