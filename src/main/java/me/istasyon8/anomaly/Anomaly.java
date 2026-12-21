package me.istasyon8.anomaly;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.arena.AnomalyPoint;
import me.istasyon8.game.GameSession;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/**
 * Tüm anomalilerin temel sınıfı. Oyuncuya özel (client-side) değişiklikler yapar:
 * sendBlockChange, spawnParticle, playSound ve sadece o oyuncuya gösterilen entity'ler.
 * stop() çağrıldığında tüm görevler iptal edilir, bloklar eski haline döner, entity'ler silinir.
 */
public abstract class Anomaly {

    protected final Istasyon8Plugin plugin;
    protected final GameSession session;
    protected final Player player;
    protected final List<AnomalyPoint> points;
    protected final ThreadLocalRandom rnd = ThreadLocalRandom.current();

    private final List<BukkitTask> tasks = new ArrayList<>();
    private final List<Entity> entities = new ArrayList<>();
    private final Set<Location> changedBlocks = new LinkedHashSet<>();
    private boolean running;

    protected Anomaly(Istasyon8Plugin plugin, GameSession session, List<AnomalyPoint> points) {
        this.plugin = plugin;
        this.session = session;
        this.player = session.getPlayer();
        this.points = points;
    }

    protected abstract void onStart();

    protected void onStop() {}

    public final void start() {
        running = true;
        onStart();
    }

    public final void stop() {
        if (!running) return;
        running = false;
        for (BukkitTask t : tasks) t.cancel();
        tasks.clear();
        try {
            onStop();
        } catch (Exception ex) {
            plugin.getLogger().warning("Anomali durdurulurken hata: " + ex.getMessage());
        }
        if (player.isOnline()) {
            for (Location l : changedBlocks) {
                player.sendBlockChange(l, l.getBlock().getBlockData());
            }
        }
        changedBlocks.clear();
        for (Entity e : entities) {
            if (e.isValid()) e.remove();
        }
        entities.clear();
    }

    protected boolean isRunning() { return running; }

    protected BukkitTask timer(Runnable r, long delay, long period) {
        BukkitTask t = new BukkitRunnable() {
            @Override
            public void run() {
                if (!running || !player.isOnline()) {
                    cancel();
                    return;
                }
                r.run();
            }
        }.runTaskTimer(plugin, delay, period);
        tasks.add(t);
        return t;
    }

    protected BukkitTask later(Runnable r, long delay) {
        BukkitTask t = new BukkitRunnable() {
            @Override
            public void run() {
                if (running && player.isOnline()) r.run();
            }
        }.runTaskLater(plugin, delay);
        tasks.add(t);
        return t;
    }

    /** Sadece bu oyuncuya blok değişikliği gönderir; stop()'ta eski haline döner. */
    protected void sendBlock(Location loc, BlockData data) {
        player.sendBlockChange(loc, data);
        changedBlocks.add(loc);
    }

    protected void restoreBlock(Location loc) {
        player.sendBlockChange(loc, loc.getBlock().getBlockData());
    }

    /** Sadece bu oyuncuya görünen entity oluşturur. */
    protected <T extends Entity> T spawnFor(Location loc, Class<T> type, Consumer<T> init) {
        T e = loc.getWorld().spawn(loc, type, ent -> {
            ent.setVisibleByDefault(false);
            ent.setPersistent(false);
            init.accept(ent);
        });
        player.showEntity(plugin, e);
        entities.add(e);
        return e;
    }

    protected void removeEntity(Entity e) {
        if (e == null) return;
        entities.remove(e);
        if (e.isValid()) e.remove();
    }

    protected static Material material(String name, Material fallback) {
        if (name == null || name.isEmpty()) return fallback;
        Material m = Material.matchMaterial(name);
        return (m == null || !m.isBlock() || m.isAir()) ? fallback : m;
    }

    protected static ItemStack dyed(Material mat, Color color) {
        ItemStack it = new ItemStack(mat);
        if (it.getItemMeta() instanceof LeatherArmorMeta meta) {
            meta.setColor(color);
            it.setItemMeta(meta);
        }
        return it;
    }

    /** Oyuncunun arkasında, verilen mesafede bir konum. */
    protected Location behind(double distance) {
        Location l = player.getLocation();
        org.bukkit.util.Vector dir = l.getDirection().setY(0);
        if (dir.lengthSquared() < 1.0E-4) dir = new org.bukkit.util.Vector(0, 0, 1);
        dir.normalize();
        return l.clone().subtract(dir.multiply(distance));
    }
}
