package io.github.openai.commu.model;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class PlayerQuestState {
    private final UUID playerId;
    private final Map<String, String> activeQuestStages = new HashMap<>();
    private final Set<String> completedQuests = new HashSet<>();
    private final Map<String, String> variables = new HashMap<>();

    public PlayerQuestState(UUID playerId) {
        this.playerId = playerId;
    }

    public UUID playerId() { return playerId; }
    public Map<String, String> activeQuestStages() { return activeQuestStages; }
    public Set<String> completedQuests() { return completedQuests; }
    public Map<String, String> variables() { return variables; }
}
