package me.istasyon8.anomaly;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.arena.AnomalyPoint;
import me.istasyon8.game.GameSession;
import org.bukkit.Material;

import java.util.List;

/** Normalde olmayan bir nesne (kafa, bank, açık kapı...) ortaya çıkar. */
public class ExtraObjectAnomaly extends BlockChangeAnomaly {

    public ExtraObjectAnomaly(Istasyon8Plugin plugin, GameSession session, List<AnomalyPoint> points) {
        super(plugin, session, points, Material.SKELETON_SKULL);
    }
}
