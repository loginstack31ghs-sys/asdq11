package me.istasyon8.anomaly;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.arena.AnomalyPoint;
import me.istasyon8.game.GameSession;

import java.util.List;
import java.util.Locale;

public enum AnomalyType {
    BLOCK_CHANGE(BlockChangeAnomaly::new, false),
    LIGHT_FLICKER(LightFlickerAnomaly::new, true),
    STALKER_NPC(StalkerAnomaly::new, false),
    SOUND_ANOMALY(SoundAnomaly::new, true),
    EXTRA_OBJECT(ExtraObjectAnomaly::new, false),
    TELEPORT_SIGN(TeleportSignAnomaly::new, false),
    GRAVITY_DROP(GravityDropAnomaly::new, false),
    PLAYER_MIRROR(PlayerMirrorAnomaly::new, false);

    @FunctionalInterface
    public interface Factory {
        Anomaly create(Istasyon8Plugin plugin, GameSession session, List<AnomalyPoint> points);
    }

    private final Factory factory;
    private final boolean alwaysAvailable;

    AnomalyType(Factory factory, boolean alwaysAvailable) {
        this.factory = factory;
        this.alwaysAvailable = alwaysAvailable;
    }

    public Factory factory() { return factory; }

    /** Hiç nokta kaydedilmese bile çalışabilen anomali mi? */
    public boolean isAlwaysAvailable() { return alwaysAvailable; }

    /** "BLOCK_CHANGE-kirmizi-hali" gibi bir kimlikten tipi çözer. */
    public static AnomalyType fromId(String id) {
        if (id == null || id.isEmpty()) return null;
        int i = id.indexOf('-');
        String t = (i < 0 ? id : id.substring(0, i)).toUpperCase(Locale.ROOT);
        try {
            return valueOf(t);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** TİP veya TİP-varyant biçimine normalleştirir. */
    public static String normalizeId(String raw) {
        int i = raw.indexOf('-');
        if (i < 0) return raw.toUpperCase(Locale.ROOT);
        return raw.substring(0, i).toUpperCase(Locale.ROOT) + "-" + raw.substring(i + 1).toLowerCase(Locale.ROOT);
    }
}
