package io.github.openai.commu.config;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.ActionDef;
import io.github.openai.commu.model.ActionPresetDef;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ActionPresetRegistry {
    private final CommuPlugin plugin;
    private final Map<String, ActionPresetDef> presets = new LinkedHashMap<>();

    public ActionPresetRegistry(CommuPlugin plugin) { this.plugin = plugin; }

    public void load() {
        presets.clear();
        File file = new File(plugin.getDataFolder(), "actions.yml");
        if (!file.exists()) {
            plugin.saveResource("examples/actions.example.yml", false);
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("action-presets");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection sec = root.getConfigurationSection(id);
            if (sec == null) continue;
            ActionPresetDef def = new ActionPresetDef(id);
            def.category(sec.getString("category", "general"));
            def.displayName(sec.getString("display-name", id));
            def.description(sec.getString("description", ""));
            List<Map<?, ?>> rawActions = sec.getMapList("actions");
            for (Map<?, ?> map : rawActions) {
                ActionDef action = new ActionDef();
                Object typeVal = map.get("type");
                action.type(typeVal != null ? String.valueOf(typeVal) : "close");
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    String key = String.valueOf(entry.getKey());
                    if (!"type".equals(key)) action.params().put(key, String.valueOf(entry.getValue()));
                }
                def.actions().add(action);
            }
            presets.put(id, def);
        }
    }

    public Map<String, ActionPresetDef> presets() { return presets; }

    public Map<String, List<ActionPresetDef>> byCategory() {
        Map<String, List<ActionPresetDef>> out = new LinkedHashMap<>();
        for (ActionPresetDef def : presets.values()) {
            out.computeIfAbsent(def.category(), k -> new ArrayList<>()).add(def);
        }
        return out;
    }
}
