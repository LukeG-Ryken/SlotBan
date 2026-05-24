package com.slotban.plugin.listeners;

import com.slotban.plugin.SlotbanPlugin;
import com.slotban.plugin.data.PlayerData;
import com.slotban.plugin.util.InventoryUtil;
import com.slotban.plugin.util.SlotTokenUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class JoinQuitListener implements Listener {

    private final SlotbanPlugin plugin;

    public JoinQuitListener(SlotbanPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent e) {
        Player player = e.getPlayer();
        PlayerData data = plugin.getDM().getOrCreate(player.getUniqueId(), player.getName());

        // Deliver pending tokens
        int pending = data.getPendingTokens();
        if (pending > 0) {
            data.setPendingTokens(0);
            plugin.getDM().save(data);
            for (int i = 0; i < pending; i++) {
                player.getInventory().addItem(SlotTokenUtil.createToken());
            }
            player.sendMessage(plugin.msg("token-given", "{amount}", String.valueOf(pending), "{player}", "you"));
        }

        // Sync red panes — 1 tick delay so client inventory is ready
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) InventoryUtil.syncInventory(player, data);
        }, 1L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        PlayerData data = plugin.getDM().get(e.getPlayer().getUniqueId());
        if (data != null) plugin.getDM().save(data);
    }
}
