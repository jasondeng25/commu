package io.github.openai.commu.config;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.QuestDef;
import io.github.openai.commu.model.QuestStageDef;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class QuestRegistry {
    private final CommuPlugin plugin;
    private final Map<String, QuestDef> quests = new LinkedHashMap<>();

    public QuestRegistry(CommuPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        quests.clear();
        File file = new File(plugin.getDataFolder(), "quests.yml");
        if (!file.exists()) {
            plugin.saveResource("examples/quests.example.yml", false);
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("quests");
        if (root == null) return;
        for (String questId : root.getKeys(false)) {
            ConfigurationSection qSec = root.getConfigurationSection(questId);
            if (qSec == null) continue;
            QuestDef quest = new QuestDef(questId);
            quest.displayName(qSec.getString("name", questId));
            quest.startStage(qSec.getString("start-stage", "start"));
            ConfigurationSection stagesSec = qSec.getConfigurationSection("stages");
            if (stagesSec != null) {
                for (String stageId : stagesSec.getKeys(false)) {
                    ConfigurationSection stageSec = stagesSec.getConfigurationSection(stageId);
                    if (stageSec == null) continue;
                    QuestStageDef stage = new QuestStageDef(stageId);
                    ConfigurationSection pagesSec = stageSec.getConfigurationSection("pages");
                    if (pagesSec != null) {
                        for (String npcKey : pagesSec.getKeys(false)) {
                            stage.pagesByNpcKey().put(npcKey, pagesSec.getString(npcKey));
                        }
                    }
                    ConfigurationSection unlockSec = stageSec.getConfigurationSection("unlock-options");
                    if (unlockSec != null) {
                        for (String npcKey : unlockSec.getKeys(false)) {
                            for (String optionId : unlockSec.getStringList(npcKey)) {
                                stage.unlockOption(npcKey, optionId);
                            }
                        }
                    }
                    ConfigurationSection hideSec = stageSec.getConfigurationSection("hide-options");
                    if (hideSec != null) {
                        for (String npcKey : hideSec.getKeys(false)) {
                            for (String optionId : hideSec.getStringList(npcKey)) {
                                stage.hideOption(npcKey, optionId);
                            }
                        }
                    }
                    quest.stages().put(stageId, stage);
                }
            }
            quests.put(questId, quest);
        }
    }

    public Optional<QuestDef> quest(String id) { return Optional.ofNullable(quests.get(id)); }
    public Map<String, QuestDef> quests() { return quests; }
}
