package com.slotban.plugin.gui;

import com.slotban.plugin.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

/**
 * GUI shown when a player right-clicks a Slot Token.
 * Shows all currently LOCKED slots as clickable red panes.
 * Clicking one unlocks it and consumes the token.
 *
 * Same layout as DeathSlotGUI but inverted purpose.
 */
public class TokenUnlockGUI {

    public static final String TITLE = ChatColor.DARK_GREEN + "" + ChatColor.BOLD + "Choose a Slot to Unlock";

    private static final Set<UUID> pending = new HashSet<>();

    public static void open(Player player, PlayerData data) {
        Inventory gui = Bukkit.createInventory(null, 54, TITLE);

        for (int slot = 0; slot <= 35; slot++) {
            gui.setItem(slot, slotPane(slot, data));
        }

        // Offhand at GUI 36
        gui.setItem(36, slotPane(40, data));

        // Armor 37-40 always protected
        String[] armorNames = {"Boots (36)", "Leggings (37)", "Chestplate (38)", "Helmet (39)"};
        for (int i = 0; i < 4; i++) {
            gui.setItem(37 + i, bluePane(ChatColor.BLUE + armorNames[i] + " — Protected"));
        }

        for (int i = 41; i <= 44; i++) gui.setItem(i, filler());
        for (int i = 45; i <= 53; i++) gui.setItem(i, filler());
        gui.setItem(49, infoItem(ChatColor.YELLOW + "Click a " + ChatColor.RED + "red slot" + ChatColor.YELLOW + " to unlock it."));

        pending.add(player.getUniqueId());
        player.openInventory(gui);
    }

    private static ItemStack slotPane(int invSlot, PlayerData data) {
        boolean locked = data.isLocked(invSlot);
        String label = invSlot == 40 ? "Offhand" : "Slot " + invSlot;

        if (locked) {
            ItemStack p = new ItemStack(Material.RED_STAINED_GLASS_PANE);
            ItemMeta m = p.getItemMeta();
            m.setDisplayName(ChatColor.RED + "✗ " + label + " — Locked");
            m.setLore(List.of(ChatColor.GREEN + "Click to unlock this slot!"));
            p.setItemMeta(m);
            return p;
        } else {
            return grayPane(ChatColor.GRAY + label + " — Already Open");
        }
    }

    private static ItemStack grayPane(String name) {
        ItemStack p = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta m = p.getItemMeta();
        m.setDisplayName(name);
        p.setItemMeta(m);
        return p;
    }

    private static ItemStack bluePane(String name) {
        ItemStack p = new ItemStack(Material.BLUE_STAINED_GLASS_PANE);
        ItemMeta m = p.getItemMeta();
        m.setDisplayName(name);
        p.setItemMeta(m);
        return p;
    }

    private static ItemStack filler() {
        ItemStack p = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta m = p.getItemMeta();
        m.setDisplayName(" ");
        p.setItemMeta(m);
        return p;
    }

    private static ItemStack infoItem(String name) {
        ItemStack i = new ItemStack(Material.PAPER);
        ItemMeta m = i.getItemMeta();
        m.setDisplayName(name);
        i.setItemMeta(m);
        return i;
    }

    public static int guiToInv(int guiSlot) {
        if (guiSlot <= 35) return guiSlot;
        if (guiSlot == 36) return 40;
        return -1;
    }

    public static boolean isPending(UUID uuid)  { return pending.contains(uuid); }
    public static void clearPending(UUID uuid)  { pending.remove(uuid); }
}
