package com.slotban.plugin.listeners;

import com.slotban.plugin.SlotbanPlugin;
import com.slotban.plugin.data.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

public class DeathListener implements Listener {

    private final SlotbanPlugin plugin;

    public DeathListener(SlotbanPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent e) {
        Player player = e.getEntity();
        if (!player.hasPermission("lifestealslots.play")) return;

        PlayerData data = plugin.getDM().getOrCreate(player.getUniqueId(), player.getName());

        // If player has a pending token, consume it instead of losing a slot
        if (data.getPendingTokens() > 0) {
            data.consumePendingToken();
            plugin.getDM().save(data);
            player.sendMessage(plugin.msg("open-slots", "{open}", String.valueOf(data.countOpen())));
            // No slot lost — don't open death GUI
            return;
        }

        // Count lockable (open) slots
        long canLose = 0;
        for (int i = 0; i <= 35; i++) if (!data.isLocked(i)) canLose++;
        if (!data.isLocked(40)) canLose++;

        if (canLose == 0) {
            // 0 open slots — ban handled on respawn after final lock
            PendingDeathRegistry.add(player.getUniqueId());
            return;
        }

        PendingDeathRegistry.add(player.getUniqueId());
    }
}