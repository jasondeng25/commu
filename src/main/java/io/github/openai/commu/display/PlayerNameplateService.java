package io.github.openai.commu.display;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.wrappers.WrappedChatComponent;
import com.comphenix.protocol.wrappers.WrappedDataValue;
import com.comphenix.protocol.wrappers.WrappedDataWatcher;
import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.CommuNpcBinding;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.npc.NPC;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public final class PlayerNameplateService implements Listener {
    private static final String TEAM_NAME = "commu_hidden_np";
    private final CommuPlugin plugin;
    private final DisplayResolver displayResolver;
    private final AtomicInteger nextEntityId = new AtomicInteger(2_100_000_000);
    private final Map<UUID, Map<Integer, VisualState>> active = new HashMap<>();
    private BukkitTask task;

    public PlayerNameplateService(CommuPlugin plugin) {
        this.plugin = plugin;
        this.displayResolver = new DisplayResolver(plugin);
    }

    public void start() {
        if (!enabled()) return;
        ensureHiddenTeam();
        long period = Math.max(5L, plugin.getConfig().getLong("nameplates.tick-interval", 20L));
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, period, period);
    }

    public void stop() {
        if (task != null) task.cancel();
        for (Player player : Bukkit.getOnlinePlayers()) {
            clearFor(player);
        }
    }

    public void refresh(Player player) {
        if (!enabled() || player == null || !player.isOnline()) return;
        renderFor(player);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        clearFor(event.getPlayer());
    }

    private boolean enabled() {
        return plugin.getConfig().getBoolean("nameplates.enabled", true)
                && plugin.getConfig().getBoolean("nameplates.dynamic-per-player", true)
                && plugin.protocolLibHook() != null
                && plugin.protocolLibHook().available();
    }

    private void tick() {
        ensureHiddenTeam();
        for (Player player : Bukkit.getOnlinePlayers()) {
            renderFor(player);
        }
    }

    private void renderFor(Player player) {
        double viewDistance = plugin.getConfig().getDouble("nameplates.view-distance", 24.0D);
        double maxDistSq = viewDistance * viewDistance;
        Map<Integer, VisualState> states = active.computeIfAbsent(player.getUniqueId(), ignored -> new HashMap<>());
        for (CommuNpcBinding binding : plugin.npcRegistry().all()) {
            if (!binding.dynamicNameplate()) continue;
            NPC npc = CitizensAPI.getNPCRegistry().getById(binding.citizensId());
            if (npc == null || npc.getEntity() == null || !npc.isSpawned()) {
                destroy(player, states.remove(binding.citizensId()));
                continue;
            }
            Location npcLoc = npc.getEntity().getLocation().clone().add(0.0, npc.getEntity().getHeight() + plugin.getConfig().getDouble("nameplates.y-offset", 0.45D), 0.0);
            if (!player.getWorld().equals(npcLoc.getWorld()) || player.getLocation().distanceSquared(npcLoc) > maxDistSq) {
                destroy(player, states.remove(binding.citizensId()));
                continue;
            }
            String text = displayResolver.resolveOverheadName(player, binding);
            VisualState state = states.get(binding.citizensId());
            if (state == null) {
                state = new VisualState(nextEntityId.incrementAndGet(), UUID.randomUUID(), text, npcLoc);
                states.put(binding.citizensId(), state);
                spawn(player, state);
                continue;
            }
            boolean moved = state.location.distanceSquared(npcLoc) > 0.01D;
            boolean textChanged = !state.text.equals(text);
            if (moved) {
                state.location = npcLoc;
                teleport(player, state);
            }
            if (textChanged) {
                state.text = text;
                metadata(player, state);
            }
        }
    }

    private void clearFor(Player player) {
        Map<Integer, VisualState> states = active.remove(player.getUniqueId());
        if (states == null) return;
        for (VisualState state : states.values()) destroy(player, state);
    }

    private void ensureHiddenTeam() {
        Scoreboard board = Bukkit.getScoreboardManager() != null ? Bukkit.getScoreboardManager().getMainScoreboard() : null;
        if (board == null) return;
        Team team = board.getTeam(TEAM_NAME);
        if (team == null) team = board.registerNewTeam(TEAM_NAME);
        team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.NEVER);
        for (CommuNpcBinding binding : plugin.npcRegistry().all()) {
            if (!binding.dynamicNameplate()) continue;
            NPC npc = CitizensAPI.getNPCRegistry().getById(binding.citizensId());
            if (npc != null) team.addEntry(npc.getName());
        }
    }

    private void spawn(Player player, VisualState state) {
        try {
            PacketContainer spawn = plugin.protocolLibHook().manager().createPacket(PacketType.Play.Server.SPAWN_ENTITY);
            spawn.getIntegers().write(0, state.entityId);
            spawn.getUUIDs().write(0, state.uuid);
            spawn.getEntityTypeModifier().write(0, EntityType.ARMOR_STAND);
            spawn.getDoubles().write(0, state.location.getX());
            spawn.getDoubles().write(1, state.location.getY());
            spawn.getDoubles().write(2, state.location.getZ());
            plugin.protocolLibHook().manager().sendServerPacket(player, spawn);
            metadata(player, state);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to spawn protocol nameplate: " + e.getMessage());
        }
    }

    private void metadata(Player player, VisualState state) {
        try {
            PacketContainer meta = plugin.protocolLibHook().manager().createPacket(PacketType.Play.Server.ENTITY_METADATA);
            meta.getIntegers().write(0, state.entityId);
            meta.getDataValueCollectionModifier().write(0, createMetadata(state.text));
            plugin.protocolLibHook().manager().sendServerPacket(player, meta);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to update protocol nameplate metadata: " + e.getMessage());
        }
    }

    private List<WrappedDataValue> createMetadata(String text) {
        WrappedDataWatcher.Serializer byteSerializer = WrappedDataWatcher.Registry.get(Byte.class);
        WrappedDataWatcher.Serializer boolSerializer = WrappedDataWatcher.Registry.get(Boolean.class);
        WrappedDataWatcher.Serializer chatSerializer = WrappedDataWatcher.Registry.getChatComponentSerializer(true);

        List<WrappedDataValue> values = new ArrayList<>();
        values.add(new WrappedDataValue(0, byteSerializer, (byte) 0x20));
        values.add(new WrappedDataValue(2, chatSerializer, WrappedChatComponent.fromText(text).getHandle()));
        values.add(new WrappedDataValue(3, boolSerializer, true));
        values.add(new WrappedDataValue(5, boolSerializer, true));
        values.add(new WrappedDataValue(15, byteSerializer, (byte) 0x11));
        return values;
    }

    private void teleport(Player player, VisualState state) {
        try {
            PacketContainer tp = plugin.protocolLibHook().manager().createPacket(PacketType.Play.Server.ENTITY_TELEPORT);
            tp.getIntegers().write(0, state.entityId);
            tp.getDoubles().write(0, state.location.getX());
            tp.getDoubles().write(1, state.location.getY());
            tp.getDoubles().write(2, state.location.getZ());
            plugin.protocolLibHook().manager().sendServerPacket(player, tp);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to teleport protocol nameplate: " + e.getMessage());
        }
    }

    private void destroy(Player player, VisualState state) {
        if (state == null) return;
        try {
            PacketContainer destroy = plugin.protocolLibHook().manager().createPacket(PacketType.Play.Server.ENTITY_DESTROY);
            destroy.getIntLists().write(0, List.of(state.entityId));
            plugin.protocolLibHook().manager().sendServerPacket(player, destroy);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to destroy protocol nameplate: " + e.getMessage());
        }
    }

    private static final class VisualState {
        private final int entityId;
        private final UUID uuid;
        private String text;
        private Location location;

        private VisualState(int entityId, UUID uuid, String text, Location location) {
            this.entityId = entityId;
            this.uuid = uuid;
            this.text = text;
            this.location = location;
        }
    }
}
