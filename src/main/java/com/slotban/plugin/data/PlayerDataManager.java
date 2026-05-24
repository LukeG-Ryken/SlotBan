package com.slotban.plugin.data;

import com.slotban.plugin.SlotbanPlugin;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class PlayerDataManager {

    private final SlotbanPlugin plugin;
    private final File dataDir;
    private final Map<UUID, PlayerData> cache = new HashMap<>();
    private final Set<Integer> defaultLocked;

    public PlayerDataManager(SlotbanPlugin plugin) {
        this.plugin = plugin;
        this.dataDir = new File(plugin.getDataFolder(), "playerdata");
        this.dataDir.mkdirs();
        this.defaultLocked = new HashSet<>(plugin.getConfig().getIntegerList("default-locked-slots"));
    }

    public PlayerData getOrCreate(UUID uuid, String name) {
        PlayerData d = cache.get(uuid);
        if (d != null) {
            if (name != null) d.setLastName(name);
            return d;
        }
        d = load(uuid, name);
        cache.put(uuid, d);
        return d;
    }

    /** Load offline — returns null if player never joined */
    public PlayerData loadOffline(UUID uuid) {
        if (cache.containsKey(uuid)) return cache.get(uuid);
        File f = file(uuid);
        if (!f.exists()) return null;
        PlayerData d = load(uuid, null);
        cache.put(uuid, d);
        return d;
    }

    public PlayerData get(UUID uuid) { return cache.get(uuid); }

    private PlayerData load(UUID uuid, String name) {
        File f = file(uuid);
        if (!f.exists()) {
            PlayerData d = new PlayerData(uuid, name != null ? name : uuid.toString());
            for (int s : defaultLocked) d.lock(s);
            save(d);
            return d;
        }
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(f);
        String n = cfg.getString("name", name != null ? name : uuid.toString());
        PlayerData d = new PlayerData(uuid, n);
        for (int s : cfg.getIntegerList("locked")) d.lock(s);
        d.setPendingTokens(cfg.getInt("pending-tokens", 0));
        if (name != null) d.setLastName(name);
        return d;
    }

    public void save(PlayerData d) {
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("uuid", d.getUuid().toString());
        cfg.set("name", d.getLastName());
        cfg.set("locked", new ArrayList<>(d.getLockedSlots()));
        cfg.set("pending-tokens", d.getPendingTokens());
        try { cfg.save(file(d.getUuid())); }
        catch (IOException e) { plugin.getLogger().severe("Save failed: " + e.getMessage()); }
    }

    public void saveAll() { cache.values().forEach(this::save); }

    private File file(UUID uuid) { return new File(dataDir, uuid + ".yml"); }

    public Set<Integer> getDefaultLocked() { return Collections.unmodifiableSet(defaultLocked); }
}
