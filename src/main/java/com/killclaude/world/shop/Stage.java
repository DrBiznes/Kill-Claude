package com.killclaude.world.shop;

/**
 * How good a copy of Claude the shopkeeper is. The later the layer, the less trouble somebody took over it
 * (docs/STORY.md §2). Nobody in the game remarks on it, and no line says who made them.
 */
public enum Stage {
    /** Nearly right: one patch of skin is in the wrong place. */
    PATCHED(1.2f),
    /** Wrong colours down one side, and a face that was sewn on. */
    STITCHED(0.95f),
    /** More machine than Claude. Lines stop halfway. */
    MACHINE(0.6f),
    /** Something black in a bad orange coat. The name tag still says Claude. */
    ORANGE_COAT(0.8f);

    /** Of the chime when they speak. */
    final float pitch;

    Stage(float pitch) {
        this.pitch = pitch;
    }

    /** @param layer from 1; the last stage stays for whatever comes after it */
    public static Stage of(int layer) {
        return values()[Math.max(1, Math.min(values().length, layer)) - 1];
    }

    /** From 1, as in the names of skins and lines. */
    public int number() {
        return ordinal() + 1;
    }
}
