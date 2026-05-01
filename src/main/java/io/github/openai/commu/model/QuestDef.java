package io.github.openai.commu.model;

import java.util.LinkedHashMap;
import java.util.Map;

public final class QuestDef {
    private final String id;
    private String displayName;
    private String startStage;
    private final Map<String, QuestStageDef> stages = new LinkedHashMap<>();

    public QuestDef(String id) {
        this.id = id;
    }

    public String id() { return id; }
    public String displayName() { return displayName; }
    public void displayName(String displayName) { this.displayName = displayName; }
    public String startStage() { return startStage; }
    public void startStage(String startStage) { this.startStage = startStage; }
    public Map<String, QuestStageDef> stages() { return stages; }
}
