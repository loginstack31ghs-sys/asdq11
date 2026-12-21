package me.istasyon8.anomaly;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.arena.AnomalyPoint;
import me.istasyon8.game.GameSession;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;

import java.util.List;

/** Tavandan kan (kırmızı parçacık) damlar. */
public class GravityDropAnomaly extends Anomaly {

    public GravityDropAnomaly(Istasyon8Plugin plugin, GameSession session, List<AnomalyPoint> points) {
        super(plugin, session, points);
    }

    @Override
    protected void onStart() {
        final double height = plugin.getConfig().getDouble("gravity-drop.height", 3.0);
        final double[] fall = new double[points.size()];
        for (int i = 0; i < fall.length; i++) fall[i] = rnd.nextDouble() * height;
        final Particle.DustOptions blood = new Particle.DustOptions(Color.fromRGB(140, 0, 0), 1.3f);

        timer(() -> {
            for (int i = 0; i < fall.length; i++) {
                Location base = points.get(i).location();
                fall[i] += 0.35;
                if (fall[i] > height) {
                    fall[i] = 0;
                    Location floor = base.clone().subtract(0, height, 0);
                    player.spawnParticle(Particle.DUST, floor, 8, 0.15, 0.02, 0.15, 0, blood);
                    player.playSound(floor, Sound.BLOCK_POINTED_DRIPSTONE_DRIP_LAVA, 0.7f, 1.0f);
                }
                Location at = base.clone().subtract(0, fall[i], 0);
                player.spawnParticle(Particle.DUST, at, 2, 0.03, 0.03, 0.03, 0, blood);
            }
        }, 1L, 2L);
    }
}
