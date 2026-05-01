package io.github.openai.commu.papi;

import io.github.openai.commu.CommuPlugin;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

public final class CommuPlaceholderExpansion extends PlaceholderExpansion {
    private final CommuPlugin plugin;

    public CommuPlaceholderExpansion(CommuPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "commu";
    }

    @Override
    public @NotNull String getAuthor() {
        return "OpenAI";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null || player.getUniqueId() == null) return "";
        if (params.startsWith("var_")) {
            String tail = params.substring(4);
            String[] parts = tail.split("__", 3);
            String variable = parts.length >= 1 ? parts[0] : "";
            String npcKey = parts.length >= 2 && !parts[1].isBlank() ? parts[1] : null;
            String questId = parts.length >= 3 && !parts[2].isBlank() ? parts[2] : null;
            return plugin.variableService().value(player.getUniqueId(), npcKey, questId, variable);
        }
        if (params.startsWith("quest_stage_")) {
            String questId = params.substring("quest_stage_".length());
            return plugin.playerQuestStateService().activeStage(player.getUniqueId(), questId).orElse("");
        }
        return null;
    }
}
