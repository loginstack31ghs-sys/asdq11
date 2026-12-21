package me.istasyon8.arena;

import me.istasyon8.util.LocUtil;
import org.bukkit.Location;

/** Bir anomalinin kullandığı konum + isteğe bağlı veri (örn. blok adı). */
public record AnomalyPoint(Location location, String data) {

    public String serialize() {
        return LocUtil.serialize(location) + "|" + (data == null ? "" : data);
    }

    public static AnomalyPoint parse(String s) {
        if (s == null) return null;
        int i = s.indexOf('|');
        Location loc = LocUtil.deserialize(i < 0 ? s : s.substring(0, i));
        if (loc == null) return null;
        return new AnomalyPoint(loc, i < 0 ? "" : s.substring(i + 1));
    }
}
