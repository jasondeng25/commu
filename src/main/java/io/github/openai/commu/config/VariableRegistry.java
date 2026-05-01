package io.github.openai.commu.config;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.VariableDef;
import io.github.openai.commu.model.VariableScope;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class VariableRegistry {
    private final CommuPlugin plugin;
    private final Map<String, VariableDef> variables = new LinkedHashMap<>();

    public VariableRegistry(CommuPlugin plugin) { this.plugin = plugin; }

    public void load() {
        variables.clear();
        File file = new File(plugin.getDataFolder(), "variables.yml");
        if (!file.exists()) {
            plugin.saveResource("examples/variables.example.yml", false);
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("variables");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            ConfigurationSection sec = root.getConfigurationSection(id);
            if (sec == null) continue;
            VariableDef def = new VariableDef(id);
            def.type(sec.getString("type", "integer"));
            try {
                def.scope(VariableScope.valueOf(sec.getString("scope", "PLAYER_GLOBAL").toUpperCase()));
            } catch (IllegalArgumentException ex) {
                def.scope(VariableScope.PLAYER_GLOBAL);
            }
            def.defaultValue(String.valueOf(sec.get("default", "0")));
            if (sec.contains("min")) def.minValue(String.valueOf(sec.get("min")));
            if (sec.contains("max")) def.maxValue(String.valueOf(sec.get("max")));
            def.displayName(sec.getString("display-name", id));
            def.hidden(sec.getBoolean("hidden", false));
            def.persistent(sec.getBoolean("persistent", true));
            def.category(sec.getString("category", "general"));
            variables.put(id, def);
        }
    }

    public Optional<VariableDef> variable(String id) { return Optional.ofNullable(variables.get(id)); }
    public Map<String, VariableDef> variables() { return variables; }
}
