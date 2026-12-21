package me.istasyon8.anomaly;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.arena.AnomalyPoint;
import me.istasyon8.game.GameSession;
import org.bukkit.Sound;

import java.util.List;

/** Arkadan gelen ayak sesleri, fısıltılar, kapı çarpmaları. Hiç nokta gerektirmez. */
public class SoundAnomaly extends Anomaly {

    public SoundAnomaly(Istasyon8Plugin plugin, GameSession session, List<AnomalyPoint> points) {
        super(plugin, session, points);
    }

    @Override
    protected void onStart() {
        scheduleNext(30L + rnd.nextInt(30));
    }

    private void scheduleNext(long delay) {
        later(() -> {
            trigger();
            scheduleNext(60L + rnd.nextInt(80));
        }, delay);
    }

    private void trigger() {
        switch (rnd.nextInt(4)) {
            case 0 -> {
                for (int i = 0; i < 8; i++) {
                    final int step = i;
                    later(() -> player.playSound(behind(7.0 - step * 0.8),
                            Sound.BLOCK_DEEPSLATE_TILES_STEP, 1.2f, 0.8f), i * 3L);
                }
            }
            case 1 -> player.playSound(behind(5.0),
                    rnd.nextBoolean() ? Sound.BLOCK_IRON_DOOR_CLOSE : Sound.BLOCK_WOODEN_DOOR_CLOSE, 1.3f, 0.7f);
            case 2 -> player.playSound(behind(2.0),
                    rnd.nextBoolean() ? Sound.ENTITY_VEX_AMBIENT : Sound.ENTITY_PHANTOM_AMBIENT, 0.8f, 0.5f);
            default -> player.playSound(behind(3.0), Sound.ENTITY_WARDEN_NEARBY_CLOSE, 0.9f, 0.9f);
        }
    }
}
