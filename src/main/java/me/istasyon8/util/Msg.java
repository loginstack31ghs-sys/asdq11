package me.istasyon8.util;

import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class Msg {

    public static final String PREFIX = "&8[&c8. İstasyon&8] &7";

    private Msg() {}

    public static String color(String s) {
        return ChatColor.translateAlternateColorCodes('&', s);
    }

    public static void send(CommandSender to, String message) {
        to.sendMessage(color(PREFIX + message));
    }

    public static void raw(CommandSender to, String message) {
        to.sendMessage(color(message));
    }

    public static void actionBar(Player p, String message) {
        p.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(color(message)));
    }
}
