package com.slotban.plugin.listeners;

import com.slotban.plugin.SlotbanPlugin;
import com.slotban.plugin.data.PlayerData;
import com.slotban.plugin.gui.TokenUnlockGUI;
import com.slotban.plugin.util.SlotTokenUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

public class TokenInteractListener implements Listener {

    private final SlotbanPlugin plugin;

    public TokenInteractListener(SlotbanPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR &&
            e.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = e.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        if (!SlotTokenUtil.isToken(item)) return;

        e.setCancelled(true);

        PlayerData data = plugin.getDM().getOrCreate(player.getUniqueId(), player.getName());

        // Check there's something to unlock
        boolean hasLocked = data.getLockedSlots().stream().anyMatch(PlayerData::canLock);
        if (!hasLocked) {
            player.sendMessage(plugin.msg("no-locked-slots"));
            return;
        }

        // Consume the token now, before opening GUI
        if (item.getAmount() > 1) {
            item.setAmount(item.getAmount() - 1);
            player.getInventory().setItemInMainHand(item);
        } else {
            player.getInventory().setItemInMainHand(null);
        }

        player.sendMessage(plugin.msg("redeemed-choose"));
        TokenUnlockGUI.open(player, data);
    }
}
