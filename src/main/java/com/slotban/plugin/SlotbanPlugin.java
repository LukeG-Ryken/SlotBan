package com.slotban.plugin;

import com.slotban.plugin.commands.SlotsAdminCommand;
import com.slotban.plugin.commands.SlotsCommand;
import com.slotban.plugin.data.PlayerDataManager;
import com.slotban.plugin.listeners.*;
import com.slotban.plugin.util.InventoryUtil;
import com.slotban.plugin.util.SlotTokenUtil;
import org.bukkit.plugin.java.JavaPlugin;

public class SlotbanPlugin extends JavaPlugin {

    private static SlotbanPlugin instance;
    private PlayerDataManager dm;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        InventoryUtil.init(this);
        SlotTokenUtil.init(this);

        dm = new PlayerDataManager(this);

        getServer().getPluginManager().registerEvents(new DeathListener(this), this);
        getServer().getPluginManager().registerEvents(new RespawnListener(this), this);
        getServer().getPluginManager().registerEvents(new GUIClickListener(this), this);
        getServer().getPluginManager().registerEvents(new InventoryProtectListener(this), this);
        getServer().getPluginManager().registerEvents(new TokenInteractListener(this), this);
        getServer().getPluginManager().registerEvents(new JoinQuitListener(this), this);

        getCommand("slots").setExecutor(new SlotsCommand(this));
        getCommand("slots").setTabCompleter(new SlotsCommand(this));
        getCommand("slotsadmin").setExecutor(new SlotsAdminCommand(this));
        getCommand("slotsadmin").setTabCompleter(new SlotsAdminCommand(this));

        getLogger().info("Slotban enabled.");
    }

    @Override
    public void onDisable() {
        if (dm != null) dm.saveAll();
    }

    public static SlotbanPlugin get() { return instance; }
    public PlayerDataManager getDM()         { return dm; }

    public String msg(String key, String... replacements) {
        String prefix = c(getConfig().getString("prefix", "&8[&cSlotban&8] &r"));
        String text   = c(getConfig().getString("messages." + key, "&cMissing: " + key));
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            text = text.replace(replacements[i], replacements[i + 1]);
        }
        return prefix + text;
    }

    public static String c(String s) { return s.replace("&", "§"); }
}
