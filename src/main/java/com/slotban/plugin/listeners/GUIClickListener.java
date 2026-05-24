package com.slotban.plugin.listeners;

import com.slotban.plugin.SlotbanPlugin;
import com.slotban.plugin.data.PlayerData;
import com.slotban.plugin.data.PlayerDataManager;
import com.slotban.plugin.gui.AdminGUI;
import com.slotban.plugin.gui.DeathSlotGUI;
import com.slotban.plugin.gui.TokenUnlockGUI;
import com.slotban.plugin.util.InventoryUtil;
import com.slotban.plugin.util.SlotTokenUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class GUIClickListener implements Listener {

    private final SlotbanPlugin plugin;

    public GUIClickListener(SlotbanPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player player)) return;
        String title = e.getView().getTitle();

        // ── Death GUI ──────────────────────────────────────────────────
        if (title.equals(DeathSlotGUI.TITLE)) {
            e.setCancelled(true);
            if (!DeathSlotGUI.isPending(player.getUniqueId())) return;
            if (e.getClickedInventory() == null) return;
            if (e.getClickedInventory().getType() == InventoryType.PLAYER) return;

            int invSlot = DeathSlotGUI.guiToInv(e.getSlot());
            if (invSlot < 0) return;

            PlayerData data = plugin.getDM().getOrCreate(player.getUniqueId(), player.getName());
            if (data.isLocked(invSlot)) return;     // already locked, can't pick

            data.lock(invSlot);
            plugin.getDM().save(data);
            DeathSlotGUI.clearPending(player.getUniqueId());

            player.closeInventory();
            String label = invSlot == 40 ? "Offhand" : "Slot " + invSlot;
            player.sendMessage(plugin.msg("slot-locked", "{slot}", label));
            // Sync red panes into inventory
            Bukkit.getScheduler().runTaskLater(plugin, () -> InventoryUtil.syncInventory(player, data), 1L);
            return;
        }

        // ── Token Unlock GUI ───────────────────────────────────────────
        if (title.equals(TokenUnlockGUI.TITLE)) {
            e.setCancelled(true);
            if (!TokenUnlockGUI.isPending(player.getUniqueId())) return;
            if (e.getClickedInventory() == null) return;
            if (e.getClickedInventory().getType() == InventoryType.PLAYER) return;

            int invSlot = TokenUnlockGUI.guiToInv(e.getSlot());
            if (invSlot < 0) return;

            PlayerData data = plugin.getDM().getOrCreate(player.getUniqueId(), player.getName());
            if (!data.isLocked(invSlot)) return;    // already open, can't pick

            data.unlock(invSlot);
            plugin.getDM().save(data);
            TokenUnlockGUI.clearPending(player.getUniqueId());

            player.closeInventory();
            String label = invSlot == 40 ? "Offhand" : "Slot " + invSlot;
            player.sendMessage(plugin.msg("slot-unlocked", "{slot}", label));
            player.sendMessage(plugin.msg("open-slots", "{open}", String.valueOf(data.countOpen())));
            // Sync — remove red pane from that slot
            Bukkit.getScheduler().runTaskLater(plugin, () -> InventoryUtil.syncInventory(player, data), 1L);
            return;
        }

        // ── Admin GUI ──────────────────────────────────────────────────
        if (title.startsWith(AdminGUI.TITLE_PREFIX)) {
            e.setCancelled(true);
            if (!AdminGUI.isSession(player.getUniqueId())) return;
            if (e.getClickedInventory() == null) return;
            if (e.getClickedInventory().getType() == InventoryType.PLAYER) return;

            int guiSlot = e.getSlot();
            UUID targetUUID = AdminGUI.getTarget(player.getUniqueId());
            PlayerDataManager dm = plugin.getDM();
            PlayerData data = dm.loadOffline(targetUUID);
            if (data == null) return;

            // Action buttons
            if (guiSlot == AdminGUI.BTN_CLOSE) {
                AdminGUI.clearSession(player.getUniqueId());
                player.closeInventory();
                return;
            }
            if (guiSlot == AdminGUI.BTN_UNLOCK_ALL) {
                for (int i = 0; i <= 35; i++) data.unlock(i);
                data.unlock(40);
                dm.save(data);
                syncOnlineTarget(targetUUID, data);
                player.sendMessage(plugin.msg("admin-modified", "{player}", data.getLastName()));
                AdminGUI.refresh(plugin, player);
                return;
            }
            if (guiSlot == AdminGUI.BTN_RESET) {
                for (int i = 0; i <= 40; i++) data.unlock(i);
                for (int s : dm.getDefaultLocked()) data.lock(s);
                dm.save(data);
                syncOnlineTarget(targetUUID, data);
                player.sendMessage(plugin.msg("admin-modified", "{player}", data.getLastName()));
                AdminGUI.refresh(plugin, player);
                return;
            }
            if (guiSlot == AdminGUI.BTN_GIVE_TOKEN) {
                Player target = Bukkit.getPlayer(targetUUID);
                if (target != null && target.isOnline()) {
                    target.getInventory().addItem(SlotTokenUtil.createToken());
                } else {
                    data.addPendingToken();
                    dm.save(data);
                }
                player.sendMessage(plugin.msg("token-given", "{amount}", "1", "{player}", data.getLastName()));
                AdminGUI.refresh(plugin, player);
                return;
            }

            // Slot toggle
            int invSlot = AdminGUI.guiToInv(guiSlot);
            if (invSlot < 0 || !PlayerData.canLock(invSlot)) return;

            if (data.isLocked(invSlot)) {
                data.unlock(invSlot);
                String label = invSlot == 40 ? "Offhand" : "Slot " + invSlot;
                player.sendMessage(plugin.msg("slot-unlocked", "{slot}", label));
            } else {
                data.lock(invSlot);
                String label = invSlot == 40 ? "Offhand" : "Slot " + invSlot;
                player.sendMessage(plugin.msg("slot-locked", "{slot}", label));
            }
            dm.save(data);
            syncOnlineTarget(targetUUID, data);
            AdminGUI.refresh(plugin, player);
        }
    }

    /** If the target player is online, sync their inventory immediately. */
    private void syncOnlineTarget(UUID uuid, PlayerData data) {
        Player target = Bukkit.getPlayer(uuid);
        if (target != null && target.isOnline()) {
            InventoryUtil.syncInventory(target, data);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player player)) return;
        String title = e.getView().getTitle();

        // Force-reopen death GUI if closed without picking
        if (title.equals(DeathSlotGUI.TITLE) && DeathSlotGUI.isPending(player.getUniqueId())) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    PlayerData data = plugin.getDM().get(player.getUniqueId());
                    if (data != null) DeathSlotGUI.open(player, data);
                }
            }, 2L);
            return;
        }

        // Token unlock GUI — if closed without picking, token is NOT consumed
        if (title.equals(TokenUnlockGUI.TITLE) && TokenUnlockGUI.isPending(player.getUniqueId())) {
            TokenUnlockGUI.clearPending(player.getUniqueId());
            // Give token back — token was already removed when GUI opened; restore it
            player.getInventory().addItem(SlotTokenUtil.createToken());
            return;
        }

        // Clean up admin session
        if (title.startsWith(AdminGUI.TITLE_PREFIX)) {
            AdminGUI.clearSession(player.getUniqueId());
        }
    }
}
