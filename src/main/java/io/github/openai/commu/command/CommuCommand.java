package io.github.openai.commu.command;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.AssignmentRef;
import io.github.openai.commu.model.AssignmentType;
import io.github.openai.commu.model.CommuNpcBinding;
import io.github.openai.commu.quest.PlayerQuestStateService;
import io.github.openai.commu.trait.CommuTrait;
import io.github.openai.commu.util.Msg;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public final class CommuCommand implements CommandExecutor, TabCompleter {
    private final CommuPlugin plugin;

    public CommuCommand(CommuPlugin plugin) { this.plugin = plugin; }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        Player player = sender instanceof Player ? (Player) sender : null;
        if (args.length == 0) {
            Msg.info(sender, plugin.styleRegistry(), "/commu attach|key|assign|info|reload|choose|sentinel|var|quest|gui");
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                plugin.reloadCommuData();
                Msg.info(sender, plugin.styleRegistry(), "已重载 Commu 数据。");
                return true;
            }
            case "choose" -> {
                if (player == null) return true;
                if (args.length < 2) {
                    Msg.error(player, plugin.styleRegistry(), "用法: /commu choose <number>");
                    return true;
                }
                boolean ok;
                try { ok = plugin.conversationService().choose(player, Integer.parseInt(args[1])); }
                catch (NumberFormatException ex) { ok = false; }
                if (!ok) Msg.error(player, plugin.styleRegistry(), "当前没有可用选项，或编号无效。");
                return true;
            }
            case "attach" -> {
                if (player == null) return true;
                NPC npc = CitizensAPI.getDefaultNPCSelector().getSelected(player);
                if (npc == null) {
                    Msg.error(player, plugin.styleRegistry(), "请先选中一个 Citizens NPC。");
                    return true;
                }
                npc.addTrait(CommuTrait.class);
                Msg.info(player, plugin.styleRegistry(), "已为 NPC " + npc.getId() + " 挂载 CommuTrait。");
                return true;
            }
            case "key" -> {
                if (player == null) return true;
                if (args.length < 2) {
                    Msg.error(player, plugin.styleRegistry(), "用法: /commu key <npc-key>");
                    return true;
                }
                NPC npc = CitizensAPI.getDefaultNPCSelector().getSelected(player);
                if (npc == null || !npc.hasTrait(CommuTrait.class)) {
                    Msg.error(player, plugin.styleRegistry(), "请先选中一个已挂载 CommuTrait 的 NPC。");
                    return true;
                }
                String key = args[1].toLowerCase(Locale.ROOT);
                npc.getOrAddTrait(CommuTrait.class).setKey(key);
                CommuNpcBinding binding = plugin.npcRegistry().getOrCreate(key);
                binding.citizensId(npc.getId());
                binding.displayName(npc.getName());
                if (binding.defaultPage() == null) binding.defaultPage("generic_unavailable");
                plugin.npcRegistry().save();
                Msg.info(player, plugin.styleRegistry(), "已设置 commu key: " + key);
                return true;
            }
            case "assign" -> {
                if (player == null) return true;
                NPC npc = CitizensAPI.getDefaultNPCSelector().getSelected(player);
                if (npc == null || !npc.hasTrait(CommuTrait.class)) {
                    Msg.error(player, plugin.styleRegistry(), "请先选中一个已挂载 CommuTrait 的 NPC。");
                    return true;
                }
                CommuTrait trait = npc.getOrAddTrait(CommuTrait.class);
                if (trait.getKey() == null || trait.getKey().isBlank()) {
                    Msg.error(player, plugin.styleRegistry(), "请先设置 /commu key。");
                    return true;
                }
                if (args.length < 4 || !args[1].equalsIgnoreCase("add")) {
                    Msg.error(player, plugin.styleRegistry(), "用法: /commu assign add <type> <id> [priority]");
                    return true;
                }
                AssignmentType type;
                try { type = AssignmentType.valueOf(args[2].toUpperCase(Locale.ROOT)); }
                catch (IllegalArgumentException ex) {
                    Msg.error(player, plugin.styleRegistry(), "未知 assignment 类型: " + args[2]);
                    return true;
                }
                String id = args[3];
                int priority = args.length >= 5 ? Integer.parseInt(args[4]) : 0;
                CommuNpcBinding binding = plugin.npcRegistry().getOrCreate(trait.getKey());
                binding.assignments().add(new AssignmentRef(type, id, priority));
                plugin.npcRegistry().save();
                Msg.info(player, plugin.styleRegistry(), "已添加 assignment: " + type + " / " + id);
                return true;
            }
            case "info" -> {
                if (player == null) return true;
                NPC npc = CitizensAPI.getDefaultNPCSelector().getSelected(player);
                if (npc == null || !npc.hasTrait(CommuTrait.class)) {
                    Msg.error(player, plugin.styleRegistry(), "请先选中一个已挂载 CommuTrait 的 NPC。");
                    return true;
                }
                String key = npc.getOrAddTrait(CommuTrait.class).getKey();
                Optional<CommuNpcBinding> binding = plugin.npcRegistry().byKey(key);
                Msg.info(player, plugin.styleRegistry(), "NPC id=" + npc.getId() + " key=" + key);
                binding.ifPresent(b -> {
                    Msg.info(player, plugin.styleRegistry(), "default-page=" + b.defaultPage());
                    for (AssignmentRef ref : b.assignments()) Msg.info(player, plugin.styleRegistry(), " - " + ref.type() + " " + ref.id() + " priority=" + ref.priority());
                });
                return true;
            }
            case "sentinel" -> {
                if (player == null) return true;
                NPC npc = CitizensAPI.getDefaultNPCSelector().getSelected(player);
                if (npc == null) {
                    Msg.error(player, plugin.styleRegistry(), "请先选中一个 Citizens NPC。");
                    return true;
                }
                if (!plugin.sentinelHook().available()) {
                    Msg.error(player, plugin.styleRegistry(), "未检测到 Sentinel。");
                    return true;
                }
                if (args.length < 2) {
                    Msg.error(player, plugin.styleRegistry(), "用法: /commu sentinel ensure|addtarget|removetarget|addignore|removeignore|forgive ...");
                    return true;
                }
                switch (args[1].toLowerCase(Locale.ROOT)) {
                    case "ensure" -> plugin.sentinelHook().ensureTrait(npc);
                    case "addtarget" -> plugin.sentinelHook().addTarget(npc, args[2]);
                    case "removetarget" -> plugin.sentinelHook().removeTarget(npc, args[2]);
                    case "addignore" -> plugin.sentinelHook().addIgnore(npc, args[2]);
                    case "removeignore" -> plugin.sentinelHook().removeIgnore(npc, args[2]);
                    case "forgive" -> plugin.sentinelHook().forgive(npc);
                    default -> { Msg.error(player, plugin.styleRegistry(), "未知 sentinel 子命令。"); return true; }
                }
                Msg.info(player, plugin.styleRegistry(), "已应用 Sentinel 操作。");
                return true;
            }
            case "gui" -> {
                if (player == null) return true;
                if (args.length < 2) {
                    plugin.blockBrowserGui().openRoot(player);
                    return true;
                }
                switch (args[1].toLowerCase(Locale.ROOT)) {
                    case "blocks", "root" -> plugin.blockBrowserGui().openRoot(player);
                    case "conditions" -> plugin.blockBrowserGui().openConditions(player);
                    case "actions" -> plugin.blockBrowserGui().openActions(player);
                    case "styles" -> plugin.blockBrowserGui().openStyles(player);
                    default -> Msg.error(player, plugin.styleRegistry(), "用法: /commu gui [blocks|conditions|actions|styles]");
                }
                return true;
            }
            case "var" -> {
                if (args.length < 4) {
                    Msg.error(sender, plugin.styleRegistry(), "用法: /commu var get|set|add <player> <variable> [value] [npcKey] [questId]");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[2]);
                if (target == null) {
                    Msg.error(sender, plugin.styleRegistry(), "玩家不存在: " + args[2]);
                    return true;
                }
                String variable = args[3];
                switch (args[1].toLowerCase(Locale.ROOT)) {
                    case "get" -> {
                        String npcKey = args.length >= 5 ? args[4] : null;
                        String questId = args.length >= 6 ? args[5] : null;
                        String value = plugin.denizenBridge().readVariable(target, variable, npcKey, questId);
                        Msg.info(sender, plugin.styleRegistry(), variable + " = " + value);
                    }
                    case "set" -> {
                        if (args.length < 5) {
                            Msg.error(sender, plugin.styleRegistry(), "用法: /commu var set <player> <variable> <value> [npcKey] [questId]");
                            return true;
                        }
                        String npcKey = args.length >= 6 ? args[5] : null;
                        String questId = args.length >= 7 ? args[6] : null;
                        plugin.variableService().set(target.getUniqueId(), npcKey, questId, variable, args[4]);
                        Msg.info(sender, plugin.styleRegistry(), "已设置变量 " + variable + " = " + args[4]);
                    }
                    case "add" -> {
                        if (args.length < 5) {
                            Msg.error(sender, plugin.styleRegistry(), "用法: /commu var add <player> <variable> <amount> [npcKey] [questId]");
                            return true;
                        }
                        String npcKey = args.length >= 6 ? args[5] : null;
                        String questId = args.length >= 7 ? args[6] : null;
                        plugin.variableService().add(target.getUniqueId(), npcKey, questId, variable, args[4]);
                        Msg.info(sender, plugin.styleRegistry(), "已累加变量 " + variable + " += " + args[4]);
                    }
                    default -> Msg.error(sender, plugin.styleRegistry(), "未知 var 子命令。");
                }
                return true;
            }
            case "quest" -> {
                return handleQuestCommand(sender, args);
            }
            default -> {
                Msg.error(sender, plugin.styleRegistry(), "未知命令。");
                return true;
            }
        }
    }

    private boolean handleQuestCommand(CommandSender sender, String[] args) {
        if (args.length < 3) {
            Msg.error(sender, plugin.styleRegistry(), "用法: /commu quest info|reset|remove|stage|complete <player> <questId> [stageId]");
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[2]);
        if (target == null) {
            Msg.error(sender, plugin.styleRegistry(), "玩家不存在: " + args[2]);
            return true;
        }
        PlayerQuestStateService svc = plugin.playerQuestStateService();
        UUID uuid = target.getUniqueId();
        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "info" -> {
                String questId = args.length >= 4 ? args[3] : null;
                if (questId == null) {
                    Msg.error(sender, plugin.styleRegistry(), "用法: /commu quest info <player> <questId>");
                    return true;
                }
                String stage = svc.activeStage(uuid, questId).orElse("<none>");
                boolean completed = svc.isCompleted(uuid, questId);
                Msg.info(sender, plugin.styleRegistry(), "任务=" + questId + " stage=" + stage + " completed=" + completed);
                return true;
            }
            case "reset", "remove" -> {
                if (args.length < 4) {
                    Msg.error(sender, plugin.styleRegistry(), "用法: /commu quest " + args[1].toLowerCase(Locale.ROOT) + " <player> <questId>");
                    return true;
                }
                String questId = args[3];
                svc.removeQuest(uuid, questId);
                Msg.info(sender, plugin.styleRegistry(), "已重置任务进度: " + questId);
                return true;
            }
            case "stage" -> {
                if (args.length < 5) {
                    Msg.error(sender, plugin.styleRegistry(), "用法: /commu quest stage <player> <questId> <stageId>");
                    return true;
                }
                String questId = args[3];
                String stageId = args[4];
                svc.setStage(uuid, questId, stageId);
                Msg.info(sender, plugin.styleRegistry(), "已设置任务阶段: " + questId + " -> " + stageId);
                return true;
            }
            case "complete" -> {
                if (args.length < 4) {
                    Msg.error(sender, plugin.styleRegistry(), "用法: /commu quest complete <player> <questId>");
                    return true;
                }
                String questId = args[3];
                svc.completeQuest(uuid, questId);
                Msg.info(sender, plugin.styleRegistry(), "已完成任务: " + questId);
                return true;
            }
            default -> {
                Msg.error(sender, plugin.styleRegistry(), "未知 quest 子命令。");
                return true;
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return filter(args[0], List.of("attach", "key", "assign", "info", "reload", "choose", "sentinel", "var", "quest", "gui"));
        }
        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("quest")) return filter(args[1], List.of("info", "reset", "remove", "stage", "complete"));
            if (args[0].equalsIgnoreCase("key")) return filter(args[1], new ArrayList<>(plugin.npcRegistry().keys()));
            if (args[0].equalsIgnoreCase("assign")) return filter(args[1], List.of("add"));
            if (args[0].equalsIgnoreCase("sentinel")) return filter(args[1], List.of("ensure", "addtarget", "removetarget", "addignore", "removeignore", "forgive"));
            if (args[0].equalsIgnoreCase("gui")) return filter(args[1], List.of("blocks", "root", "conditions", "actions", "styles"));
            if (args[0].equalsIgnoreCase("var")) return filter(args[1], List.of("get", "set", "add"));
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("assign") && args[1].equalsIgnoreCase("add")) {
            return filter(args[2], Arrays.stream(AssignmentType.values()).map(Enum::name).map(String::toLowerCase).toList());
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("quest")) {
            return filterOnlinePlayers(args[2]);
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("quest")) {
            return filter(args[3], new ArrayList<>(plugin.questRegistry().quests().keySet()));
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("var")) {
            return filterOnlinePlayers(args[2]);
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("var")) {
            return filter(args[3], new ArrayList<>(plugin.variableRegistry().variables().keySet()));
        }
        return List.of();
    }

    private List<String> filterOnlinePlayers(String token) {
        return filter(token, Bukkit.getOnlinePlayers().stream().map(Player::getName).toList());
    }

    private List<String> filter(String token, List<String> source) {
        String lower = token == null ? "" : token.toLowerCase(Locale.ROOT);
        return source.stream().filter(s -> s.toLowerCase(Locale.ROOT).startsWith(lower)).sorted().toList();
    }
}
