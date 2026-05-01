package io.github.openai.commu.display;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.CommuNpcBinding;
import io.github.openai.commu.model.PrefixVariant;
import org.bukkit.entity.Player;

public final class DisplayResolver {
    private final CommuPlugin plugin;

    public DisplayResolver(CommuPlugin plugin) {
        this.plugin = plugin;
    }

    public String resolveOverheadName(Player player, CommuNpcBinding binding) {
        for (PrefixVariant variant : binding.overheadNameModes()) {
            if (plugin.conditionEvaluator().all(player, binding.key(), null, variant.conditions())) {
                return sanitize(resolvePlaceholders(variant.text(), binding));
            }
        }
        return sanitize(resolvePlaceholders(binding.displayName(), binding));
    }

    private String resolvePlaceholders(String text, CommuNpcBinding binding) {
        String base = text == null || text.isBlank() ? binding.displayName() : text;
        return base.replace("{npc_name}", binding.displayName())
                .replace("{commu_key}", binding.key())
                .replace("{unknown}", plugin.styleRegistry().unknownPrefix());
    }

    private String sanitize(String input) {
        if (input == null || input.isBlank()) return plugin.styleRegistry().unknownPrefix();
        return input.length() > 64 ? input.substring(0, 64) : input;
    }
}
