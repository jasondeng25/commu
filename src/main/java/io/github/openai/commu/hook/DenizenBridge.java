package io.github.openai.commu.hook;

import io.github.openai.commu.CommuPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class DenizenBridge {
    private final CommuPlugin plugin;

    public DenizenBridge(CommuPlugin plugin) { this.plugin = plugin; }

    public boolean available() { return Bukkit.getPluginManager().getPlugin("Denizen") != null; }

    public void fireCustomEvent(String id, Player player, String npcKey, String pageId) {
        if (!available() || !plugin.getConfig().getBoolean("hooks.denizen.enabled", true)) return;
        String prefix = plugin.getConfig().getString("hooks.denizen.event-prefix", "commu");
        String command = "ex -q customevent id:" + prefix + ":" + id
                + " context:[player=" + player.getName()
                + ";npc_key=" + safe(npcKey)
                + ";page=" + safe(pageId) + "]";
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
    }

    public void fireVariableEvent(String id, Player player, String variable, String value, String npcKey, String questId) {
        if (!available() || !plugin.getConfig().getBoolean("hooks.denizen.enabled", true)) return;
        String prefix = plugin.getConfig().getString("hooks.denizen.event-prefix", "commu");
        String command = "ex -q customevent id:" + prefix + ":" + id
                + " context:[player=" + player.getName()
                + ";variable=" + safe(variable)
                + ";value=" + safe(value)
                + ";npc_key=" + safe(npcKey)
                + ";quest_id=" + safe(questId) + "]";
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
    }

    public String readVariable(Player player, String variable, String npcKey, String questId) {
        String value = plugin.variableService().value(player.getUniqueId(), npcKey, questId, variable);
        fireVariableEvent("var_query", player, variable, value, npcKey, questId);
        return value;
    }

    public void runScriptCommand(String scriptCommand, Player player, String npcKey, String pageId) {
        if (!available() || scriptCommand == null || scriptCommand.isBlank()) return;
        String command = scriptCommand
                .replace("<player>", player.getName())
                .replace("<npc_key>", safe(npcKey))
                .replace("<page>", safe(pageId));
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "ex -q " + command);
    }

    private String safe(String value) {
        return value == null ? "" : value.replace(" ", "_").replace(";", "_").replace("]", "_");
    }
}
