package me.istasyon8.anomaly;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.arena.AnomalyPoint;
import me.istasyon8.game.GameSession;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Lightable;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lambalar yanıp söner, ara sıra kısa süreli körlük/karanlık darbesi gelir. */
public class LightFlickerAnomaly extends Anomaly {

    private final Map<Location, BlockData> offStates = new LinkedHashMap<>();

    public LightFlickerAnomaly(Istasyon8Plugin plugin, GameSession session, List<AnomalyPoint> points) {
        super(plugin, session, points);
    }

    @Override
    protected void onStart() {
        for (AnomalyPoint p : points) {
            Location loc = p.location();
            BlockData orig = loc.getBlock().getBlockData();
            BlockData off;
            if (orig instanceof Lightable) {
                Lightable copy = (Lightable) orig.clone();
                copy.setLit(false);
                off = copy;
            } else {
                off = Material.POLISHED_BLACKSTONE.createBlockData();
            }
            offStates.put(loc, off);
        }

        timer(() -> {
            for (Map.Entry<Location, BlockData> e : offStates.entrySet()) {
                if (rnd.nextDouble() < 0.5) sendBlock(e.getKey(), e.getValue());
                else restoreBlock(e.getKey());
            }
        }, 5L, 3L);

        timer(() -> {
            if (rnd.nextInt(100) < 35) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 12, 0, false, false, false));
                player.playSound(player.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.6f, 1.6f);
            }
        }, 30L, 20L);
    }

    @Override
    protected void onStop() {
        player.removePotionEffect(PotionEffectType.BLINDNESS);
    }
}
