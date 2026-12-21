package me.istasyon8.anomaly;

import me.istasyon8.Istasyon8Plugin;
import me.istasyon8.arena.AnomalyPoint;
import me.istasyon8.game.GameSession;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.block.sign.SignSide;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Duvardaki tabelaların yazısı korkutucu bir şeyle değişir (sadece bu oyuncuya). */
public class TeleportSignAnomaly extends Anomaly {

    private record Original(String[] lines, DyeColor color) {}

    private final Map<Location, Original> originals = new LinkedHashMap<>();

    public TeleportSignAnomaly(Istasyon8Plugin plugin, GameSession session, List<AnomalyPoint> points) {
        super(plugin, session, points);
    }

    @Override
    protected void onStart() {
        List<String> texts = plugin.getConfig().getStringList("sign-texts");
        if (texts.isEmpty()) texts = List.of("ARKANA BAKMA");
        String text = texts.get(rnd.nextInt(texts.size()));

        for (AnomalyPoint p : points) {
            Location loc = p.location();
            if (!(loc.getBlock().getState() instanceof Sign sign)) continue;
            SignSide side = sign.getSide(Side.FRONT);
            DyeColor col = side.getColor() == null ? DyeColor.BLACK : side.getColor();
            originals.put(loc, new Original(side.getLines().clone(), col));
            player.sendSignChange(loc, wrap(text), DyeColor.RED);
        }
    }

    @Override
    protected void onStop() {
        for (Map.Entry<Location, Original> e : originals.entrySet()) {
            player.sendSignChange(e.getKey(), e.getValue().lines(), e.getValue().color());
        }
        originals.clear();
    }

    private static String[] wrap(String text) {
        String[] lines = {"", "", "", ""};
        int li = 0;
        for (String w : text.split(" ")) {
            if (lines[li].isEmpty()) {
                lines[li] = w;
            } else if ((lines[li] + " " + w).length() <= 15) {
                lines[li] += " " + w;
            } else {
                if (++li > 3) break;
                lines[li] = w;
            }
        }
        return lines;
    }
}
