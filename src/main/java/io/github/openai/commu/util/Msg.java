package io.github.openai.commu.util;

import io.github.openai.commu.config.StyleRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Map;

public final class Msg {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private Msg() {}

    public static String legacyError(String text) { return "§6[Commu] §c" + text; }
    public static String legacyInfo(String text) { return "§6[Commu] §e" + text; }
    public static String legacySuccess(String text) { return "§6[Commu] §a" + text; }
    public static Component mm(String template, Map<String, String> vars) {
        String out = template;
        for (Map.Entry<String, String> e : vars.entrySet()) out = out.replace("{" + e.getKey() + "}", e.getValue() == null ? "" : e.getValue());
        return MM.deserialize(out);
    }
    public static void quest(Player player, StyleRegistry styles, String text) {
        player.sendMessage(mm(styles.questFormat(), Map.of("prefix", styles.questPrefix(), "text", text)));
    }
    public static void info(CommandSender sender, StyleRegistry styles, String text) {
        sender.sendMessage(mm(styles.systemInfoFormat(), Map.of("prefix", styles.systemPrefix(), "text", text)));
    }
    public static void error(CommandSender sender, StyleRegistry styles, String text) {
        sender.sendMessage(mm(styles.systemErrorFormat(), Map.of("prefix", styles.systemPrefix(), "text", text)));
    }
}
