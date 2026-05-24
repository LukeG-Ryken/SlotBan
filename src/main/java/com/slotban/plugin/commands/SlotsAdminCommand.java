package com.slotban.plugin.commands;

import com.slotban.plugin.SlotbanPlugin;
import com.slotban.plugin.data.PlayerData;
import com.slotban.plugin.data.PlayerDataManager;
import com.slotban.plugin.gui.AdminGUI;
import com.slotban.plugin.util.InventoryUtil;
import com.slotban.plugin.util.SlotTokenUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.stream.Collectors;

public class SlotsAdminCommand implements CommandExecutor, TabCompleter {

    private final SlotbanPlugin plugin;

    public SlotsAdminCommand(SlotbanPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("slotban.admin")) {
            sender.sendMessage(plugin.msg("no-permission")); return true;
        }
        if (args.length == 0) { sendHelp(sender); return true; }

        UUID target = resolve(args[0]);
        if (target == null) { sender.sendMessage(plugin.msg("player-not-found")); return true; }

        PlayerDataManager dm = plugin.getDM();
        PlayerData data = dm.loadOffline(target);
        if (data == null) data = dm.getOrCreate(target, args[0]);

        // No sub-command → open GUI
        if (args.length == 1) {
            if (!(sender instanceof Player admin)) {
                sender.sendMessage(ChatColor.RED + "GUI requires a player. Use sub-commands for console.");
                sendHelp(sender);
                return true;
            }
            AdminGUI.open(plugin, admin, target);
            return true;
        }

        final PlayerData fData = data;
        switch (args[1].toLowerCase()) {
            case "lock" -> {
                if (args.length < 3) { sender.sendMessage(ChatColor.RED + "Usage: lock <slot>"); return true; }
                int slot = parseSlot(args[2]);
                if (slot < 0 || !PlayerData.canLock(slot)) { sender.sendMessage(ChatColor.RED + "Invalid/unlockable slot."); return true; }
                fData.lock(slot); dm.save(fData);
                syncOnline(target, fData);
                sender.sendMessage(plugin.msg("slot-locked", "{slot}", slotLabel(slot)));
            }
            case "unlock" -> {
                if (args.length < 3) { sender.sendMessage(ChatColor.RED + "Usage: unlock <slot>"); return true; }
                int slot = parseSlot(args[2]);
                if (slot < 0) { sender.sendMessage(ChatColor.RED + "Invalid slot."); return true; }
                fData.unlock(slot); dm.save(fData);
                syncOnline(target, fData);
                sender.sendMessage(plugin.msg("slot-unlocked", "{slot}", slotLabel(slot)));
            }
            case "unlockall" -> {
                for (int i = 0; i <= 35; i++) fData.unlock(i);
                fData.unlock(40); dm.save(fData);
                syncOnline(target, fData);
                sender.sendMessage(plugin.msg("admin-modified", "{player}", fData.getLastName()));
            }
            case "reset" -> {
                for (int i = 0; i <= 40; i++) fData.unlock(i);
                for (int s : dm.getDefaultLocked()) fData.lock(s);
                dm.save(fData); syncOnline(target, fData);
                sender.sendMessage(plugin.msg("admin-modified", "{player}", fData.getLastName()));
            }
            case "givetoken" -> {
                int amt = 1;
                if (args.length >= 3) { try { amt = Integer.parseInt(args[2]); } catch (NumberFormatException ignored) {} }
                Player online = Bukkit.getPlayer(target);
                if (online != null && online.isOnline()) {
                    for (int i = 0; i < amt; i++) online.getInventory().addItem(SlotTokenUtil.createToken());
                } else {
                    fData.setPendingTokens(fData.getPendingTokens() + amt); dm.save(fData);
                }
                sender.sendMessage(plugin.msg("token-given", "{amount}", String.valueOf(amt), "{player}", fData.getLastName()));
            }
            case "status" -> {
                sender.sendMessage(ChatColor.GOLD + "=== " + fData.getLastName() + " ===");
                sender.sendMessage(ChatColor.GREEN + "Open: " + fData.countOpen() +
                    ChatColor.RED + "  Locked: " + fData.getLockedSlots().size() +
                    ChatColor.YELLOW + "  Pending: " + fData.getPendingTokens());
                sender.sendMessage(ChatColor.RED + "Locked: " + ChatColor.WHITE +
                    fData.sortedLocked().stream().map(s -> s == 40 ? "Offhand" : String.valueOf(s)).collect(Collectors.joining(", ")));
            }
            default -> sendHelp(sender);
        }
        return true;
    }

    private void syncOnline(UUID uuid, PlayerData data) {
        Player p = Bukkit.getPlayer(uuid);
        if (p != null && p.isOnline()) InventoryUtil.syncInventory(p, data);
    }

    private UUID resolve(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online.getUniqueId();
        @SuppressWarnings("deprecation") OfflinePlayer op = Bukkit.getOfflinePlayer(name);
        return op.hasPlayedBefore() ? op.getUniqueId() : null;
    }

    private int parseSlot(String s) {
        if (s.equalsIgnoreCase("offhand")) return 40;
        try { int n = Integer.parseInt(s); if (n >= 0 && n <= 40) return n; } catch (NumberFormatException ignored) {}
        return -1;
    }

    private String slotLabel(int slot) { return slot == 40 ? "Offhand" : "Slot " + slot; }

    private void sendHelp(CommandSender s) {
        s.sendMessage(ChatColor.GOLD + "/slotsadmin <player>                    " + ChatColor.GRAY + "Open GUI");
        s.sendMessage(ChatColor.GOLD + "/slotsadmin <player> lock <slot>");
        s.sendMessage(ChatColor.GOLD + "/slotsadmin <player> unlock <slot>");
        s.sendMessage(ChatColor.GOLD + "/slotsadmin <player> unlockall");
        s.sendMessage(ChatColor.GOLD + "/slotsadmin <player> reset");
        s.sendMessage(ChatColor.GOLD + "/slotsadmin <player> givetoken [amount]");
        s.sendMessage(ChatColor.GOLD + "/slotsadmin <player> status");
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String a, String[] args) {
        if (!s.hasPermission("slotban.admin")) return Collections.emptyList();
        if (args.length == 1) return Bukkit.getOnlinePlayers().stream().map(Player::getName)
            .filter(n -> n.toLowerCase().startsWith(args[0].toLowerCase())).collect(Collectors.toList());
        if (args.length == 2) return Arrays.asList("lock","unlock","unlockall","reset","givetoken","status");
        if (args.length == 3 && (args[1].equalsIgnoreCase("lock") || args[1].equalsIgnoreCase("unlock"))) {
            List<String> slots = new ArrayList<>();
            for (int i = 0; i <= 35; i++) slots.add(String.valueOf(i));
            slots.add("40"); slots.add("offhand");
            return slots;
        }
        return Collections.emptyList();
    }
}
