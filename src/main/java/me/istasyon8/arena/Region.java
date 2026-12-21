package me.istasyon8.arena;

import me.istasyon8.util.LocUtil;
import org.bukkit.Location;

/** Merkez + yarıçaptan oluşan basit tetikleyici bölge. */
public record Region(Location center, double radius) {

    public boolean contains(Location loc) {
        if (loc.getWorld() == null || !loc.getWorld().equals(center.getWorld())) return false;
        double dx = loc.getX() - center.getX();
        double dz = loc.getZ() - center.getZ();
        double dy = loc.getY() - center.getY();
        return dx * dx + dz * dz <= radius * radius && Math.abs(dy) <= 2.5;
    }

    public String serialize() {
        return LocUtil.serialize(center) + "|" + radius;
    }

    public static Region parse(String s) {
        if (s == null) return null;
        int i = s.lastIndexOf('|');
        if (i < 0) return null;
        Location loc = LocUtil.deserialize(s.substring(0, i));
        if (loc == null) return null;
        try {
            return new Region(loc, Double.parseDouble(s.substring(i + 1)));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
