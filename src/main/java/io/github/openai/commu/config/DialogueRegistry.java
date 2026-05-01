package io.github.openai.commu.config;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.ActionDef;
import io.github.openai.commu.model.ConditionBlock;
import io.github.openai.commu.model.DialogueLine;
import io.github.openai.commu.model.DialogueOption;
import io.github.openai.commu.model.DialoguePage;
import io.github.openai.commu.model.DialogueSet;
import io.github.openai.commu.model.PrefixVariant;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class DialogueRegistry {
    private final CommuPlugin plugin;
    private final Map<String, DialogueSet> sets = new LinkedHashMap<>();

    public DialogueRegistry(CommuPlugin plugin) { this.plugin = plugin; }

    public void load() {
        sets.clear();
        File file = new File(plugin.getDataFolder(), "dialogues.yml");
        if (!file.exists()) {
            plugin.saveResource("examples/dialogues.example.yml", false);
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("dialogue-sets");
        if (root == null) return;
        for (String setId : root.getKeys(false)) {
            DialogueSet set = new DialogueSet(setId);
            ConfigurationSection setSec = root.getConfigurationSection(setId);
            if (setSec == null) continue;
            ConfigurationSection pagesSec = setSec.getConfigurationSection("pages");
            if (pagesSec == null) continue;
            for (String pageId : pagesSec.getKeys(false)) {
                ConfigurationSection pageSec = pagesSec.getConfigurationSection(pageId);
                if (pageSec == null) continue;
                DialoguePage page = new DialoguePage(pageId);
                page.defaultLineDelayTicks(pageSec.getInt("default-line-delay-ticks", 20));
                page.endDelayTicks(pageSec.getInt("end-delay-ticks", 20));
                page.prefix(pageSec.getString("prefix", "{npc_name}"));
                for (Map<?, ?> prefixMap : pageSec.getMapList("prefixes")) {
                    PrefixVariant variant = new PrefixVariant();
                    variant.text(prefixMap.containsKey("text") ? String.valueOf(prefixMap.get("text")) : "");
                    loadConditions(listMap(prefixMap.get("conditions")), variant.conditions());
                    page.prefixes().add(variant);
                }
                loadLines(pageSec.getList("lines"), page.lines());
                loadConditions(pageSec.getMapList("conditions"), page.conditions());
                for (Map<?, ?> optionMap : pageSec.getMapList("options")) {
                    String id = optionMap.containsKey("id") ? String.valueOf(optionMap.get("id")) : "opt";
                    DialogueOption option = new DialogueOption(id);
                    option.text(optionMap.containsKey("text") ? String.valueOf(optionMap.get("text")) : option.id());
                    option.style(optionMap.containsKey("style") ? String.valueOf(optionMap.get("style")) : "normal");
                    if (optionMap.containsKey("hover")) option.hover(String.valueOf(optionMap.get("hover")));
                    if (optionMap.containsKey("fail-display")) option.failDisplay(String.valueOf(optionMap.get("fail-display")));
                    if (optionMap.containsKey("locked-text")) option.lockedText(String.valueOf(optionMap.get("locked-text")));
                    if (optionMap.containsKey("locked-style")) option.lockedStyle(String.valueOf(optionMap.get("locked-style")));
                    if (optionMap.containsKey("locked-hover")) option.lockedHover(String.valueOf(optionMap.get("locked-hover")));
                    loadConditions(listMap(optionMap.get("conditions")), option.conditions());
                    loadActions(listMap(optionMap.get("actions")), option.actions());
                    page.options().add(option);
                }
                set.pages().put(pageId, page);
            }
            sets.put(setId, set);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<?, ?>> listMap(Object object) {
        return object instanceof List<?> list ? (List<Map<?, ?>>) list : List.of();
    }

    @SuppressWarnings("unchecked")
    private void loadLines(List<?> raw, List<DialogueLine> out) {
        if (raw == null) return;
        for (Object entry : raw) {
            if (entry instanceof String s) {
                out.add(new DialogueLine(s, null));
            } else if (entry instanceof Map<?, ?> map) {
                String text = map.containsKey("text") ? String.valueOf(map.get("text")) : "";
                Integer delay = null;
                if (map.containsKey("delay-ticks")) {
                    try { delay = Integer.parseInt(String.valueOf(map.get("delay-ticks"))); } catch (NumberFormatException ignored) {}
                }
                out.add(new DialogueLine(text, delay));
            }
        }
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
                String key = String.valueOf(entry.getKey());
                if (!"type".equals(key) && !"preset".equals(key)) block.params().put(key, String.valueOf(entry.getValue()));
            }
            out.add(block);
        }
    }

    private void loadActions(List<Map<?, ?>> maps, List<ActionDef> out) {
        for (Map<?, ?> map : maps) {
            ActionDef def = new ActionDef();
            String type = map.containsKey("type") ? String.valueOf(map.get("type")) : "close";
            def.type(type);
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey());
                if (!"type".equals(key)) def.params().put(key, String.valueOf(entry.getValue()));
            }
            out.add(def);
        }
    }

    public Optional<DialoguePage> findPage(String setId, String pageId) {
        DialogueSet set = sets.get(setId);
        if (set == null) return Optional.empty();
        return Optional.ofNullable(set.pages().get(pageId));
    }

    public List<DialoguePage> findCandidatePages(String setId, String pageId) {
        DialogueSet set = sets.get(setId);
        if (set == null) return List.of();
        List<DialoguePage> pages = new ArrayList<>();
        for (DialoguePage page : set.pages().values()) {
            if (page.id().equals(pageId) || page.id().startsWith(pageId + "@")) {
                pages.add(page);
            }
        }
        pages.sort(Comparator.comparingInt(page -> page.id().equals(pageId) ? 1 : 0));
        return pages;
    }

    public Map<String, DialogueSet> sets() { return sets; }
}
