package io.github.openai.commu.debug;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.CommuNpcBinding;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.event.CitizensEnableEvent;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.trait.Trait;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scheduler.BukkitTask;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CitizensIdentityProbeService implements Listener {
    private final CommuPlugin plugin;
    private BukkitTask delayedStartupProbe;

    public CitizensIdentityProbeService(CommuPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        scheduleProbe("plugin-start", 60L);
    }

    public void stop() {
        if (delayedStartupProbe != null) delayedStartupProbe.cancel();
    }

    @EventHandler
    public void onCitizensEnable(CitizensEnableEvent event) {
        scheduleProbe("citizens-enable", 40L);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!plugin.getConfig().getBoolean("debug.citizens-identity-probe", true)) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> probeAll("player-join:" + event.getPlayer().getName()), 40L);
    }

    private void scheduleProbe(String reason, long delay) {
        if (!plugin.getConfig().getBoolean("debug.citizens-identity-probe", true)) return;
        if (delayedStartupProbe != null) delayedStartupProbe.cancel();
        delayedStartupProbe = Bukkit.getScheduler().runTaskLater(plugin, () -> probeAll(reason), delay);
    }

    public void probeAll(String reason) {
        if (!plugin.getConfig().getBoolean("debug.citizens-identity-probe", true)) return;
        plugin.getLogger().info("[CitizensProbe] begin reason=" + reason + " dynamicNpcCount=" + plugin.npcRegistry().all().size());
        for (CommuNpcBinding binding : plugin.npcRegistry().all()) {
            if (!binding.dynamicNameplate()) continue;
            NPC npc = CitizensAPI.getNPCRegistry().getById(binding.citizensId());
            if (npc == null) {
                plugin.getLogger().info("[CitizensProbe] key=" + binding.key() + " citizensId=" + binding.citizensId() + " status=npc-null");
                continue;
            }
            probeNpc(reason, binding, npc);
        }
    }

    private void probeNpc(String reason, CommuNpcBinding binding, NPC npc) {
        Entity entity = npc.getEntity();
        Map<String, String> out = new LinkedHashMap<>();
        out.put("reason", reason);
        out.put("key", binding.key());
        out.put("citizensId", String.valueOf(binding.citizensId()));
        out.put("npcName", safe(npc.getName()));
        out.put("spawned", String.valueOf(npc.isSpawned()));
        out.put("entityType", entity != null ? entity.getType().name() : "null");
        out.put("entityName", entity != null ? safe(entity.getName()) : "null");
        out.put("entityUuid", entity != null ? String.valueOf(entity.getUniqueId()) : "null");
        if (entity instanceof Player player) {
            out.put("bukkitPlayerName", safe(player.getName()));
            out.put("bukkitPlayerListName", safe(player.getPlayerListName()));
        }
        out.put("traitClasses", joinTraits(npc));
        Object skinTrait = getTraitByClassName(npc, "net.citizensnpcs.trait.SkinTrait");
        out.put("skinTraitClass", skinTrait != null ? skinTrait.getClass().getName() : "null");
        out.put("skinName", invokeString(skinTrait, "getSkinName"));
        out.put("skinTexture", crop(invokeString(skinTrait, "getTexture"), 48));
        out.put("skinSignature", crop(invokeString(skinTrait, "getSignature"), 48));
        out.put("data.skinName", dataGet(npc, "skinName"));
        out.put("data.cached-skin-uuid-name", dataGet(npc, "cached-skin-uuid-name"));
        out.put("data.cached-skin-uuid", dataGet(npc, "cached-skin-uuid"));
        out.put("data.player-skin-name", dataGet(npc, "player-skin-name"));
        out.put("data.removefromtablist", dataGet(npc, "removefromtablist"));
        Object gameProfile = entity != null ? invoke(entity, "gameProfile") : null;
        out.put("gameProfileClass", gameProfile != null ? gameProfile.getClass().getName() : "null");
        out.put("gameProfileName", firstNonNull(invokeString(gameProfile, "getName"), invokeString(gameProfile, "getProfileName")));
        out.put("gameProfileUuid", firstNonNull(invokeString(gameProfile, "getUUID"), invokeString(gameProfile, "getId")));
        out.put("profileProperties", crop(String.valueOf(invoke(gameProfile, "getProperties")), 72));
        plugin.getLogger().info("[CitizensProbe] " + format(out));
    }

    private String joinTraits(NPC npc) {
        List<String> names = new ArrayList<>();
        for (Trait trait : npc.getTraits()) {
            names.add(trait.getClass().getSimpleName());
        }
        return names.toString();
    }

    private Object getTraitByClassName(NPC npc, String className) {
        for (Trait trait : npc.getTraits()) {
            if (trait.getClass().getName().equals(className)) return trait;
        }
        return null;
    }

    private String dataGet(NPC npc, String key) {
        try {
            Object data = npc.data();
            if (data == null) return "null";
            Method get = data.getClass().getMethod("get", String.class);
            Object value = get.invoke(data, key);
            return value == null ? "null" : crop(String.valueOf(value), 72);
        } catch (Exception e) {
            return "<err:" + e.getClass().getSimpleName() + ">";
        }
    }

    private Object invoke(Object target, String method) {
        if (target == null) return null;
        try {
            Method m = target.getClass().getMethod(method);
            return m.invoke(target);
        } catch (Exception e) {
            return null;
        }
    }

    private String invokeString(Object target, String method) {
        Object value = invoke(target, method);
        return value == null ? "null" : crop(String.valueOf(value), 72);
    }

    private String format(Map<String, String> map) {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, String> e : map.entrySet()) {
            if (!first) sb.append(' ');
            first = false;
            sb.append(e.getKey()).append("='").append(e.getValue()).append("'");
        }
        return sb.toString();
    }

    private String crop(String value, int max) {
        if (value == null) return "null";
        return value.length() <= max ? value : value.substring(0, max) + "...";
    }

    private String safe(String s) {
        return s == null ? "null" : s.replace('\n', ' ').replace('\r', ' ');
    }

    private String firstNonNull(String a, String b) {
        return (a != null && !a.equals("null")) ? a : b;
    }
}
