package io.github.openai.commu.conversation;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.ActionDef;
import io.github.openai.commu.model.DialogueLine;
import io.github.openai.commu.model.ResolvedDialogue;
import io.github.openai.commu.model.ResolvedOption;
import io.github.openai.commu.trait.CommuTrait;
import io.github.openai.commu.util.Msg;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.event.NPCRightClickEvent;
import net.citizensnpcs.api.npc.NPC;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ConversationService implements Listener {
    private final CommuPlugin plugin;
    private final Map<UUID, ConversationSession> open = new HashMap<>();
    private BukkitTask timeoutTask;

    public ConversationService(CommuPlugin plugin) { this.plugin = plugin; }

    public void start() {
        if (timeoutTask != null) timeoutTask.cancel();
        timeoutTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickTimeouts, 20L, 20L);
    }

    @EventHandler
    public void onRightClick(NPCRightClickEvent event) {
        NPC npc = event.getNPC();
        if (!npc.hasTrait(CommuTrait.class)) return;
        Player player = event.getClicker();
        CommuTrait trait = npc.getOrAddTrait(CommuTrait.class);
        if (trait.getKey() == null || trait.getKey().isBlank()) {
            player.sendMessage(Msg.legacyError("This NPC has CommuTrait but no key set."));
            return;
        }
        plugin.resolver().resolve(player, trait.getKey()).ifPresentOrElse(
                resolved -> open(player, npc.getId(), npc.getName(), resolved),
                () -> player.sendMessage(Msg.legacyError("No dialogue resolved for npc key '" + trait.getKey() + "'."))
        );
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) { close(event.getPlayer().getUniqueId(), false); }

    public void open(Player player, int npcId, String npcName, ResolvedDialogue resolved) {
        close(player.getUniqueId(), false);
        ConversationSession session = new ConversationSession(player.getUniqueId(), npcId, npcName, resolved,
                System.currentTimeMillis() + plugin.getConfig().getLong("conversation.session-expire-seconds", 45L) * 1000L,
                plugin.getConfig().getDouble("conversation.interrupt-distance", 8.0));
        open.put(player.getUniqueId(), session);
        playNextLine(player, session, 0);
        plugin.denizenBridge().fireCustomEvent("page_open", player, resolved.npcKey(), resolved.pageId());
    }

    private void playNextLine(Player player, ConversationSession session, int index) {
        if (!session.active) return;
        if (index >= session.resolved.lines().size()) {
            long endDelay = Math.max(1L, session.resolved.endDelayTicks());
            session.playTask = Bukkit.getScheduler().runTaskLater(plugin, () -> showOptions(player, session), endDelay);
            return;
        }
        DialogueLine line = session.resolved.lines().get(index);
        player.sendMessage(renderLine(session, line.text()));
        int delay = line.delayTicks() != null ? line.delayTicks() : session.resolved.defaultLineDelayTicks();
        session.playTask = Bukkit.getScheduler().runTaskLater(plugin, () -> playNextLine(player, session, index + 1), Math.max(1L, delay));
    }

    private Component renderLine(ConversationSession session, String text) {
        String prefix = resolvePrefix(session);
        String prefixComp = plugin.styleRegistry().prefixFormat();
        return Msg.mm(plugin.styleRegistry().lineFormat(), Map.of(
                "prefix", prefix,
                "prefix_component", componentString(prefixComp, Map.of("prefix", prefix)),
                "text", text,
                "npc_name", session.npcName,
                "commu_key", session.resolved.npcKey()
        ));
    }

    private String componentString(String template, Map<String, String> vars) {
        // fallback: insert formatted text directly into another minimessage template
        String out = template;
        for (Map.Entry<String, String> e : vars.entrySet()) out = out.replace("{" + e.getKey() + "}", e.getValue());
        return out;
    }

    private String resolvePrefix(ConversationSession session) {
        String raw = session.resolved.resolvedPrefix();
        if (raw == null || raw.isBlank()) raw = plugin.styleRegistry().unknownPrefix();
        return raw.replace("{npc_name}", session.npcName)
                .replace("{commu_key}", session.resolved.npcKey())
                .replace("{resolved_name}", raw)
                .replace("{unknown}", plugin.styleRegistry().unknownPrefix());
    }

    private void showOptions(Player player, ConversationSession session) {
        if (!session.active) return;
        session.optionsAvailable = true;
        session.optionsExpireAt = System.currentTimeMillis() + plugin.getConfig().getLong("conversation.option-expire-seconds", 20L) * 1000L;
        int i = 1;
        for (ResolvedOption option : session.resolved.options()) {
            String style = plugin.styleRegistry().optionStyle(option.style());
            String hover = option.hover() != null ? option.hover() : plugin.styleRegistry().hoverStyle(option.style());
            Component line = Msg.mm(style, Map.of("index", String.valueOf(i), "text", option.text(), "npc_name", session.npcName, "prefix", resolvePrefix(session)));
            if (hover != null && !hover.isBlank()) {
                line = line.hoverEvent(HoverEvent.showText(Msg.mm(hover, Map.of("index", String.valueOf(i), "text", option.text()))));
            }
            if (option.available()) {
                line = line.clickEvent(ClickEvent.runCommand("/commu choose " + i));
            }
            player.sendMessage(line);
            i++;
        }
        if (plugin.styleRegistry().showClickHint() && !plugin.styleRegistry().clickHint().isBlank()) {
            player.sendMessage(Msg.mm(plugin.styleRegistry().systemInfoFormat(), Map.of("prefix", plugin.styleRegistry().systemPrefix(), "text", plugin.styleRegistry().clickHint())));
        }
    }

    public boolean choose(Player player, int index) {
        ConversationSession session = open.get(player.getUniqueId());
        if (session == null || !session.active || !session.optionsAvailable) return false;
        if (System.currentTimeMillis() > session.optionsExpireAt) {
            Msg.error(player, plugin.styleRegistry(), "这些选项已经失效。");
            close(player.getUniqueId(), false);
            return false;
        }
        List<ResolvedOption> options = session.resolved.options();
        if (index < 1 || index > options.size()) return false;
        ResolvedOption option = options.get(index - 1);
        if (!option.available()) {
            Msg.error(player, plugin.styleRegistry(), "这个选项当前无法选择。");
            return false;
        }
        execute(player, session.npcId, session.resolved.npcKey(), session.resolved.pageId(), option.actions());
        return true;
    }

    private void execute(Player player, int npcId, String npcKey, String pageId, List<ActionDef> actions) {
        for (ActionDef action : actions) {
            String type = action.type().toLowerCase();
            switch (type) {
                case "goto-page" -> {
                    String targetPage = action.params().get("page");
                    NPC npc = CitizensAPI.getNPCRegistry().getById(npcId);
                    String npcName = npc != null ? npc.getName() : npcKey;
                    if (targetPage == null || targetPage.isBlank()) {
                        plugin.resolver().resolve(player, npcKey).ifPresent(r -> open(player, npcId, npcName, r));
                    } else {
                        plugin.resolver().resolveSpecific(player, npcKey, targetPage).ifPresentOrElse(
                                r -> open(player, npcId, npcName, r),
                                () -> Msg.error(player, plugin.styleRegistry(), "页面不存在: " + targetPage)
                        );
                    }
                }
                case "start-quest" -> {
                    String questId = action.params().get("quest");
                    plugin.questRegistry().quest(questId).ifPresent(quest -> plugin.playerQuestStateService().startQuest(player.getUniqueId(), questId, quest.startStage()));
                    Msg.quest(player, plugin.styleRegistry(), "已接取：" + questId);
                }
                case "goto-stage" -> {
                    String questId = action.params().get("quest");
                    String stageId = action.params().get("stage");
                    plugin.playerQuestStateService().setStage(player.getUniqueId(), questId, stageId);
                    Msg.quest(player, plugin.styleRegistry(), "目标更新：" + questId + " -> " + stageId);
                }
                case "complete-quest" -> {
                    String questId = action.params().get("quest");
                    plugin.playerQuestStateService().completeQuest(player.getUniqueId(), questId);
                    Msg.quest(player, plugin.styleRegistry(), "已完成：" + questId);
                }
                case "variable_set" -> plugin.variableService().set(player.getUniqueId(), action.params().getOrDefault("npc", npcKey), action.params().get("quest"), action.params().get("variable"), action.params().getOrDefault("value", "0"));
                case "variable_add" -> plugin.variableService().add(player.getUniqueId(), action.params().getOrDefault("npc", npcKey), action.params().get("quest"), action.params().get("variable"), action.params().getOrDefault("value", "0"));
                case "sentinel-add-target" -> {
                    NPC npc = CitizensAPI.getNPCRegistry().getById(npcId);
                    if (npc != null) {
                        String target = action.params().getOrDefault("value", "player:" + player.getName());
                        plugin.sentinelHook().addTarget(npc, target);
                    }
                }
                case "denizen_event" -> plugin.denizenBridge().fireCustomEvent(action.params().getOrDefault("id", "action"), player, npcKey, pageId);
                case "denizen_command" -> plugin.denizenBridge().runScriptCommand(action.params().getOrDefault("command", ""), player, npcKey, pageId);
                case "close" -> close(player.getUniqueId(), false);
                default -> Msg.error(player, plugin.styleRegistry(), "未知动作: " + action.type());
            }
        }
    }

    private void tickTimeouts() {
        long now = System.currentTimeMillis();
        for (ConversationSession session : List.copyOf(open.values())) {
            Player player = Bukkit.getPlayer(session.playerId);
            if (player == null) { close(session.playerId, false); continue; }
            if (now > session.sessionExpireAt) { Msg.error(player, plugin.styleRegistry(), "对话已超时。"); close(session.playerId, false); continue; }
            NPC npc = CitizensAPI.getNPCRegistry().getById(session.npcId);
            if (npc != null && npc.getEntity() != null) {
                Location a = npc.getEntity().getLocation();
                Location b = player.getLocation();
                if (!a.getWorld().equals(b.getWorld()) || a.distanceSquared(b) > (session.interruptDistance * session.interruptDistance)) {
                    Msg.error(player, plugin.styleRegistry(), "对话已中断。");
                    close(session.playerId, false);
                    continue;
                }
            }
            if (session.optionsAvailable && now > session.optionsExpireAt) {
                Msg.error(player, plugin.styleRegistry(), "这些选项已经失效。");
                close(session.playerId, false);
            }
        }
    }

    private void close(UUID playerId, boolean silent) {
        ConversationSession session = open.remove(playerId);
        if (session == null) return;
        session.active = false;
        if (session.playTask != null) session.playTask.cancel();
        if (!silent) {
            Player player = Bukkit.getPlayer(playerId);
            if (player != null) plugin.denizenBridge().fireCustomEvent("page_close", player, session.resolved.npcKey(), session.resolved.pageId());
        }
    }

    private static final class ConversationSession {
        private final UUID playerId;
        private final int npcId;
        private final String npcName;
        private final ResolvedDialogue resolved;
        private final long sessionExpireAt;
        private final double interruptDistance;
        private boolean active = true;
        private boolean optionsAvailable = false;
        private long optionsExpireAt = 0L;
        private BukkitTask playTask;

        private ConversationSession(UUID playerId, int npcId, String npcName, ResolvedDialogue resolved, long sessionExpireAt, double interruptDistance) {
            this.playerId = playerId;
            this.npcId = npcId;
            this.npcName = npcName;
            this.resolved = resolved;
            this.sessionExpireAt = sessionExpireAt;
            this.interruptDistance = interruptDistance;
        }
    }
}
