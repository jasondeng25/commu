package io.github.openai.commu.model;

import java.util.List;

public record ResolvedOption(String id, String text, String style, String hover, boolean available, List<ActionDef> actions) {}
