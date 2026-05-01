package io.github.openai.commu.model;

import java.util.List;

public record ResolvedDialogue(String npcKey, String pageId, int defaultLineDelayTicks, int endDelayTicks,
                               String resolvedPrefix, List<DialogueLine> lines, List<ResolvedOption> options) {
}
