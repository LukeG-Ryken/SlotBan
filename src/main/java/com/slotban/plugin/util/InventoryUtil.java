package com.slotban.plugin.util;

import com.slotban.plugin.data.PlayerData;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public class InventoryUtil {

    private static NamespacedKey PANE_KEY;

    public static void init(JavaPlugin plugin) {
        PANE_KEY = new NamespacedKey(plugin, "locked_slot_pane");
    }

    public static ItemStack redPane(int slot) {
        ItemStack item = new ItemStack(Material.RED_STAINED_GLASS_PANE);
        ItemMeta m = item.getItemMeta();
        String label = slot == 40 ? "Offhand" : "Slot " + slot;
        m.setDisplayName(ChatColor.RED + "✗ " + label + " — LOCKED");
        m.setLore(List.of(
                ChatColor.GRAY + "This slot is locked.",
                ChatColor.GRAY + "Use a " + ChatColor.YELLOW + "Slot Token" + ChatColor.GRAY + " to unlock it."
        ));
        m.getPersistentDataContainer().set(PANE_KEY, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(m);
        return item;
    }

    public static boolean isRedPane(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(PANE_KEY, PersistentDataType.BYTE);
    }

    /**
     * Syncs the player's live inventory to match their locked slots.
     * Places red panes in locked slots, removes them from unlocked slots.
     * Any real item found in a locked slot is dropped at the player's feet.
     */
    public static void syncInventory(Player player, PlayerData data) {
        var inv = player.getInventory();

        for (int slot = 0; slot <= 35; slot++) {
            ItemStack current = inv.getItem(slot);
            if (data.isLocked(slot)) {
                if (isRedPane(current)) continue; // already correct
                if (current != null && current.getType() != Material.AIR) {
                    player.getWorld().dropItemNaturally(player.getLocation(), current);
                }
                inv.setItem(slot, redPane(slot));
            } else {
                if (isRedPane(current)) {
                    inv.setItem(slot, null);
                }
            }
        }

        // Offhand (slot 40)
        ItemStack offhand = inv.getItemInOffHand();
        if (data.isLocked(40)) {
            if (!isRedPane(offhand)) {
                if (offhand.getType() != Material.AIR) {
                    player.getWorld().dropItemNaturally(player.getLocation(), offhand);
                }
                inv.setItemInOffHand(redPane(40));
            }
        } else {
            if (isRedPane(offhand)) {
                inv.setItemInOffHand(null);
            }
        }

        player.updateInventory();
    }

    /**
     * Restores a single slot's red pane if it was removed.
     * Used after click events that bypass protection (e.g. cursor swap).
     */
    public static void restoreSlot(Player player, PlayerData data, int slot) {
        var inv = player.getInventory();
        if (!data.isLocked(slot)) return;

        if (slot == 40) {
            ItemStack offhand = inv.getItemInOffHand();
            if (!isRedPane(offhand)) {
                if (offhand.getType() != Material.AIR) {
                    player.getWorld().dropItemNaturally(player.getLocation(), offhand);
                }
                inv.setItemInOffHand(redPane(40));
                player.updateInventory();
            }
        } else {
            ItemStack current = inv.getItem(slot);
            if (!isRedPane(current)) {
                if (current != null && current.getType() != Material.AIR) {
                    player.getWorld().dropItemNaturally(player.getLocation(), current);
                }
                inv.setItem(slot, redPane(slot));
                player.updateInventory();
            }
        }
    }
}