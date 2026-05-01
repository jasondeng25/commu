package io.github.openai.commu.model;

import java.util.ArrayList;
import java.util.List;

public final class ConditionPresetDef {
    private final String id;
    private String category = "general";
    private String displayName;
    private String description = "";
    private final List<ConditionBlock> blocks = new ArrayList<>();

    public ConditionPresetDef(String id) {
        this.id = id;
        this.displayName = id;
    }

    public String id() { return id; }
    public String category() { return category; }
    public void category(String category) { this.category = category; }
    public String displayName() { return displayName; }
    public void displayName(String displayName) { this.displayName = displayName; }
    public String description() { return description; }
    public void description(String description) { this.description = description; }
    public List<ConditionBlock> blocks() { return blocks; }
}
