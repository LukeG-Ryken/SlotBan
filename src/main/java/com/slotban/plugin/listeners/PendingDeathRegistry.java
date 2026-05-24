package com.slotban.plugin.listeners;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Simple registry so DeathListener and RespawnListener can communicate. */
public class PendingDeathRegistry {
    private static final Set<UUID> pending = new HashSet<>();
    public static void add(UUID uuid)       { pending.add(uuid); }
    public static boolean check(UUID uuid)  { return pending.contains(uuid); }
    public static void clear(UUID uuid)     { pending.remove(uuid); }
}
