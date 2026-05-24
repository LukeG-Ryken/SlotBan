package com.slotban.plugin.commands;

import com.slotban.plugin.SlotbanPlugin;
import com.slotban.plugin.data.PlayerData;
import com.slotban.plugin.util.InventoryUtil;
import com.slotban.plugin.util.SlotTokenUtil;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class SlotsCommand implements CommandExecutor, TabCompleter {

    private final SlotbanPlugin plugin;

    public SlotsCommand(SlotbanPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Player only."); return true;
        }
        if (!player.hasPermission("lifestealslots.play")) {
            player.sendMessage(plugin.msg("no-permission")); return true;
        }

        PlayerData data = plugin.getDM().getOrCreate(player.getUniqueId(), player.getName());

        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            sendStatus(player, data);
            return true;
        }

        if (args[0].equalsIgnoreCase("withdraw")) {
            // Give them a token and sync their inventory
            ItemStack token = SlotTokenUtil.createToken();
            player.getInventory().addItem(token);
            InventoryUtil.syncInventory(player, data);
            player.sendMessage(plugin.msg("withdrew-token"));
            return true;
        }

        sendHelp(player);
        return true;
    }

    private void sendStatus(Player player, PlayerData data) {
        player.sendMessage(ChatColor.GOLD + "══ Your Slots ══");
        player.sendMessage(ChatColor.GREEN + "Open: " + ChatColor.WHITE + data.countOpen()
            + "  " + ChatColor.RED + "Locked: " + ChatColor.WHITE + data.getLockedSlots().size());
        if (!data.sortedLocked().isEmpty()) {
            StringBuilder sb = new StringBuilder(ChatColor.RED + "Locked slots: " + ChatColor.WHITE);
            List<Integer> locked = data.sortedLocked();
            for (int i = 0; i < locked.size(); i++) {
                int s = locked.get(i);
                sb.append(s == 40 ? "Offhand" : s);
                if (i < locked.size() - 1) sb.append(ChatColor.GRAY + ", " + ChatColor.WHITE);
            }
            player.sendMessage(sb.toString());
        }
        player.sendMessage(ChatColor.GRAY + "/slots withdraw — get a tradeable Slot Token");
    }

    private void sendHelp(Player player) {
        player.sendMessage(ChatColor.GOLD + "/slots status" + ChatColor.GRAY + " — view your slot info");
        player.sendMessage(ChatColor.GOLD + "/slots withdraw" + ChatColor.GRAY + " — get a Slot Token");
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String a, String[] args) {
        if (args.length == 1) return Arrays.asList("status", "withdraw");
        return Collections.emptyList();
    }
}
