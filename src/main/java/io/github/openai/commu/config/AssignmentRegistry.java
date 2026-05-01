package io.github.openai.commu.config;

import io.github.openai.commu.CommuPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

public final class AssignmentRegistry {
    private final CommuPlugin plugin;
    private final Map<String, Map<String, String>> profiles = new LinkedHashMap<>();

    public AssignmentRegistry(CommuPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        profiles.clear();
        File file = new File(plugin.getDataFolder(), "assignments.yml");
        if (!file.exists()) {
            plugin.saveResource("examples/assignments.example.yml", false);
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("profiles");
        if (root == null) return;
        for (String key : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(key);
            if (section == null) continue;
            Map<String, String> values = new LinkedHashMap<>();
            for (String sub : section.getKeys(false)) {
                values.put(sub, String.valueOf(section.get(sub)));
            }
            profiles.put(key, values);
        }
    }

    public Map<String, String> profile(String id) {
        return profiles.getOrDefault(id, Map.of());
    }
}
