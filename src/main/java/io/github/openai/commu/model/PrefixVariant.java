package io.github.openai.commu.model;

import java.util.ArrayList;
import java.util.List;

public final class PrefixVariant {
    private String text;
    private final List<ConditionBlock> conditions = new ArrayList<>();

    public String text() { return text; }
    public void text(String text) { this.text = text; }
    public List<ConditionBlock> conditions() { return conditions; }
}
