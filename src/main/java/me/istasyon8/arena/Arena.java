package me.istasyon8.arena;

import me.istasyon8.anomaly.AnomalyType;
import me.istasyon8.game.GameState;
import org.bukkit.Location;

import java.util.*;

public class Arena {

    private final String name;
    private Location spawn;
    private Location sign;
    private Region forward;
    private Region backward;
    private final Map<String, List<AnomalyPoint>> anomalies = new LinkedHashMap<>();
    private final Set<UUID> players = new LinkedHashSet<>();

    public Arena(String name) {
        this.name = name;
    }

    public String getName() { return name; }
    public Location getSpawn() { return spawn; }
    public void setSpawn(Location spawn) { this.spawn = spawn; }
    public Location getSign() { return sign; }
    public void setSign(Location sign) { this.sign = sign; }
    public Region getForward() { return forward; }
    public void setForward(Region forward) { this.forward = forward; }
    public Region getBackward() { return backward; }
    public void setBackward(Region backward) { this.backward = backward; }
    public Set<UUID> getPlayers() { return players; }
    public Map<String, List<AnomalyPoint>> getAnomalies() { return anomalies; }

    public boolean isConfigured() {
        return spawn != null && forward != null && backward != null;
    }

    public GameState getState() {
        return players.isEmpty() ? GameState.WAITING : GameState.PLAYING;
    }

    public void addPoint(String id, AnomalyPoint point) {
        anomalies.computeIfAbsent(id, k -> new ArrayList<>()).add(point);
    }

    public void setPoints(String id, List<AnomalyPoint> points) {
        anomalies.put(id, points);
    }

    public List<AnomalyPoint> getPoints(String id) {
        return anomalies.getOrDefault(id, List.of());
    }

    /** Oyunda çıkabilecek anomali kimlikleri (noktası olanlar + nokta gerektirmeyenler). */
    public List<String> playableAnomalyIds() {
        List<String> ids = new ArrayList<>();
        Set<AnomalyType> have = EnumSet.noneOf(AnomalyType.class);
        for (Map.Entry<String, List<AnomalyPoint>> e : anomalies.entrySet()) {
            AnomalyType t = AnomalyType.fromId(e.getKey());
            if (t == null) continue;
            if (!e.getValue().isEmpty() || t.isAlwaysAvailable()) {
                ids.add(e.getKey());
                have.add(t);
            }
        }
        for (AnomalyType t : AnomalyType.values()) {
            if (t.isAlwaysAvailable() && !have.contains(t)) ids.add(t.name());
        }
        return ids;
    }
}
