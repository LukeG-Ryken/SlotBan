package com.slotban.plugin.util;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public class SlotTokenUtil {

    private static NamespacedKey TOKEN_KEY;

    public static void init(JavaPlugin plugin) {
        TOKEN_KEY = new NamespacedKey(plugin, "slot_token");
    }

    public static ItemStack createToken() {
        ItemStack item = new ItemStack(Material.YELLOW_STAINED_GLASS_PANE);
        ItemMeta m = item.getItemMeta();
        m.setDisplayName(ChatColor.YELLOW + "Slot Token");
        m.setLore(List.of(
                ChatColor.GRAY + "Right-click to unlock a locked inventory slot.",
                ChatColor.GRAY + "A GUI will let you choose which slot.",
                "",
                ChatColor.DARK_GRAY + "Tradeable"
        ));
        m.getPersistentDataContainer().set(TOKEN_KEY, PersistentDataType.BYTE, (byte) 1);
        item.setItemMeta(m);
        return item;
    }

    public static boolean isToken(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(TOKEN_KEY, PersistentDataType.BYTE);
    }
}