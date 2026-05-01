package io.github.openai.commu.model;

public final class DialogueLine {
    private final String text;
    private final Integer delayTicks;

    public DialogueLine(String text, Integer delayTicks) {
        this.text = text;
        this.delayTicks = delayTicks;
    }

    public String text() { return text; }
    public Integer delayTicks() { return delayTicks; }
}
