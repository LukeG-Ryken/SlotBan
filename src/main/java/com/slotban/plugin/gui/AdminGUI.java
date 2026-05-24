package com.slotban.plugin.gui;

import com.slotban.plugin.SlotbanPlugin;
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
 * Admin GUI for managing another player's slots.
 * Same layout as Death/Token GUIs for consistency.
 * Click a slot to toggle it. Action buttons in the bottom row.
 */
public class AdminGUI {

    public static final String TITLE_PREFIX = ChatColor.DARK_RED + "Admin: ";

    // Maps admin UUID → target UUID
    private static final Map<UUID, UUID> sessions = new HashMap<>();

    public static void open(SlotbanPlugin plugin, Player admin, UUID targetUUID) {
        PlayerData data = plugin.getDM().loadOffline(targetUUID);
        if (data == null) {
            admin.sendMessage(plugin.msg("player-not-found"));
            return;
        }
        String title = TITLE_PREFIX + data.getLastName();
        Inventory gui = Bukkit.createInventory(null, 54, title);
        populate(gui, data);
        sessions.put(admin.getUniqueId(), targetUUID);
        admin.openInventory(gui);
    }

    private static void populate(Inventory gui, PlayerData data) {
        // Main + hotbar slots 0-35
        for (int slot = 0; slot <= 35; slot++) {
            gui.setItem(slot, slotPane(slot, data));
        }
        // Offhand at GUI 36
        gui.setItem(36, slotPane(40, data));
        // Armor 37-40
        String[] armorNames = {"Boots (36)", "Leggings (37)", "Chestplate (38)", "Helmet (39)"};
        for (int i = 0; i < 4; i++) {
            gui.setItem(37 + i, bluePane(ChatColor.BLUE + armorNames[i] + " — Protected"));
        }
        // Filler 41-44
        for (int i = 41; i <= 44; i++) gui.setItem(i, filler());

        // Action row 45-53
        for (int i = 45; i <= 53; i++) gui.setItem(i, filler());
        gui.setItem(45, actionPane(Material.LIME_STAINED_GLASS_PANE, ChatColor.GREEN + "Unlock All Slots"));
        gui.setItem(46, actionPane(Material.RED_STAINED_GLASS_PANE,  ChatColor.RED   + "Reset to Defaults"));
        gui.setItem(48, actionPane(Material.GOLD_INGOT,               ChatColor.GOLD  + "Give Slot Token"));
        gui.setItem(52, statsPane(data));
        gui.setItem(53, actionPane(Material.BARRIER,                  ChatColor.RED   + "Close"));
    }

    private static ItemStack slotPane(int invSlot, PlayerData data) {
        String label = invSlot == 40 ? "Offhand" : "Slot " + invSlot;
        if (data.isLocked(invSlot)) {
            ItemStack p = new ItemStack(Material.RED_STAINED_GLASS_PANE);
            ItemMeta m = p.getItemMeta();
            m.setDisplayName(ChatColor.RED + "✗ " + label + " — LOCKED");
            m.setLore(List.of(ChatColor.GRAY + "Click to unlock"));
            p.setItemMeta(m);
            return p;
        } else {
            ItemStack p = new ItemStack(Material.LIME_STAINED_GLASS_PANE);
            ItemMeta m = p.getItemMeta();
            m.setDisplayName(ChatColor.GREEN + "✓ " + label + " — Open");
            m.setLore(List.of(ChatColor.GRAY + "Click to lock"));
            p.setItemMeta(m);
            return p;
        }
    }

    private static ItemStack statsPane(PlayerData data) {
        ItemStack i = new ItemStack(Material.BOOK);
        ItemMeta m = i.getItemMeta();
        m.setDisplayName(ChatColor.AQUA + data.getLastName());
        m.setLore(List.of(
            ChatColor.GREEN + "Open: " + data.countOpen(),
            ChatColor.RED   + "Locked: " + data.getLockedSlots().size(),
            ChatColor.YELLOW + "Pending tokens: " + data.getPendingTokens()
        ));
        i.setItemMeta(m);
        return i;
    }

    private static ItemStack actionPane(Material mat, String name) {
        ItemStack p = new ItemStack(mat);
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

    public static int guiToInv(int guiSlot) {
        if (guiSlot <= 35) return guiSlot;
        if (guiSlot == 36) return 40;
        return -1;
    }

    public static boolean isSession(UUID uuid)  { return sessions.containsKey(uuid); }
    public static UUID getTarget(UUID uuid)     { return sessions.get(uuid); }
    public static void clearSession(UUID uuid)  { sessions.remove(uuid); }

    public static void refresh(SlotbanPlugin plugin, Player admin) {
        UUID target = sessions.get(admin.getUniqueId());
        if (target == null) return;
        PlayerData data = plugin.getDM().loadOffline(target);
        if (data == null) return;
        populate(admin.getOpenInventory().getTopInventory(), data);
    }

    // Action button slots
    public static final int BTN_UNLOCK_ALL = 45;
    public static final int BTN_RESET      = 46;
    public static final int BTN_GIVE_TOKEN = 48;
    public static final int BTN_CLOSE      = 53;
}
