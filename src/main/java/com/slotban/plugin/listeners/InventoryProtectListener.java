package com.slotban.plugin.listeners;

import com.slotban.plugin.SlotbanPlugin;
import com.slotban.plugin.data.PlayerData;
import com.slotban.plugin.gui.AdminGUI;
import com.slotban.plugin.gui.DeathSlotGUI;
import com.slotban.plugin.gui.TokenUnlockGUI;
import com.slotban.plugin.gui.WithdrawSlotGUI;
import com.slotban.plugin.util.InventoryUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;

public class InventoryProtectListener implements Listener {

    private final SlotbanPlugin plugin;

    public InventoryProtectListener(SlotbanPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean isOurGUI(String title) {
        return title.equals(DeathSlotGUI.TITLE)
                || title.equals(TokenUnlockGUI.TITLE)
                || title.equals(WithdrawSlotGUI.TITLE)
                || title.startsWith(AdminGUI.TITLE_PREFIX);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player player)) return;
        if (isOurGUI(e.getView().getTitle())) return;
        if (e.getClickedInventory() == null) return;
        if (e.getClickedInventory().getType() != InventoryType.PLAYER) return;

        int slot = e.getSlot();
        if (slot < 0 || (slot > 35 && slot != 40)) return;

        PlayerData data = plugin.getDM().getOrCreate(player.getUniqueId(), player.getName());
        if (!data.isLocked(slot)) return;

        // Cancel the click and restore the pane on the next tick
        e.setCancelled(true);
        player.sendMessage(plugin.msg("cannot-interact"));
        Bukkit.getScheduler().runTaskLater(plugin, () -> InventoryUtil.restoreSlot(player, data, slot), 1L);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent e) {
        if (!(e.getWhoClicked() instanceof Player player)) return;
        if (isOurGUI(e.getView().getTitle())) return;

        PlayerData data = plugin.getDM().getOrCreate(player.getUniqueId(), player.getName());

        for (int rawSlot : e.getRawSlots()) {
            var inv = e.getView().getInventory(rawSlot);
            if (inv == null || inv.getType() != InventoryType.PLAYER) continue;
            int slot = e.getView().convertSlot(rawSlot);
            if (data.isLocked(slot)) {
                e.setCancelled(true);
                player.sendMessage(plugin.msg("cannot-interact"));
                return;
            }
        }
    }

    /** Blocks F key (swap to offhand) when offhand is locked */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSwapHand(PlayerSwapHandItemsEvent e) {
        Player player = e.getPlayer();
        PlayerData data = plugin.getDM().getOrCreate(player.getUniqueId(), player.getName());
        if (data.isLocked(40)) {
            e.setCancelled(true);
            player.sendMessage(plugin.msg("cannot-interact"));
            // Restore pane in case F-key briefly displaced it
            Bukkit.getScheduler().runTaskLater(plugin, () -> InventoryUtil.restoreSlot(player, data, 40), 1L);
        }
    }

    /** Catches NUMBER KEY (1-9) hotbar swap into a locked slot */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHotbarSwap(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player player)) return;
        if (isOurGUI(e.getView().getTitle())) return;
        if (e.getAction() != InventoryAction.HOTBAR_SWAP &&
                e.getAction() != InventoryAction.HOTBAR_MOVE_AND_READD) return;

        PlayerData data = plugin.getDM().getOrCreate(player.getUniqueId(), player.getName());

        // Check the hotbar slot being swapped TO
        int hotbarSlot = e.getHotbarButton();
        if (hotbarSlot >= 0 && data.isLocked(hotbarSlot)) {
            e.setCancelled(true);
            player.sendMessage(plugin.msg("cannot-interact"));
        }
        // Check the slot being swapped FROM if it's locked
        if (e.getSlot() >= 0 && data.isLocked(e.getSlot())) {
            e.setCancelled(true);
            player.sendMessage(plugin.msg("cannot-interact"));
        }
    }
}