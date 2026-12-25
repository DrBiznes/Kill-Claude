package com.killclaude.rooms.kit;

import java.util.EnumMap;

/** A kit's material slots. {@link #check} fails a kit that leaves one out. */
public final class SlotTable {
    private final EnumMap<Slot, Mix> mixes = new EnumMap<>(Slot.class);

    public void put(Slot slot, Mix mix) {
        mixes.put(slot, mix);
    }

    public Mix get(Slot slot) {
        Mix mix = mixes.get(slot);
        if (mix == null) throw new IllegalStateException("Kit has no mix for slot " + slot);
        return mix;
    }

    public void check(String kitName) {
        for (Slot slot : Slot.values()) {
            if (!mixes.containsKey(slot)) throw new IllegalStateException("Kit " + kitName + " has no mix for slot " + slot);
        }
    }
}
