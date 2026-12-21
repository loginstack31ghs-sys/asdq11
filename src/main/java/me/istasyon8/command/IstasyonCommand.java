package me.istasyon8.command;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.anomaly.AnomalyType;
import me.istasyon8.arena.AnomalyPoint;
import me.istasyon8.arena.Arena;
import me.istasyon8.arena.Region;
import me.istasyon8.stats.StatsManager;
import me.istasyon8.util.Msg;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;

import java.util.*;
import java.util.regex.Pattern;

public class IstasyonCommand implements CommandExecutor, TabCompleter {

    private static final List<String> ADMIN = List.of(
            "setlobby", "create", "delete", "setspawn", "setforward", "setbackward",
            "setsign", "addanomaly", "clearanomaly", "list", "reload", "npc");
    private static final List<String> PUBLIC = List.of("join", "leave", "stats", "top");
    private static final Pattern NAME = Pattern.compile("[\\p{L}0-9_]{1,32}");
    private static final Pattern ANOMALY_ID = Pattern.compile("[\\p{L}0-9_-]{1,48}");

    private final Istasyon8Plugin plugin;

    public IstasyonCommand(Istasyon8Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) {
            help(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);

        if (ADMIN.contains(sub) && !sender.hasPermission("istasyon.admin")) {
            Msg.send(sender, "&cBu komut için yetkin yok.");
            return true;
        }
        if (PUBLIC.contains(sub) && !sender.hasPermission("istasyon.play")) {
            Msg.send(sender, "&cOynama yetkin yok.");
            return true;
        }

        switch (sub) {
            case "setlobby" -> withPlayer(sender, p -> {
                plugin.getArenaManager().setLobby(p.getLocation());
                plugin.getArenaManager().save();
                Msg.send(p, "Lobi noktası ayarlandı.");
            });
            case "create" -> create(sender, args);
            case "delete" -> delete(sender, args);
            case "setspawn" -> withArena(sender, args, (p, a) -> {
                a.setSpawn(p.getLocation());
                saved(p, "Spawn noktası ayarlandı.");
            });
            case "setsign" -> withArena(sender, args, (p, a) -> {
                a.setSign(p.getEyeLocation());
                saved(p, "Tabela/hologram konumu ayarlandı.");
            });
            case "setforward" -> withArena(sender, args, (p, a) -> {
                a.setForward(new Region(p.getLocation(), radius(args, 2)));
                saved(p, "İLERİ tetikleyici bölgesi ayarlandı.");
            });
            case "setbackward" -> withArena(sender, args, (p, a) -> {
                a.setBackward(new Region(p.getLocation(), radius(args, 2)));
                saved(p, "GERİ tetikleyici bölgesi ayarlandı.");
            });
            case "npc" -> npc(sender, args);
            case "addanomaly" -> addAnomaly(sender, args);
            case "clearanomaly" -> clearAnomaly(sender, args);
            case "list" -> list(sender);
            case "reload" -> {
                plugin.reloadAll();
                Msg.send(sender, "Yapılandırma ve arenalar yeniden yüklendi (aktif oyunlar sonlandırıldı).");
            }
            case "join" -> withPlayer(sender, p -> {
                if (args.length < 2) {
                    Msg.send(p, "Kullanım: &f/istasyon join <arena>");
                    return;
                }
                Arena a = plugin.getArenaManager().get(args[1]);
                if (a == null) {
                    Msg.send(p, "&cArena bulunamadı.");
                    return;
                }
                String err = plugin.getGameManager().join(p, a);
                if (err != null) Msg.send(p, "&c" + err);
            });
            case "leave" -> withPlayer(sender, p -> {
                if (!plugin.getGameManager().isPlaying(p)) {
                    Msg.send(p, "&cŞu an bir oyunda değilsin.");
                    return;
                }
                plugin.getGameManager().leave(p);
                Msg.send(p, "Oyundan ayrıldın.");
            });
            case "stats" -> withPlayer(sender, this::stats);
            case "top" -> top(sender);
            default -> help(sender);
        }
        return true;
    }

    // ------------------------------------------------------------------ alt komutlar

