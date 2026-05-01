package io.github.openai.commu.resolver;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.ConditionBlock;
import org.bukkit.entity.Player;

import java.util.List;

public final class ConditionEvaluator {
    private final CommuPlugin plugin;

    public ConditionEvaluator(CommuPlugin plugin) { this.plugin = plugin; }

    public boolean all(Player player, String npcKey, String questId, List<ConditionBlock> blocks) {
        for (ConditionBlock block : blocks) {
            if (!test(player, npcKey, questId, block)) return false;
        }
        return true;
    }

    public boolean any(Player player, String npcKey, String questId, List<ConditionBlock> blocks) {
        if (blocks.isEmpty()) return true;
        for (ConditionBlock block : blocks) {
            if (test(player, npcKey, questId, block)) return true;
        }
        return false;
    }

    public boolean test(Player player, String npcKey, String questId, ConditionBlock block) {
        String type = block.type() == null ? "" : block.type().toLowerCase();
        return switch (type) {
            case "permission" -> player.hasPermission(block.params().getOrDefault("value", ""));
            case "quest_stage" -> plugin.playerQuestStateService()
                    .activeStage(player.getUniqueId(), block.params().getOrDefault("quest", questId))
                    .map(s -> s.equalsIgnoreCase(block.params().getOrDefault("stage", ""))).orElse(false);
            case "quest_completed" -> plugin.playerQuestStateService()
                    .isCompleted(player.getUniqueId(), block.params().getOrDefault("quest", questId));
            case "variable_compare" -> plugin.variableService().compare(
                    player.getUniqueId(),
                    block.params().getOrDefault("npc", npcKey),
                    block.params().getOrDefault("quest", questId),
                    block.params().getOrDefault("variable", ""),
                    block.params().getOrDefault("operator", "=="),
                    block.params().getOrDefault("value", "0")
            );
            case "denizen_check" -> true;
            default -> true;
        };
    }
}
