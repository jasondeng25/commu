package io.github.openai.commu.quest;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.PlayerQuestState;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class PlayerQuestStateService {
    private final CommuPlugin plugin;
    private final Map<UUID, PlayerQuestState> states = new LinkedHashMap<>();
    private final Map<String, String> globalVariables = new LinkedHashMap<>();

    public PlayerQuestStateService(CommuPlugin plugin) { this.plugin = plugin; }

    public void load() {
        states.clear();
        globalVariables.clear();
        File file = file();
        if (!file.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection globals = yaml.getConfigurationSection("global-variables");
        if (globals != null) {
            for (String key : globals.getKeys(false)) globalVariables.put(key, String.valueOf(globals.get(key)));
        }
        ConfigurationSection root = yaml.getConfigurationSection("players");
        if (root == null) return;
        for (String id : root.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(id);
                PlayerQuestState state = new PlayerQuestState(uuid);
                ConfigurationSection sec = root.getConfigurationSection(id);
                if (sec == null) continue;
                ConfigurationSection active = sec.getConfigurationSection("active-quests");
                if (active != null) {
                    for (String q : active.getKeys(false)) state.activeQuestStages().put(q, active.getString(q, "start"));
                }
                state.completedQuests().addAll(sec.getStringList("completed-quests"));
                ConfigurationSection variables = sec.getConfigurationSection("variables");
                if (variables != null) {
                    for (String key : variables.getKeys(false)) state.variables().put(key, String.valueOf(variables.get(key)));
                }
                states.put(uuid, state);
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<String, String> entry : globalVariables.entrySet()) yaml.set("global-variables." + entry.getKey(), entry.getValue());
        for (PlayerQuestState state : states.values()) {
            String base = "players." + state.playerId();
            for (Map.Entry<String, String> e : state.activeQuestStages().entrySet()) yaml.set(base + ".active-quests." + e.getKey(), e.getValue());
            yaml.set(base + ".completed-quests", state.completedQuests().stream().toList());
            for (Map.Entry<String, String> e : state.variables().entrySet()) yaml.set(base + ".variables." + e.getKey(), e.getValue());
        }
        try { yaml.save(file()); } catch (IOException e) { plugin.getLogger().warning("Failed to save player-state.yml: " + e.getMessage()); }
    }

    private File file() { return new File(plugin.getDataFolder(), "player-state.yml"); }
    public PlayerQuestState state(UUID playerId) { return states.computeIfAbsent(playerId, PlayerQuestState::new); }
    public Optional<String> activeStage(UUID playerId, String questId) { return Optional.ofNullable(state(playerId).activeQuestStages().get(questId)); }
    public void startQuest(UUID playerId, String questId, String stageId) { state(playerId).activeQuestStages().put(questId, stageId); save(); }
    public void setStage(UUID playerId, String questId, String stageId) { state(playerId).activeQuestStages().put(questId, stageId); save(); }
    public void completeQuest(UUID playerId, String questId) { PlayerQuestState state = state(playerId); state.activeQuestStages().remove(questId); state.completedQuests().add(questId); save(); }
    public void removeQuest(UUID playerId, String questId) { PlayerQuestState state = state(playerId); state.activeQuestStages().remove(questId); state.completedQuests().remove(questId); save(); }
    public boolean isCompleted(UUID playerId, String questId) { return state(playerId).completedQuests().contains(questId); }
    public String playerVariable(UUID playerId, String key, String fallback) { return state(playerId).variables().getOrDefault(key, fallback); }
    public void setPlayerVariable(UUID playerId, String key, String value) { state(playerId).variables().put(key, value); save(); }
    public String globalVariable(String key, String fallback) { return globalVariables.getOrDefault(key, fallback); }
    public void setGlobalVariable(String key, String value) { globalVariables.put(key, value); save(); }
}
