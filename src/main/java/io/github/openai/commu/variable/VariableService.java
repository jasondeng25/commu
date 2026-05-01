package io.github.openai.commu.variable;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.VariableDef;
import io.github.openai.commu.model.VariableScope;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public final class VariableService {
    private final CommuPlugin plugin;

    public VariableService(CommuPlugin plugin) { this.plugin = plugin; }

    public String value(UUID playerId, String npcKey, String questId, String variableId) {
        VariableDef def = plugin.variableRegistry().variable(variableId).orElse(null);
        if (def == null) return "0";
        if (def.scope() == VariableScope.GLOBAL) {
            return plugin.playerQuestStateService().globalVariable(def.id(), def.defaultValue());
        }
        String key = scopedKey(def, npcKey, questId);
        return plugin.playerQuestStateService().playerVariable(playerId, key, def.defaultValue());
    }

    public String value(Player player, String npcKey, String questId, String variableId) {
        return value(player.getUniqueId(), npcKey, questId, variableId);
    }

    public void set(UUID playerId, String npcKey, String questId, String variableId, String rawValue) {
        Optional<VariableDef> opt = plugin.variableRegistry().variable(variableId);
        if (opt.isEmpty()) return;
        VariableDef def = opt.get();
        String normalized = normalize(def, rawValue);
        if (def.scope() == VariableScope.GLOBAL) {
            plugin.playerQuestStateService().setGlobalVariable(def.id(), normalized);
            plugin.getServer().getOnlinePlayers().forEach(plugin.playerNameplateService()::refresh);
            return;
        }
        plugin.playerQuestStateService().setPlayerVariable(playerId, scopedKey(def, npcKey, questId), normalized);
        var player = plugin.getServer().getPlayer(playerId);
        if (player != null) plugin.playerNameplateService().refresh(player);
    }

    public void add(UUID playerId, String npcKey, String questId, String variableId, String amountRaw) {
        Optional<VariableDef> opt = plugin.variableRegistry().variable(variableId);
        if (opt.isEmpty()) return;
        VariableDef def = opt.get();
        if (!def.type().equalsIgnoreCase("integer")) return;
        int current = parseInt(value(playerId, npcKey, questId, variableId), 0);
        int amount = parseInt(amountRaw, 0);
        set(playerId, npcKey, questId, variableId, String.valueOf(current + amount));
    }

    public boolean compare(UUID playerId, String npcKey, String questId, String variableId, String operator, String expected) {
        Optional<VariableDef> opt = plugin.variableRegistry().variable(variableId);
        if (opt.isEmpty()) return false;
        VariableDef def = opt.get();
        String current = value(playerId, npcKey, questId, variableId);
        if (def.type().equalsIgnoreCase("integer")) {
            int left = parseInt(current, 0);
            int right = parseInt(expected, 0);
            return switch (operator) {
                case ">" -> left > right;
                case ">=" -> left >= right;
                case "<" -> left < right;
                case "<=" -> left <= right;
                case "!=", "ne" -> left != right;
                default -> left == right;
            };
        }
        String left = current.toLowerCase(Locale.ROOT);
        String right = expected.toLowerCase(Locale.ROOT);
        return switch (operator.toLowerCase(Locale.ROOT)) {
            case "!=", "ne" -> !left.equals(right);
            case "contains" -> left.contains(right);
            default -> left.equals(right);
        };
    }

    private String scopedKey(VariableDef def, String npcKey, String questId) {
        return switch (def.scope()) {
            case PLAYER_GLOBAL -> "player_global." + def.id();
            case PLAYER_NPC -> "player_npc." + (npcKey == null ? "unknown" : npcKey) + "." + def.id();
            case PLAYER_QUEST -> "player_quest." + (questId == null ? "unknown" : questId) + "." + def.id();
            case GLOBAL -> "global." + def.id();
        };
    }

    private String normalize(VariableDef def, String raw) {
        if (def.type().equalsIgnoreCase("integer")) {
            int value = parseInt(raw, parseInt(def.defaultValue(), 0));
            if (def.minValue() != null) value = Math.max(value, parseInt(def.minValue(), value));
            if (def.maxValue() != null) value = Math.min(value, parseInt(def.maxValue(), value));
            return String.valueOf(value);
        }
        return raw;
    }

    private int parseInt(String value, int fallback) {
        try { return Integer.parseInt(value); } catch (NumberFormatException ex) { return fallback; }
    }
}
