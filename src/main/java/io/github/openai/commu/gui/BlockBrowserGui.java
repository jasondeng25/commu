package io.github.openai.commu.gui;

import io.github.openai.commu.CommuPlugin;
import io.github.openai.commu.model.ActionPresetDef;
import io.github.openai.commu.model.ConditionPresetDef;
import io.github.openai.commu.util.Msg;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class BlockBrowserGui implements Listener {
    private static final String ROOT_TITLE = "Commu Blocks";
    private static final String CONDITIONS_TITLE = "Commu Conditions";
    private static final String ACTIONS_TITLE = "Commu Actions";
    private static final String STYLES_TITLE = "Commu Styles";

    private final CommuPlugin plugin;

    public BlockBrowserGui(CommuPlugin plugin) {
        this.plugin = plugin;
    }

    public void openRoot(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, ROOT_TITLE);
        inv.setItem(10, item(Material.COMPARATOR, "Condition Blocks", List.of("Browse reusable condition presets", "Grouped by category for future GUI editing")));
        inv.setItem(13, item(Material.BLAZE_POWDER, "Action Blocks", List.of("Browse reusable action presets", "Grouped by category for future GUI editing")));
        inv.setItem(16, item(Material.NAME_TAG, "Style Blocks", List.of("Browse option/chat styles", "Used by clickable dialogue output")));
        player.openInventory(inv);
    }

    public void openConditions(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, CONDITIONS_TITLE);
        int slot = 0;
        for (Map.Entry<String, List<ConditionPresetDef>> entry : plugin.conditionPresetRegistry().byCategory().entrySet()) {
            if (slot >= inv.getSize()) break;
            inv.setItem(slot++, item(Material.BOOK, "# " + entry.getKey(), List.of("Category header")));
            for (ConditionPresetDef def : entry.getValue()) {
                if (slot >= inv.getSize()) break;
                List<String> lore = new ArrayList<>();
                lore.add(def.description().isBlank() ? "No description" : def.description());
                lore.add("id: " + def.id());
                lore.add("blocks: " + def.blocks().size());
                inv.setItem(slot++, item(Material.PAPER, def.displayName(), lore));
            }
        }
        player.openInventory(inv);
    }

    public void openActions(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, ACTIONS_TITLE);
        int slot = 0;
        for (Map.Entry<String, List<ActionPresetDef>> entry : plugin.actionPresetRegistry().byCategory().entrySet()) {
            if (slot >= inv.getSize()) break;
            inv.setItem(slot++, item(Material.BOOK, "# " + entry.getKey(), List.of("Category header")));
            for (ActionPresetDef def : entry.getValue()) {
                if (slot >= inv.getSize()) break;
                List<String> lore = new ArrayList<>();
                lore.add(def.description().isBlank() ? "No description" : def.description());
                lore.add("id: " + def.id());
                lore.add("actions: " + def.actions().size());
                inv.setItem(slot++, item(Material.FIREWORK_STAR, def.displayName(), lore));
            }
        }
        player.openInventory(inv);
    }


    public void openStyles(Player player) {
        Inventory inv = Bukkit.createInventory(null, 54, STYLES_TITLE);
        int slot = 0;
        for (Map.Entry<String, String> entry : plugin.styleRegistry().optionStyles().entrySet()) {
            if (slot >= inv.getSize()) break;
            inv.setItem(slot++, item(Material.NAME_TAG, entry.getKey(), List.of(entry.getValue())));
        }
        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();
        if (!ROOT_TITLE.equals(title) && !CONDITIONS_TITLE.equals(title) && !ACTIONS_TITLE.equals(title) && !STYLES_TITLE.equals(title)) return;
        event.setCancelled(true);
        if (ROOT_TITLE.equals(title)) {
            if (event.getRawSlot() == 10) {
                openConditions(player);
            } else if (event.getRawSlot() == 13) {
                openActions(player);
            } else if (event.getRawSlot() == 16) {
                openStyles(player);
            }
            return;
        }
        if (event.getCurrentItem() != null && event.getCurrentItem().getType() != Material.AIR) {
            ItemMeta meta = event.getCurrentItem().getItemMeta();
            if (meta != null) player.sendMessage(Msg.legacyInfo("Selected block: " + meta.getDisplayName()));
        }
    }

    private ItemStack item(Material material, String name, List<String> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(name);
            meta.setLore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(meta);
        }
        return item;
    }
}
