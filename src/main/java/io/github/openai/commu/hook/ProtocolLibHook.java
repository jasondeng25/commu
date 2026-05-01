package io.github.openai.commu.hook;

import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import io.github.openai.commu.CommuPlugin;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

public final class ProtocolLibHook {
    private final CommuPlugin plugin;
    private ProtocolManager manager;

    public ProtocolLibHook(CommuPlugin plugin) {
        this.plugin = plugin;
        tryLoad();
    }

    public void tryLoad() {
        if (!plugin.getConfig().getBoolean("hooks.protocollib.enabled", true)) {
            manager = null;
            return;
        }
        Plugin protocolLib = Bukkit.getPluginManager().getPlugin("ProtocolLib");
        if (protocolLib == null || !protocolLib.isEnabled()) {
            manager = null;
            return;
        }
        try {
            manager = ProtocolLibrary.getProtocolManager();
            plugin.getLogger().info("ProtocolLib hook active.");
        } catch (Throwable t) {
            manager = null;
            plugin.getLogger().warning("ProtocolLib hook failed to initialize: " + t.getMessage());
        }
    }

    public boolean available() {
        return manager != null;
    }

    public ProtocolManager manager() {
        return manager;
    }
}
