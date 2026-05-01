package io.github.openai.commu.model;

import java.util.ArrayList;
import java.util.List;

public final class DialoguePage {
    private final String id;
    private int defaultLineDelayTicks = 20;
    private int endDelayTicks = 20;
    private String prefix = "{npc_name}";
    private final List<PrefixVariant> prefixes = new ArrayList<>();
    private final List<DialogueLine> lines = new ArrayList<>();
    private final List<DialogueOption> options = new ArrayList<>();
    private final List<ConditionBlock> conditions = new ArrayList<>();

    public DialoguePage(String id) {
        this.id = id;
    }

    public String id() { return id; }
    public int defaultLineDelayTicks() { return defaultLineDelayTicks; }
    public void defaultLineDelayTicks(int value) { this.defaultLineDelayTicks = value; }
    public int endDelayTicks() { return endDelayTicks; }
    public void endDelayTicks(int value) { this.endDelayTicks = value; }
    public String prefix() { return prefix; }
    public void prefix(String value) { this.prefix = value; }
    public List<PrefixVariant> prefixes() { return prefixes; }
    public List<DialogueLine> lines() { return lines; }
    public List<DialogueOption> options() { return options; }
    public List<ConditionBlock> conditions() { return conditions; }
}
