package com.killclaude.run.save;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

/**
 * One module's share of a saved run. Most content needs none: it notes what happened in {@link Facts}, which is a part
 * itself. Write one only for state that isn't "this was done here", like the director's plan. Server thread only.
 */
public interface SavePart {
    /** Never changes once a build with it is out. */
    String id();

    /** Goes up when the shape of the tag changes; {@link #load} is told which one it gets. */
    default int version() {
        return 1;
    }

    /** A tag of its own: nothing in it may change after this returns, because it is written on another thread. */
    CompoundTag save(HolderLookup.Provider registries);

    /** What of it goes along into the run's next layer, in the shape {@link #save} has, or null to begin anew there. */
    default @Nullable CompoundTag carry(HolderLookup.Provider registries) {
        return null;
    }

    /**
     * Puts it back into a part that is as new. Read everything first and change yourself last: if this throws, the part is
     * left as new and the run opens without it.
     */
    void load(CompoundTag tag, int version, HolderLookup.Provider registries);
}
