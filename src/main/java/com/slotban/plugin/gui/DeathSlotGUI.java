package com.slotban.plugin.gui;

import com.slotban.plugin.data.PlayerData;
import com.slotban.plugin.util.InventoryUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

/**
 * 54-slot GUI shown on death. Player must click an OPEN (green) slot to lock it.
 * Cannot be dismissed without choosing.
 *
 * Layout in the chest GUI (54 slots):
 *   GUI 0-8   → inv hotbar  0-8
 *   GUI 9-17  → inv main    9-17
 *   GUI 18-26 → inv main    18-26
 *   GUI 27-35 → inv main    27-35
 *   GUI 36    → offhand     40
 *   GUI 37-40 → armor       36-39  (always blue/protected)
 *   GUI 41-44 → filler
 *   GUI 45-53 → info bar
 */
public class DeathSlotGUI {

    public static final String TITLE = ChatColor.DARK_RED + "" + ChatColor.BOLD + "Choose a Slot to Lose";

    private static final Set<UUID> pending = new HashSet<>();

    public static void open(Player player, PlayerData data) {
        Inventory gui = Bukkit.createInventory(null, 54, TITLE);

        // Hotbar + main (GUI 0-35 = inv 0-35)
        for (int slot = 0; slot <= 35; slot++) {
            gui.setItem(slot, slotPane(slot, data));
        }

        // Offhand at GUI slot 36
        gui.setItem(36, slotPane(40, data));

        // Armor at GUI 37-40 (always protected)
        String[] armorNames = {"Boots (36)", "Leggings (37)", "Chestplate (38)", "Helmet (39)"};
        for (int i = 0; i < 4; i++) {
            gui.setItem(37 + i, bluePane(ChatColor.BLUE + armorNames[i] + " — Protected"));
        }

        // Filler 41-44
        for (int i = 41; i <= 44; i++) gui.setItem(i, filler());

        // Info bar 45-53
        for (int i = 45; i <= 53; i++) gui.setItem(i, filler());
        gui.setItem(49, infoItem(
            ChatColor.YELLOW + "Click a " + ChatColor.GREEN + "green slot" + ChatColor.YELLOW + " to lose it.",
            ChatColor.GRAY + "Locked slots shown in " + ChatColor.RED + "red" + ChatColor.GRAY + "."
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
            m.setLore(List.of(ChatColor.YELLOW + "Click to sacrifice this slot!"));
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

    private static ItemStack infoItem(String... lines) {
        ItemStack i = new ItemStack(Material.PAPER);
        ItemMeta m = i.getItemMeta();
        m.setDisplayName(lines[0]);
        if (lines.length > 1) m.setLore(Arrays.asList(Arrays.copyOfRange(lines, 1, lines.length)));
        i.setItemMeta(m);
        return i;
    }

    /** Convert GUI slot → actual player inventory slot. Returns -1 if not a valid target. */
    public static int guiToInv(int guiSlot) {
        if (guiSlot <= 35) return guiSlot;   // hotbar + main direct 1:1
        if (guiSlot == 36) return 40;          // offhand
        return -1;
    }

    public static boolean isPending(UUID uuid)  { return pending.contains(uuid); }
    public static void clearPending(UUID uuid)  { pending.remove(uuid); }
}