    private void create(CommandSender sender, String[] args) {
        if (args.length < 2 || !NAME.matcher(args[1]).matches()) {
            Msg.send(sender, "Kullanım: &f/istasyon create <arenaAdi> &7(harf, rakam, _)");
            return;
        }
        if (plugin.getArenaManager().get(args[1]) != null) {
            Msg.send(sender, "&cBu isimde bir arena zaten var.");
            return;
        }
        plugin.getArenaManager().create(args[1]);
        plugin.getArenaManager().save();
        Msg.send(sender, "Arena oluşturuldu: &f" + args[1]);
    }

    private void delete(CommandSender sender, String[] args) {
        Arena a = args.length < 2 ? null : plugin.getArenaManager().get(args[1]);
        if (a == null) {
            Msg.send(sender, "&cArena bulunamadı.");
            return;
        }
        if (!a.getPlayers().isEmpty()) {
            Msg.send(sender, "&cArenada oyuncular var.");
            return;
        }
        plugin.getArenaManager().delete(a.getName());
        plugin.getArenaManager().save();
        Msg.send(sender, "Arena silindi.");
    }

    private void addAnomaly(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) {
            Msg.send(sender, "&cBu komut sadece oyuncular içindir.");
            return;
        }
        if (args.length < 3) {
            Msg.send(p, "Kullanım: &f/istasyon addanomaly <arena> <anomaliId>");
            Msg.send(p, "Tipler: &f" + typeNames() + " &7(varyant için: &fBLOCK_CHANGE-halı&7)");
            return;
        }
        Arena a = plugin.getArenaManager().get(args[1]);
        if (a == null) {
            Msg.send(p, "&cArena bulunamadı.");
            return;
        }
        AnomalyType type = AnomalyType.fromId(args[2]);
        if (type == null || !ANOMALY_ID.matcher(args[2]).matches()) {
            Msg.send(p, "&cGeçersiz anomali. Tipler: &f" + typeNames());
            return;
        }
        AnomalyPoint point = buildPoint(p, type);
        if (point == null) return;

