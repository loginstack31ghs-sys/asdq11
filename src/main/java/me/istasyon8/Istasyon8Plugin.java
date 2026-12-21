package me.istasyon8;

import me.istasyon8.anomaly.AnomalyManager;
import me.istasyon8.arena.ArenaManager;
import me.istasyon8.command.IstasyonCommand;
import me.istasyon8.game.GameManager;
import me.istasyon8.listener.GameListener;
import me.istasyon8.stats.StatsManager;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class Istasyon8Plugin extends JavaPlugin {

    private ArenaManager arenaManager;
    private StatsManager statsManager;
    private AnomalyManager anomalyManager;
    private GameManager gameManager;
    private NamespacedKey npcKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        npcKey = new NamespacedKey(this, "npc_arena");

        arenaManager = new ArenaManager(this);
        arenaManager.load();
        statsManager = new StatsManager(this);
        anomalyManager = new AnomalyManager(this);
        gameManager = new GameManager(this);

        IstasyonCommand handler = new IstasyonCommand(this);
        PluginCommand cmd = getCommand("istasyon");
        if (cmd != null) {
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        }
        getServer().getPluginManager().registerEvents(new GameListener(this), this);

        gameManager.start();
        getLogger().info("8. İstasyon etkinleştirildi. Arena sayısı: " + arenaManager.getArenas().size());
    }

    @Override
    public void onDisable() {
        if (gameManager != null) gameManager.shutdown();
        if (arenaManager != null) arenaManager.save();
        if (statsManager != null) statsManager.saveNow();
    }

    public void reloadAll() {
        gameManager.endAll();
        reloadConfig();
        arenaManager.load();
    }

    public ArenaManager getArenaManager() { return arenaManager; }
    public StatsManager getStatsManager() { return statsManager; }
    public AnomalyManager getAnomalyManager() { return anomalyManager; }
    public GameManager getGameManager() { return gameManager; }
    public NamespacedKey getNpcKey() { return npcKey; }
}
