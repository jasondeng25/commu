package io.github.openai.commu.config;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.ConditionBlock;
import io.github.openai.commu.model.ConditionPresetDef;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ConditionPresetRegistry {
    private final CommuPlugin plugin;
    private final Map<String, ConditionPresetDef> presets = new LinkedHashMap<>();

    public ConditionPresetRegistry(CommuPlugin plugin) { this.plugin = plugin; }

    public void load() {
        presets.clear();
        File file = new File(plugin.getDataFolder(), "conditions.yml");
        if (!file.exists()) {
            plugin.saveResource("examples/conditions.example.yml", false);
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("condition-presets");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection sec = root.getConfigurationSection(id);
            if (sec == null) continue;
            ConditionPresetDef def = new ConditionPresetDef(id);
            def.category(sec.getString("category", "general"));
            def.displayName(sec.getString("display-name", id));
            def.description(sec.getString("description", ""));
            List<Map<?, ?>> rawBlocks = sec.getMapList("blocks");
            for (Map<?, ?> map : rawBlocks) {
                ConditionBlock block = new ConditionBlock();
                Object typeVal = map.get("type");
                block.type(typeVal != null ? String.valueOf(typeVal) : "permission");
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    String key = String.valueOf(entry.getKey());
                    if (!"type".equals(key)) block.params().put(key, String.valueOf(entry.getValue()));
                }
                def.blocks().add(block);
            }
            presets.put(id, def);
        }
    }

    public List<ConditionBlock> preset(String id) {
        ConditionPresetDef def = presets.get(id);
        return def == null ? List.of() : def.blocks();
    }

    public Map<String, ConditionPresetDef> presets() { return presets; }

    public Map<String, List<ConditionPresetDef>> byCategory() {
        Map<String, List<ConditionPresetDef>> out = new LinkedHashMap<>();
        for (ConditionPresetDef def : presets.values()) {
            out.computeIfAbsent(def.category(), k -> new ArrayList<>()).add(def);
        }
        return out;
    }
}