        String id = AnomalyType.normalizeId(args[2]);
        a.addPoint(id, point);
        plugin.getArenaManager().save();
        Msg.send(p, "&f" + id + " &7için nokta eklendi &8(toplam: " + a.getPoints(id).size() + ")");
    }

    private AnomalyPoint buildPoint(Player p, AnomalyType type) {
        RayTraceResult hit = p.rayTraceBlocks(8.0);
        Block hitBlock = hit == null ? null : hit.getHitBlock();
        ItemStack hand = p.getInventory().getItemInMainHand();
        Material held = hand.getType();
        boolean heldIsBlock = held.isBlock() && !held.isAir();

        switch (type) {
            case BLOCK_CHANGE -> {
                if (hitBlock == null) {
                    Msg.send(p, "&cDeğiştirilecek bloğa bak. Elindeki blok yerine geçecek (boşsa kırmızı yün).");
                    return null;
                }
                return new AnomalyPoint(hitBlock.getLocation(), (heldIsBlock ? held : Material.RED_WOOL).name());
            }
            case EXTRA_OBJECT -> {
                if (hitBlock == null || hit.getHitBlockFace() == null) {
                    Msg.send(p, "&cNesnenin çıkacağı yüzeye bak. Elindeki blok görünecek (boşsa kafatası).");
                    return null;
                }
                Location l = hitBlock.getRelative(hit.getHitBlockFace()).getLocation();
                return new AnomalyPoint(l, (heldIsBlock ? held : Material.SKELETON_SKULL).name());
            }
            case LIGHT_FLICKER -> {
                if (hitBlock == null) {
                    Msg.send(p, "&cYanıp sönecek lamba/blok'a bak.");
                    return null;
                }
                return new AnomalyPoint(hitBlock.getLocation(), "");
            }
            case TELEPORT_SIGN -> {
                if (hitBlock == null || !(hitBlock.getState() instanceof Sign)) {
                    Msg.send(p, "&cBir tabelaya bak.");
                    return null;
                }
                return new AnomalyPoint(hitBlock.getLocation(), "");
            }
            case GRAVITY_DROP -> {
                Location l = hit != null ? hit.getHitPosition().toLocation(p.getWorld()) : p.getEyeLocation();
                return new AnomalyPoint(l, "");
            }
            default -> { // STALKER_NPC, PLAYER_MIRROR, SOUND_ANOMALY
                return new AnomalyPoint(p.getLocation(), "");
            }
        }
    }

    /** /istasyon npc [arena]  -> durduğun yere NPC koyar. /istasyon npc remove -> yakındaki NPC'yi siler. */
    private void npc(CommandSender sender, String[] args) {
        withPlayer(sender, p -> {
            if (args.length >= 2 && args[1].equalsIgnoreCase("remove")) {
                int n = 0;
                for (Entity e : p.getNearbyEntities(5, 5, 5)) {
                    if (e.getPersistentDataContainer().has(plugin.getNpcKey(), PersistentDataType.STRING)) {
                        e.remove();
                        n++;
                    }
                }
                Msg.send(p, n > 0 ? "NPC silindi." : "&cYakında NPC yok.");
                return;
            }
            Arena a = args.length >= 2 ? plugin.getArenaManager().get(args[1])
                    : plugin.getArenaManager().getArenas().stream().findFirst().orElse(null);
            if (a == null) {
                Msg.send(p, "&cArena bulunamadı. Önce &f/istasyon create <ad>");
                return;
            }
            if (!a.isConfigured()) {
                Msg.send(p, "&cArena hazır değil (spawn, forward, backward ayarla).");
                return;
            }
            Location loc = p.getLocation();
            loc.setYaw(loc.getYaw() + 180f);
            loc.setPitch(0f);
            p.getWorld().spawn(loc, Villager.class, v -> {
                v.setAI(false);
                v.setInvulnerable(true);
                v.setSilent(true);
                v.setCollidable(false);
                v.setPersistent(true);
                v.setRemoveWhenFarAway(false);
                v.setCustomName(Msg.color("&c&l8. İstasyon &7- Sağ tıkla"));
                v.setCustomNameVisible(true);
                v.getPersistentDataContainer().set(plugin.getNpcKey(), PersistentDataType.STRING, a.getName());
            });
            Msg.send(p, "NPC oluşturuldu &8(arena: &f" + a.getName() + "&8). Sağ tıklayan oyuncu oyuna girer.");
        });
    }

    private void clearAnomaly(CommandSender sender, String[] args) {
        Arena a = args.length < 2 ? null : plugin.getArenaManager().get(args[1]);
        if (a == null) {
            Msg.send(sender, "Kullanım: &f/istasyon clearanomaly <arena> [anomaliId]");
            return;
        }
        if (args.length >= 3) {
            a.getAnomalies().remove(AnomalyType.normalizeId(args[2]));
            Msg.send(sender, "Anomali silindi: &f" + AnomalyType.normalizeId(args[2]));
        } else {
            a.getAnomalies().clear();
            Msg.send(sender, "Tüm anomaliler silindi.");
        }
        plugin.getArenaManager().save();
    }

    private void list(CommandSender sender) {
        if (plugin.getArenaManager().getArenas().isEmpty()) {
            Msg.send(sender, "Hiç arena yok. &f/istasyon create <ad>");
            return;
        }
        for (Arena a : plugin.getArenaManager().getArenas()) {
            Msg.raw(sender, "&c" + a.getName() + " &8| " + (a.isConfigured() ? "&ahazır" : "&ceksik")
                    + " &8| &7" + a.getState() + " &8| &7oyuncu: &f" + a.getPlayers().size());
            Msg.raw(sender, "  &7spawn: " + mark(a.getSpawn() != null) + " &7forward: " + mark(a.getForward() != null)
                    + " &7backward: " + mark(a.getBackward() != null) + " &7sign: " + mark(a.getSign() != null));
            for (Map.Entry<String, List<AnomalyPoint>> e : a.getAnomalies().entrySet()) {
                Msg.raw(sender, "  &8- &f" + e.getKey() + " &7(" + e.getValue().size() + " nokta)");
            }
        }
    }

    private void stats(Player p) {
        StatsManager.Stats s = plugin.getStatsManager().get(p.getUniqueId());
        long sec = s.bestTimeMs() / 1000L;
        Msg.send(p, "İstatistiklerin:");
        Msg.raw(p, "  &7Kazanma: &f" + s.wins() + " &7| Kaybetme: &f" + s.losses());
        Msg.raw(p, "  &7En iyi seri: &f" + s.bestProgress() + " &7| En iyi süre: &f"
                + (s.bestTimeMs() == 0 ? "-" : (sec / 60) + "dk " + (sec % 60) + "sn"));
    }

    private void top(CommandSender sender) {
        List<Map.Entry<String, Integer>> top = plugin.getStatsManager().top(5);
        if (top.isEmpty()) {
            Msg.send(sender, "Henüz kazanan yok.");
            return;
        }
        Msg.send(sender, "En çok kazananlar:");
        int i = 1;
        for (Map.Entry<String, Integer> e : top) {
            Msg.raw(sender, "  &c" + i++ + ". &f" + e.getKey() + " &8- &7" + e.getValue() + " galibiyet");
        }
    }

    private void help(CommandSender sender) {
        Msg.send(sender, "Komutlar:");
        Msg.raw(sender, "  &f/istasyon join <arena> &8- &7oyuna gir");
        Msg.raw(sender, "  &f/istasyon leave &8- &7oyundan çık");
        Msg.raw(sender, "  &f/istasyon stats &8| &f/istasyon top");
        if (sender.hasPermission("istasyon.admin")) {
            Msg.raw(sender, "  &cYönetici: &fsetlobby, create, delete, setspawn, setforward [yarıçap],");
            Msg.raw(sender, "  &fsetbackward [yarıçap], setsign, npc [arena|remove], addanomaly, clearanomaly, list, reload");
        }
    }

    // ------------------------------------------------------------------ yardımcılar

    private interface PlayerAction { void run(Player p); }
    private interface ArenaAction { void run(Player p, Arena a); }

    private void withPlayer(CommandSender sender, PlayerAction action) {
        if (sender instanceof Player p) action.run(p);
        else Msg.send(sender, "&cBu komut sadece oyuncular içindir.");
    }

    private void withArena(CommandSender sender, String[] args, ArenaAction action) {
        withPlayer(sender, p -> {
            if (args.length < 2) {
                Msg.send(p, "Kullanım: &f/istasyon " + args[0] + " <arenaAdi>");
                return;
            }
            Arena a = plugin.getArenaManager().get(args[1]);
            if (a == null) {
                Msg.send(p, "&cArena bulunamadı.");
                return;
            }
            action.run(p, a);
        });
    }

    private void saved(Player p, String msg) {
        plugin.getArenaManager().save();
        Msg.send(p, msg);
    }

    private double radius(String[] args, int idx) {
        double def = plugin.getConfig().getDouble("trigger-radius", 1.5);
        if (args.length <= idx) return def;
        try {
            return Math.max(0.5, Math.min(8.0, Double.parseDouble(args[idx])));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static String mark(boolean ok) {
        return ok ? "&a✔" : "&c✘";
    }

    private static String typeNames() {
        StringBuilder sb = new StringBuilder();
        for (AnomalyType t : AnomalyType.values()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(t.name());
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ tab complete

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            out.addAll(PUBLIC);
            if (sender.hasPermission("istasyon.admin")) out.addAll(ADMIN);
        } else if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (List.of("join", "delete", "setspawn", "setforward", "setbackward", "setsign",
                    "addanomaly", "clearanomaly", "npc").contains(sub)) {
                plugin.getArenaManager().getArenas().forEach(a -> out.add(a.getName()));
                if (sub.equals("npc")) out.add("remove");
            }
        } else if (args.length == 3) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("addanomaly")) {
                for (AnomalyType t : AnomalyType.values()) out.add(t.name());
            } else if (sub.equals("clearanomaly")) {
                Arena a = plugin.getArenaManager().get(args[1]);
                if (a != null) out.addAll(a.getAnomalies().keySet());
            } else if (sub.equals("setforward") || sub.equals("setbackward")) {
                out.addAll(List.of("1.5", "2", "3"));
            }
        }
        String last = args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(last));
        return out;
    }
}
