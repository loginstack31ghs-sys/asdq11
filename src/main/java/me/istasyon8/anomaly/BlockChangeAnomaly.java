package me.istasyon8.anomaly;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.arena.AnomalyPoint;
import me.istasyon8.game.GameSession;
import org.bukkit.Material;

import java.util.List;

/** Kaydedilen blokları (poster, halı vb.) oyuncuya farklı bir blokmuş gibi gösterir. */
public class BlockChangeAnomaly extends Anomaly {

    private final Material fallback;

    public BlockChangeAnomaly(Istasyon8Plugin plugin, GameSession session, List<AnomalyPoint> points) {
        this(plugin, session, points, Material.RED_WOOL);
    }

    protected BlockChangeAnomaly(Istasyon8Plugin plugin, GameSession session, List<AnomalyPoint> points, Material fallback) {
        super(plugin, session, points);
        this.fallback = fallback;
    }

    @Override
    protected void onStart() {
        for (AnomalyPoint p : points) {
            sendBlock(p.location(), material(p.data(), fallback).createBlockData());
        }
    }
}
