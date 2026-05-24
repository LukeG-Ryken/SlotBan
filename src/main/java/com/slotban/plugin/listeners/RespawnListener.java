package com.slotban.plugin.listeners;

import com.slotban.plugin.SlotbanPlugin;
import com.slotban.plugin.data.PlayerData;
import com.slotban.plugin.gui.DeathSlotGUI;
import com.slotban.plugin.util.InventoryUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRespawnEvent;

public class RespawnListener implements Listener {

    private final SlotbanPlugin plugin;

    public RespawnListener(SlotbanPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent e) {
        Player player = e.getPlayer();
        if (!PendingDeathRegistry.check(player.getUniqueId())) return;

        PendingDeathRegistry.clear(player.getUniqueId());
        PlayerData data = plugin.getDM().getOrCreate(player.getUniqueId(), player.getName());

        // Open GUI 2 ticks after respawn so the client is fully loaded in
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            // Sync inventory first (place red panes) then open the GUI
            InventoryUtil.syncInventory(player, data);
            DeathSlotGUI.open(player, data);
        }, 2L);
    }
}
