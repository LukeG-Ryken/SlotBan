package com.slotban.plugin.data;

import java.util.*;

public class PlayerData {

    private final UUID uuid;
    private String lastName;
    private final Set<Integer> lockedSlots = new HashSet<>();
    private int pendingTokens = 0;

    public PlayerData(UUID uuid, String lastName) {
        this.uuid = uuid;
        this.lastName = lastName;
    }

    public UUID getUuid()                    { return uuid; }
    public String getLastName()              { return lastName; }
    public void setLastName(String n)        { this.lastName = n; }

    public Set<Integer> getLockedSlots()     { return Collections.unmodifiableSet(lockedSlots); }
    public boolean isLocked(int slot)        { return lockedSlots.contains(slot); }
    public void lock(int slot)               { lockedSlots.add(slot); }
    public void unlock(int slot)             { lockedSlots.remove(slot); }

    public int getPendingTokens()            { return pendingTokens; }
    public void setPendingTokens(int t)      { pendingTokens = t; }
    public void addPendingToken()            { pendingTokens++; }
    public boolean consumePendingToken()     {
        if (pendingTokens > 0) { pendingTokens--; return true; }
        return false;
    }

    /** Lockable slots: 0-35 (hotbar+main) and 40 (offhand). Never armor 36-39. */
    public static boolean canLock(int slot) {
        return (slot >= 0 && slot <= 35) || slot == 40;
    }

    public int countOpen() {
        int open = 0;
        for (int i = 0; i <= 35; i++) if (!lockedSlots.contains(i)) open++;
        if (!lockedSlots.contains(40)) open++;
        return open;
    }

    /** Returns list of locked lockable slots, sorted */
    public List<Integer> sortedLocked() {
        List<Integer> list = new ArrayList<>(lockedSlots);
        list.removeIf(s -> !canLock(s));
        Collections.sort(list);
        return list;
    }
}
