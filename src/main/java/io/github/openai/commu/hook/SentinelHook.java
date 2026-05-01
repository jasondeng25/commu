package io.github.openai.commu.hook;

import io.github.openai.commu.CommuPlugin;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.trait.Trait;
import org.bukkit.Bukkit;

import java.lang.reflect.Method;

public final class SentinelHook {
    private final CommuPlugin plugin;
    private Class<? extends Trait> sentinelTraitClass;

    public SentinelHook(CommuPlugin plugin) {
        this.plugin = plugin;
        tryLoad();
    }

    @SuppressWarnings("unchecked")
    public void tryLoad() {
        if (Bukkit.getPluginManager().getPlugin("Sentinel") == null) {
            sentinelTraitClass = null;
            return;
        }
        try {
            Class<?> raw = Class.forName("org.mcmonkey.sentinel.SentinelTrait");
            if (!Trait.class.isAssignableFrom(raw)) {
                plugin.getLogger().warning("Sentinel trait class does not extend Trait: " + raw.getName());
                sentinelTraitClass = null;
                return;
            }
            sentinelTraitClass = (Class<? extends Trait>) raw;
            plugin.getLogger().info("Sentinel hook active.");
        } catch (ClassNotFoundException e) {
            sentinelTraitClass = null;
        }
    }

    public boolean available() { return sentinelTraitClass != null; }

    public boolean ensureTrait(NPC npc) {
        if (!available()) return false;
        if (!npc.hasTrait(sentinelTraitClass)) {
            npc.addTrait(sentinelTraitClass);
        }
        return true;
    }

    public boolean addTarget(NPC npc, String target) { return invokeString(npc, "addTarget", target); }
    public boolean removeTarget(NPC npc, String target) { return invokeString(npc, "removeTarget", target); }
    public boolean addIgnore(NPC npc, String value) { return invokeString(npc, "addIgnore", value); }
    public boolean removeIgnore(NPC npc, String value) { return invokeString(npc, "removeIgnore", value); }
    public boolean forgive(NPC npc) { return invokeNoArgs(npc, "forgiveTargets"); }

    private boolean invokeString(NPC npc, String methodName, String value) {
        if (!ensureTrait(npc)) return false;
        try {
            Trait trait = npc.getTrait(sentinelTraitClass);
            Method method = sentinelTraitClass.getMethod(methodName, String.class);
            method.invoke(trait, value);
            return true;
        } catch (Exception e) {
            plugin.getLogger().warning("Sentinel call failed: " + methodName + " -> " + e.getMessage());
            return false;
        }
    }

    private boolean invokeNoArgs(NPC npc, String methodName) {
        if (!ensureTrait(npc)) return false;
        try {
            Trait trait = npc.getTrait(sentinelTraitClass);
            Method method = sentinelTraitClass.getMethod(methodName);
            method.invoke(trait);
            return true;
        } catch (Exception e) {
            plugin.getLogger().warning("Sentinel call failed: " + methodName + " -> " + e.getMessage());
            return false;
        }
    }
}
