package io.github.openai.commu.model;

import java.util.ArrayList;
import java.util.List;

public final class DialogueOption {
    private final String id;
    private String text;
    private String style = "normal";
    private String hover;
    private String failDisplay = "HIDDEN";
    private String lockedText = "???";
    private String lockedStyle = "locked";
    private String lockedHover;
    private final List<ConditionBlock> conditions = new ArrayList<>();
    private final List<ActionDef> actions = new ArrayList<>();

    public DialogueOption(String id) {
        this.id = id;
    }

    public String id() { return id; }
    public String text() { return text; }
    public void text(String text) { this.text = text; }
    public String style() { return style; }
    public void style(String style) { this.style = style; }
    public String hover() { return hover; }
    public void hover(String hover) { this.hover = hover; }
    public String failDisplay() { return failDisplay; }
    public void failDisplay(String failDisplay) { this.failDisplay = failDisplay; }
    public String lockedText() { return lockedText; }
    public void lockedText(String lockedText) { this.lockedText = lockedText; }
    public String lockedStyle() { return lockedStyle; }
    public void lockedStyle(String lockedStyle) { this.lockedStyle = lockedStyle; }
    public String lockedHover() { return lockedHover; }
    public void lockedHover(String lockedHover) { this.lockedHover = lockedHover; }
    public List<ConditionBlock> conditions() { return conditions; }
    public List<ActionDef> actions() { return actions; }
}
