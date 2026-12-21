package me.istasyon8.anomaly;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.arena.AnomalyPoint;
import me.istasyon8.game.GameSession;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.List;

/** Koridorun ucunda oyuncunun kendi kafasını takan, hareketsiz bir kopya. */
public class PlayerMirrorAnomaly extends Anomaly {

    public PlayerMirrorAnomaly(Istasyon8Plugin plugin, GameSession session, List<AnomalyPoint> points) {
        super(plugin, session, points);
    }

    @Override
    protected void onStart() {
        if (points.isEmpty()) return;
        Location loc = points.get(rnd.nextInt(points.size())).location().clone();

        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (head.getItemMeta() instanceof SkullMeta meta) {
            meta.setOwningPlayer(player);
            head.setItemMeta(meta);
        }

        spawnFor(loc, ArmorStand.class, a -> {
            a.setGravity(false);
            a.setInvulnerable(true);
            a.setSilent(true);
            a.setBasePlate(false);
            a.setArms(false);
            a.setMarker(true);
            EntityEquipment eq = a.getEquipment();
            if (eq != null) {
                eq.setHelmet(head);
                eq.setChestplate(dyed(Material.LEATHER_CHESTPLATE, Color.fromRGB(25, 25, 25)));
                eq.setLeggings(dyed(Material.LEATHER_LEGGINGS, Color.fromRGB(25, 25, 25)));
                eq.setBoots(dyed(Material.LEATHER_BOOTS, Color.fromRGB(10, 10, 10)));
            }
        });
    }
}
