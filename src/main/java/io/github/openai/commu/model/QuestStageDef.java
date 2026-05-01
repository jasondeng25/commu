package io.github.openai.commu.model;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class QuestStageDef {
    private final String id;
    private final Map<String, String> pagesByNpcKey = new HashMap<>();
    private final Map<String, Set<String>> unlockedOptionsByNpc = new HashMap<>();
    private final Map<String, Set<String>> hiddenOptionsByNpc = new HashMap<>();

    public QuestStageDef(String id) {
        this.id = id;
    }

    public String id() { return id; }
    public Map<String, String> pagesByNpcKey() { return pagesByNpcKey; }
    public Map<String, Set<String>> unlockedOptionsByNpc() { return unlockedOptionsByNpc; }
    public Map<String, Set<String>> hiddenOptionsByNpc() { return hiddenOptionsByNpc; }

    public void unlockOption(String npcKey, String optionId) {
        unlockedOptionsByNpc.computeIfAbsent(npcKey, k -> new HashSet<>()).add(optionId);
    }

    public void hideOption(String npcKey, String optionId) {
        hiddenOptionsByNpc.computeIfAbsent(npcKey, k -> new HashSet<>()).add(optionId);
    }
}
