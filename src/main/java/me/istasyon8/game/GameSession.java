package me.istasyon8.game;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.anomaly.Anomaly;
import me.istasyon8.arena.Arena;
import me.istasyon8.util.Msg;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/** Tek bir oyuncunun oyun oturumu. Tüm görsel/işitsel değişiklikler sadece bu oyuncuya gider. */
public class GameSession {

    private final Istasyon8Plugin plugin;
    private final Player player;
    private final Arena arena;
    private final int required;

    private GameState state = GameState.WAITING;
    private int progress;
    private boolean anomalous;
    private Anomaly anomaly;
    private long lockUntil;
    private long runStartMs = System.currentTimeMillis();

    private BossBar bossBar;
    private TextDisplay signDisplay;
    private BukkitTask countdownTask;
    private BukkitTask endTask;

    private GameMode oldMode;
    private Location oldLocation;
    private int oldFood;
    private float oldSaturation;
    private double oldJump;

    public GameSession(Istasyon8Plugin plugin, Player player, Arena arena) {
        this.plugin = plugin;
        this.player = player;
        this.arena = arena;
        this.required = Math.max(1, plugin.getConfig().getInt("required-stations", 8));
    }

    public Player getPlayer() { return player; }
    public Arena getArena() { return arena; }
    public GameState getState() { return state; }
    public int getProgress() { return progress; }
    public boolean isAnomalous() { return anomalous; }

    // ------------------------------------------------------------------ başlangıç

    public void start() {
        FileConfiguration cfg = plugin.getConfig();

        oldMode = player.getGameMode();
        oldLocation = player.getLocation().clone();
        oldFood = player.getFoodLevel();
        oldSaturation = player.getSaturation();
        AttributeInstance jump = player.getAttribute(Attribute.JUMP_STRENGTH);
        if (jump != null) oldJump = jump.getBaseValue();

        GameMode mode = GameMode.ADVENTURE;
        try {
            mode = GameMode.valueOf(cfg.getString("atmosphere.gamemode", "ADVENTURE").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
        }
        player.setGameMode(mode);

        if (cfg.getBoolean("atmosphere.prevent-sprint", true)) {
            player.setFoodLevel(6); // 6 ve altında koşulamaz
            player.setSprinting(false);
        }
        if (cfg.getBoolean("atmosphere.prevent-jump", true) && jump != null) {
            jump.setBaseValue(0.0);
        }
        if (cfg.getBoolean("atmosphere.darkness", true)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS,
                    PotionEffect.INFINITE_DURATION, 0, false, false, false));
        }

        bossBar = Bukkit.createBossBar("", BarColor.RED, BarStyle.SOLID);
        bossBar.addPlayer(player);

