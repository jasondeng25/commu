package io.github.openai.commu.config;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.AssignmentRef;
import io.github.openai.commu.model.AssignmentType;
import io.github.openai.commu.model.CommuNpcBinding;
import io.github.openai.commu.model.ConditionBlock;
import io.github.openai.commu.model.PrefixVariant;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class CommuNpcRegistry {
    private final CommuPlugin plugin;
    private final Map<String, CommuNpcBinding> byKey = new LinkedHashMap<>();

    public CommuNpcRegistry(CommuPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        byKey.clear();
        File file = file();
        if (!file.exists()) {
            plugin.saveResource("examples/npcs.example.yml", false);
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("npcs");
        if (root == null) {
            return;
        }
        for (String key : root.getKeys(false)) {
            ConfigurationSection section = root.getConfigurationSection(key);
            if (section == null) continue;
            CommuNpcBinding binding = new CommuNpcBinding(key);
            binding.citizensId(section.getInt("citizens-id", -1));
            binding.displayName(section.getString("display-name", key));
            binding.defaultPage(section.getString("default-page", "generic_unavailable"));
            binding.dynamicNameplate(section.getBoolean("display.dynamic-nameplate", false));
            for (Map<?, ?> rawMode : section.getMapList("display.overhead-name.modes")) {
                PrefixVariant mode = new PrefixVariant();
                mode.text(rawMode.containsKey("text") ? String.valueOf(rawMode.get("text")) : binding.displayName());
                loadConditions(listMap(rawMode.get("conditions")), mode.conditions());
                binding.overheadNameModes().add(mode);
            }
            for (Map<?, ?> raw : section.getMapList("assignments")) {
                String typeName = raw.containsKey("type") ? String.valueOf(raw.get("type")) : "DIALOGUE_SET";
                String id = raw.containsKey("id") ? String.valueOf(raw.get("id")) : "";
                int priority = parseInt(raw.containsKey("priority") ? String.valueOf(raw.get("priority")) : "0", 0);
                binding.assignments().add(new AssignmentRef(AssignmentType.valueOf(typeName.toUpperCase()), id, priority));
            }
            byKey.put(key, binding);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<?, ?>> listMap(Object object) {
        return object instanceof List<?> list ? (List<Map<?, ?>>) list : List.of();
    }

    private void loadConditions(List<Map<?, ?>> maps, List<ConditionBlock> out) {
        for (Map<?, ?> map : maps) {
            if (map.containsKey("preset")) {
                out.addAll(plugin.conditionPresetRegistry().preset(String.valueOf(map.get("preset"))));
                continue;
            }
            ConditionBlock block = new ConditionBlock();
            String type = map.containsKey("type") ? String.valueOf(map.get("type")) : "permission";
            block.type(type);
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String k = String.valueOf(entry.getKey());
                if (!"type".equals(k) && !"preset".equals(k)) block.params().put(k, String.valueOf(entry.getValue()));
            }
            out.add(block);
        }
    }

    private int parseInt(String in, int fallback) {
        try { return Integer.parseInt(in); } catch (Exception ignored) { return fallback; }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (CommuNpcBinding binding : byKey.values()) {
            String base = "npcs." + binding.key();
            yaml.set(base + ".citizens-id", binding.citizensId());
            yaml.set(base + ".display-name", binding.displayName());
            yaml.set(base + ".default-page", binding.defaultPage());
            yaml.set(base + ".display.dynamic-nameplate", binding.dynamicNameplate());
            int m = 0;
            for (PrefixVariant variant : binding.overheadNameModes()) {
                String path = base + ".display.overhead-name.modes." + m++;
                yaml.set(path + ".text", variant.text());
                int c = 0;
                for (ConditionBlock block : variant.conditions()) {
                    String cp = path + ".conditions." + c++;
                    yaml.set(cp + ".type", block.type());
                    for (Map.Entry<String, String> entry : block.params().entrySet()) {
                        yaml.set(cp + "." + entry.getKey(), entry.getValue());
                    }
                }
            }
            int i = 0;
            for (AssignmentRef ref : binding.assignments()) {
                String path = base + ".assignments." + i++;
                yaml.set(path + ".type", ref.type().name().toLowerCase());
                yaml.set(path + ".id", ref.id());
                yaml.set(path + ".priority", ref.priority());
            }
        }
        try {
            yaml.save(file());
        } catch (IOException e) {
            plugin.getLogger().warning("Failed to save npcs.yml: " + e.getMessage());
        }
    }

    private File file() {
        return new File(plugin.getDataFolder(), "npcs.yml");
    }

    public Optional<CommuNpcBinding> byKey(String key) { return Optional.ofNullable(byKey.get(key)); }
    public Optional<CommuNpcBinding> byCitizensId(int id) {
        return byKey.values().stream().filter(b -> b.citizensId() == id).findFirst();
    }
    public CommuNpcBinding getOrCreate(String key) { return byKey.computeIfAbsent(key, CommuNpcBinding::new); }
    public Collection<CommuNpcBinding> all() { return byKey.values(); }
    public java.util.Set<String> keys() { return byKey.keySet(); }
}
