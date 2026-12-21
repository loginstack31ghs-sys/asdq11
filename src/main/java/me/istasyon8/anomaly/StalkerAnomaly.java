package me.istasyon8.anomaly;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.arena.AnomalyPoint;
import me.istasyon8.game.GameSession;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.ArmorStand;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.util.Vector;

import java.util.List;

/**
 * Koridorun sonunda oyuncuya bakan siyah giyimli figür.
 * Oyuncu yaklaşınca ya da (gördükten sonra) arkasını dönünce kaybolur.
 */
public class StalkerAnomaly extends Anomaly {

    private ArmorStand stand;
    private boolean seen;

    public StalkerAnomaly(Istasyon8Plugin plugin, GameSession session, List<AnomalyPoint> points) {
        super(plugin, session, points);
    }

    @Override
    protected void onStart() {
        if (points.isEmpty()) return;
        Location loc = points.get(rnd.nextInt(points.size())).location().clone();
        stand = spawnFor(loc, ArmorStand.class, a -> {
            a.setGravity(false);
            a.setInvulnerable(true);
            a.setSilent(true);
            a.setBasePlate(false);
            a.setArms(false);
            a.setMarker(true);
            EntityEquipment eq = a.getEquipment();
            if (eq != null) {
                eq.setHelmet(dyed(Material.LEATHER_HELMET, Color.BLACK));
                eq.setChestplate(dyed(Material.LEATHER_CHESTPLATE, Color.BLACK));
                eq.setLeggings(dyed(Material.LEATHER_LEGGINGS, Color.BLACK));
                eq.setBoots(dyed(Material.LEATHER_BOOTS, Color.BLACK));
            }
        });
        timer(this::watch, 2L, 2L);
    }

    private void watch() {
        if (stand == null || !stand.isValid()) return;

        Location eye = player.getEyeLocation();
        Location sl = stand.getLocation();

        Location face = sl.clone();
        face.setDirection(eye.toVector().subtract(sl.toVector()));
        stand.setRotation(face.getYaw(), 0f);

        Vector to = sl.toVector().add(new Vector(0, 1.6, 0)).subtract(eye.toVector());
        double dist = to.length();
        if (dist < 0.001) return;
        double dot = eye.getDirection().dot(to.clone().normalize());
        if (dot > 0.8) seen = true;

        double vanishDist = plugin.getConfig().getDouble("stalker.vanish-distance", 6.0);
        if (dist < vanishDist || (seen && dot < 0.0)) vanish();
    }

    private void vanish() {
        Location l = stand.getLocation().add(0, 1, 0);
        player.spawnParticle(Particle.LARGE_SMOKE, l, 25, 0.3, 0.6, 0.3, 0.01);
        player.playSound(l, Sound.ENTITY_ENDERMAN_TELEPORT, 0.8f, 0.5f);
        removeEntity(stand);
        stand = null;
    }
}
