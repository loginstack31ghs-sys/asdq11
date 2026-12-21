package me.istasyon8.anomaly;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.arena.Arena;
import me.istasyon8.game.GameSession;
import me.istasyon8.util.Msg;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Anomali kayıt defteri. Varsayılan fabrikalar AnomalyType'tan gelir;
 * register() ile bir tipin davranışı değiştirilebilir ya da yeni davranış eklenebilir.
 */
public class AnomalyManager {

    private final Istasyon8Plugin plugin;
    private final Map<AnomalyType, AnomalyType.Factory> factories = new EnumMap<>(AnomalyType.class);

    public AnomalyManager(Istasyon8Plugin plugin) {
        this.plugin = plugin;
        for (AnomalyType t : AnomalyType.values()) factories.put(t, t.factory());
    }

    public void register(AnomalyType type, AnomalyType.Factory factory) {
        factories.put(type, factory);
    }

    /** Arenadaki oynanabilir anomalilerden rastgele birini oluşturur (başlatmaz). */
    public Anomaly roll(GameSession session) {
        Arena arena = session.getArena();
        List<String> ids = arena.playableAnomalyIds();
        if (ids.isEmpty()) return null;

        String id = ids.get(ThreadLocalRandom.current().nextInt(ids.size()));
        AnomalyType type = AnomalyType.fromId(id);
        if (type == null) return null;

        if (plugin.getConfig().getBoolean("debug", false)
                && session.getPlayer().hasPermission("istasyon.admin")) {
            Msg.send(session.getPlayer(), "&8[debug] anomali: &f" + id);
        }
        return factories.get(type).create(plugin, session, arena.getPoints(id));
    }
}
