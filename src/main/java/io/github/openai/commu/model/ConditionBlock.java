package io.github.openai.commu.model;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ConditionBlock {
    private String type;
    private final Map<String, String> params = new LinkedHashMap<>();

    public String type() { return type; }
    public void type(String type) { this.type = type; }
    public Map<String, String> params() { return params; }
}
