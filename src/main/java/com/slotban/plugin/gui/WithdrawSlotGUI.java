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
 * GUI for /slots withdraw.
 * Player picks an OPEN slot to lock — they receive a Slot Token in return.
 * Same layout as DeathSlotGUI.
 */
public class WithdrawSlotGUI {

    public static final String TITLE = ChatColor.GOLD + "" + ChatColor.BOLD + "Choose a Slot to Trade";

    private static final Set<UUID> pending = new HashSet<>();

    public static void open(Player player, PlayerData data) {
        Inventory gui = Bukkit.createInventory(null, 54, TITLE);

        for (int slot = 0; slot <= 35; slot++) {
            gui.setItem(slot, slotPane(slot, data));
        }
        gui.setItem(36, slotPane(40, data)); // offhand

        String[] armorNames = {"Boots (36)", "Leggings (37)", "Chestplate (38)", "Helmet (39)"};
        for (int i = 0; i < 4; i++) {
            gui.setItem(37 + i, bluePane(ChatColor.BLUE + armorNames[i] + " — Protected"));
        }
        for (int i = 41; i <= 44; i++) gui.setItem(i, filler());
        for (int i = 45; i <= 53; i++) gui.setItem(i, filler());
        gui.setItem(49, infoItem(
                ChatColor.YELLOW + "Click an " + ChatColor.GREEN + "open slot" + ChatColor.YELLOW + " to lock it and receive a token."
        ));

        pending.add(player.getUniqueId());
        player.openInventory(gui);
    }

    private static ItemStack slotPane(int invSlot, PlayerData data) {
        boolean locked = data.isLocked(invSlot);
        String label = invSlot == 40 ? "Offhand" : "Slot " + invSlot;
        if (locked) {
            return redPane(ChatColor.RED + "✗ " + label + " — Already Locked");
        } else {
            ItemStack p = new ItemStack(Material.LIME_STAINED_GLASS_PANE);
            ItemMeta m = p.getItemMeta();
            m.setDisplayName(ChatColor.GREEN + "✓ " + label + " — Open");
            m.setLore(List.of(ChatColor.YELLOW + "Click to lock and receive a Slot Token!"));
            p.setItemMeta(m);
            return p;
        }
    }

    private static ItemStack redPane(String name) {
        ItemStack p = new ItemStack(Material.RED_STAINED_GLASS_PANE);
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

    public static boolean isPending(UUID uuid) { return pending.contains(uuid); }
    public static void clearPending(UUID uuid) { pending.remove(uuid); }
}