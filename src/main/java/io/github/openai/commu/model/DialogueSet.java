package io.github.openai.commu.model;

import java.util.HashMap;
import java.util.Map;

public final class DialogueSet {
    private final String id;
    private final Map<String, DialoguePage> pages = new HashMap<>();

    public DialogueSet(String id) {
        this.id = id;
    }

    public String id() { return id; }
    public Map<String, DialoguePage> pages() { return pages; }
}
