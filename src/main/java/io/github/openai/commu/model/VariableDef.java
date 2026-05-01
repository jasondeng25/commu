package io.github.openai.commu.model;

public final class VariableDef {
    private final String id;
    private String type = "integer";
    private VariableScope scope = VariableScope.PLAYER_GLOBAL;
    private String defaultValue = "0";
    private String minValue;
    private String maxValue;
    private String displayName;
    private boolean hidden;
    private boolean persistent = true;
    private String category = "general";

    public VariableDef(String id) { this.id = id; }
    public String id() { return id; }
    public String type() { return type; }
    public void type(String type) { this.type = type; }
    public VariableScope scope() { return scope; }
    public void scope(VariableScope scope) { this.scope = scope; }
    public String defaultValue() { return defaultValue; }
    public void defaultValue(String defaultValue) { this.defaultValue = defaultValue; }
    public String minValue() { return minValue; }
    public void minValue(String minValue) { this.minValue = minValue; }
    public String maxValue() { return maxValue; }
    public void maxValue(String maxValue) { this.maxValue = maxValue; }
    public String displayName() { return displayName; }
    public void displayName(String displayName) { this.displayName = displayName; }
    public boolean hidden() { return hidden; }
    public void hidden(boolean hidden) { this.hidden = hidden; }
    public boolean persistent() { return persistent; }
    public void persistent(boolean persistent) { this.persistent = persistent; }
    public String category() { return category; }
    public void category(String category) { this.category = category; }
}
