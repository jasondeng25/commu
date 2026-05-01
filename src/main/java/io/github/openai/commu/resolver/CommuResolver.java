package io.github.openai.commu.resolver;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.AssignmentRef;
import io.github.openai.commu.model.AssignmentType;
import io.github.openai.commu.model.CommuNpcBinding;
import io.github.openai.commu.model.DialogueOption;
import io.github.openai.commu.model.DialoguePage;
import io.github.openai.commu.model.PrefixVariant;
import io.github.openai.commu.model.QuestDef;
import io.github.openai.commu.model.QuestStageDef;
import io.github.openai.commu.model.ResolvedDialogue;
import io.github.openai.commu.model.ResolvedOption;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class CommuResolver {
    private final CommuPlugin plugin;

    public CommuResolver(CommuPlugin plugin) { this.plugin = plugin; }

    public Optional<ResolvedDialogue> resolve(Player player, String npcKey) {
        Optional<CommuNpcBinding> bindingOpt = plugin.npcRegistry().byKey(npcKey);
        if (bindingOpt.isEmpty()) return Optional.empty();
        CommuNpcBinding binding = bindingOpt.get();
        String requestedPageId = stageOverridePage(player, npcKey).orElse(binding.defaultPage());
        return resolveSpecific(player, npcKey, requestedPageId);
    }

    public Optional<ResolvedDialogue> resolveSpecific(Player player, String npcKey, String requestedPageId) {
        Optional<CommuNpcBinding> bindingOpt = plugin.npcRegistry().byKey(npcKey);
        if (bindingOpt.isEmpty()) return Optional.empty();
        CommuNpcBinding binding = bindingOpt.get();
        Optional<DialoguePage> pageOpt = findPageFromAssignments(binding, requestedPageId, player, npcKey);
        if (pageOpt.isEmpty()) return Optional.empty();
        DialoguePage page = pageOpt.get();
        List<ResolvedOption> options = new ArrayList<>();
        Set<String> forcedVisible = forcedVisibleOptions(player, npcKey);
        Set<String> forcedHidden = forcedHiddenOptions(player, npcKey);
        for (DialogueOption option : page.options()) {
            boolean visibleByStage = forcedVisible.isEmpty() || forcedVisible.contains(option.id());
            if (forcedHidden.contains(option.id())) continue;
            if (!visibleByStage) continue;
            boolean passes = plugin.conditionEvaluator().all(player, npcKey, null, option.conditions());
            if (passes) {
                options.add(new ResolvedOption(option.id(), option.text(), option.style(), option.hover(), true, List.copyOf(option.actions())));
                continue;
            }
            String mode = option.failDisplay() == null ? "HIDDEN" : option.failDisplay().toUpperCase();
            if ("LOCKED".equals(mode)) {
                options.add(new ResolvedOption(option.id(), option.lockedText(), option.lockedStyle(), option.lockedHover(), false, List.of()));
            }
        }
        String prefix = page.prefix();
        for (PrefixVariant variant : page.prefixes()) {
            if (plugin.conditionEvaluator().all(player, npcKey, null, variant.conditions())) {
                prefix = variant.text();
                break;
            }
        }
        return Optional.of(new ResolvedDialogue(npcKey, page.id(), page.defaultLineDelayTicks(), page.endDelayTicks(), prefix, page.lines(), options));
    }

    private Optional<String> stageOverridePage(Player player, String npcKey) {
        for (QuestDef quest : plugin.questRegistry().quests().values()) {
            Optional<String> active = plugin.playerQuestStateService().activeStage(player.getUniqueId(), quest.id());
            if (active.isEmpty()) continue;
            QuestStageDef stage = quest.stages().get(active.get());
            if (stage == null) continue;
            String pageId = stage.pagesByNpcKey().get(npcKey);
            if (pageId != null) return Optional.of(pageId);
        }
        return Optional.empty();
    }

    private Set<String> forcedVisibleOptions(Player player, String npcKey) {
        for (QuestDef quest : plugin.questRegistry().quests().values()) {
            Optional<String> active = plugin.playerQuestStateService().activeStage(player.getUniqueId(), quest.id());
            if (active.isEmpty()) continue;
            QuestStageDef stage = quest.stages().get(active.get());
            if (stage == null) continue;
            Set<String> values = stage.unlockedOptionsByNpc().get(npcKey);
            if (values != null) return values;
        }
        return Set.of();
    }

    private Set<String> forcedHiddenOptions(Player player, String npcKey) {
        for (QuestDef quest : plugin.questRegistry().quests().values()) {
            Optional<String> active = plugin.playerQuestStateService().activeStage(player.getUniqueId(), quest.id());
            if (active.isEmpty()) continue;
            QuestStageDef stage = quest.stages().get(active.get());
            if (stage == null) continue;
            Set<String> values = stage.hiddenOptionsByNpc().get(npcKey);
            if (values != null) return values;
        }
        return Set.of();
    }

    private Optional<DialoguePage> findPageFromAssignments(CommuNpcBinding binding, String requestedPageId, Player player, String npcKey) {
        return binding.assignments().stream()
                .filter(a -> a.type() == AssignmentType.DIALOGUE_SET)
                .sorted(Comparator.comparingInt(AssignmentRef::priority).reversed())
                .flatMap(ref -> plugin.dialogueRegistry().findCandidatePages(ref.id(), requestedPageId).stream())
                .filter(p -> plugin.conditionEvaluator().all(player, npcKey, null, p.conditions()))
                .findFirst();
    }
}