        player.teleport(arena.getSpawn());
        spawnSignDisplay();
        updateHud();
        runCountdown();
    }

    private void runCountdown() {
        final int secs = Math.max(0, plugin.getConfig().getInt("countdown-seconds", 3));
        if (secs == 0) {
            beginPlaying();
            return;
        }
        countdownTask = new BukkitRunnable() {
            int left = secs;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    cancel();
                    return;
                }
                if (left <= 0) {
                    cancel();
                    beginPlaying();
                    return;
                }
                player.sendTitle(Msg.color("&c" + left), Msg.color("&7Hazır ol..."), 0, 25, 5);
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1f, 0.7f);
                left--;
            }
        }.runTaskTimer(plugin, 10L, 20L);
    }

    private void beginPlaying() {
        state = GameState.PLAYING;
        runStartMs = System.currentTimeMillis();
        player.sendTitle(Msg.color("&c&lİSTASYON 0"), Msg.color("&7Dikkatli bak. Anomali varsa geri dön."), 5, 50, 10);
        beginCorridor();
    }

    // ------------------------------------------------------------------ koridor döngüsü

    private void beginCorridor() {
        stopAnomaly();
        player.teleport(arena.getSpawn());
        player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 12, 0, false, false, false));

        lockUntil = System.currentTimeMillis() + plugin.getConfig().getInt("trigger-delay-ticks", 40) * 50L;

        anomalous = ThreadLocalRandom.current().nextDouble() < plugin.getConfig().getDouble("anomaly-chance", 0.5);
        if (anomalous) {
            anomaly = plugin.getAnomalyManager().roll(this);
            if (anomaly != null) anomaly.start();
            else anomalous = false;
        }
        updateHud();
    }

    /** GameManager tarafından her 2 tick'te çağrılır. */
    public void tick() {
        if (state != GameState.PLAYING || !player.isOnline()) return;
        if (System.currentTimeMillis() < lockUntil) return;

        Location loc = player.getLocation();
        if (arena.getForward().contains(loc)) decide(true);
        else if (arena.getBackward().contains(loc)) decide(false);
    }

    private void decide(boolean forward) {
        lockUntil = System.currentTimeMillis() + 1000L;
        boolean correct = forward != anomalous; // anomali yok + ileri, ya da anomali var + geri

        if (!correct) {
            fail();
            return;
        }
        progress++;
        if (progress >= required) {
            win();
            return;
        }
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1f, 1.2f);
        player.sendTitle(Msg.color("&a✔"), Msg.color("&7İstasyon &f" + progress), 0, 20, 10);
        beginCorridor();
    }

    private void fail() {
        plugin.getStatsManager().recordFail(player, progress);
        progress = 0;
        runStartMs = System.currentTimeMillis();

        player.sendTitle(Msg.color("&4&lYANLIŞ KARAR"), Msg.color("&cİstasyon 0'a döndün..."), 0, 50, 15);
        player.playSound(player.getLocation(), Sound.ENTITY_WARDEN_HEARTBEAT, 1.5f, 0.8f);
        player.playSound(player.getLocation(), Sound.AMBIENT_CAVE, 1.2f, 0.6f);
        beginCorridor();
    }

    private void win() {
        state = GameState.ENDING;
        stopAnomaly();

        long ms = System.currentTimeMillis() - runStartMs;
        plugin.getStatsManager().recordWin(player, ms);

        long s = ms / 1000L;
        player.sendTitle(Msg.color("&a&l8. İSTASYON"), Msg.color("&7Kaçmayı başardın! &f" + (s / 60) + "dk " + (s % 60) + "sn"), 5, 70, 20);
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        player.playSound(player.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1f, 1f);
        Location fx = player.getLocation().add(0, 1, 0);
        player.spawnParticle(Particle.FIREWORK, fx, 80, 0.6, 0.8, 0.6, 0.08);
        player.spawnParticle(Particle.TOTEM_OF_UNDYING, fx, 60, 0.6, 0.8, 0.6, 0.3);
        updateHud();

        for (String cmd : plugin.getConfig().getStringList("win-commands")) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd.replace("%player%", player.getName()));
        }

        endTask = new BukkitRunnable() {
            @Override
            public void run() {
                plugin.getGameManager().leave(player);
            }
        }.runTaskLater(plugin, 80L);
    }

    // ------------------------------------------------------------------ HUD

    private void spawnSignDisplay() {
        Location loc = arena.getSign();
        if (loc == null || loc.getWorld() == null) return;
        signDisplay = loc.getWorld().spawn(loc, TextDisplay.class, td -> {
            td.setVisibleByDefault(false);
            td.setPersistent(false);
            td.setBillboard(Display.Billboard.CENTER);
            td.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(),
                    new Vector3f(2f, 2f, 2f), new AxisAngle4f()));
        });
        player.showEntity(plugin, signDisplay);
    }

    private void updateHud() {
        if (bossBar != null) {
            bossBar.setTitle(Msg.color("&cİstasyon: &f" + progress + "&7/&f" + required));
            bossBar.setProgress(Math.max(0.0, Math.min(1.0, (double) progress / required)));
        }
        if (signDisplay != null && signDisplay.isValid()) {
            signDisplay.setText(Msg.color("&7İSTASYON\n&c" + progress + " &8/ &f" + required));
        }
    }

    public void sendActionBar() {
        Msg.actionBar(player, "&7İstasyon: &f" + progress + "&7/&f" + required);
    }

    // ------------------------------------------------------------------ bitiş / temizlik

    private void stopAnomaly() {
        if (anomaly != null) {
            anomaly.stop();
            anomaly = null;
        }
    }

    public void end() {
        state = GameState.ENDING;
        if (countdownTask != null) countdownTask.cancel();
        if (endTask != null) endTask.cancel();
        stopAnomaly();

        if (signDisplay != null && signDisplay.isValid()) signDisplay.remove();
        signDisplay = null;
        if (bossBar != null) bossBar.removeAll();

        player.removePotionEffect(PotionEffectType.DARKNESS);
        player.removePotionEffect(PotionEffectType.BLINDNESS);
        AttributeInstance jump = player.getAttribute(Attribute.JUMP_STRENGTH);
        if (jump != null) jump.setBaseValue(oldJump);
        player.setFoodLevel(oldFood);
        player.setSaturation(oldSaturation);
        player.setGameMode(oldMode);

        Location dest = plugin.getArenaManager().getLobby();
        if (dest == null) dest = oldLocation;
        player.teleport(dest);
    }
}
