package me.istasyon8.listener;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.util.Msg;
import me.istasyon8.arena.Arena;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.*;

import java.util.Locale;

public class GameListener implements Listener {

    private final Istasyon8Plugin plugin;

    public GameListener(Istasyon8Plugin plugin) {
        this.plugin = plugin;
    }

    private boolean in(Player p) {
        return plugin.getGameManager().isPlaying(p);
    }

    @EventHandler
    public void onNpcClick(PlayerInteractEntityEvent e) {
        Entity npc = e.getRightClicked();
        String arenaName = npc.getPersistentDataContainer().get(plugin.getNpcKey(), PersistentDataType.STRING);
        if (arenaName == null) return;
        e.setCancelled(true);
        if (e instanceof PlayerInteractAtEntityEvent || e.getHand() != EquipmentSlot.HAND) return;

        Player p = e.getPlayer();
        if (!p.hasPermission("istasyon.play")) return;
        Arena arena = plugin.getArenaManager().get(arenaName);
        if (arena == null) {
            Msg.send(p, "&cBu NPC'nin arenası bulunamadı.");
            return;
        }
        String err = plugin.getGameManager().join(p, arena);
        if (err != null) Msg.send(p, "&c" + err);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.getGameManager().leave(e.getPlayer());
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player p && in(p)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onFood(FoodLevelChangeEvent e) {
        if (e.getEntity() instanceof Player p && in(p)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (in(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent e) {
        if (in(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent e) {
        if (e.getEntity() instanceof Player p && in(p)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent e) {
        if (in(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        if (!in(p) || p.hasPermission("istasyon.admin")) return;
        String m = e.getMessage().toLowerCase(Locale.ROOT);
        if (m.startsWith("/istasyon") || m.startsWith("/ist8")) return;
        e.setCancelled(true);
        Msg.send(p, "Oyundayken komut kullanamazsın. Çıkmak için &f/istasyon leave");
    }
}
