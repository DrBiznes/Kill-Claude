package com.killclaude.ranch.sewing.look;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * A block squeezed small. Measured in the pixels of the Subagent's model: y is up, and its face looks to -z.
 *
 * @param x      the middle, like y and z
 * @param glows  as bright at night
 * @param dyed   takes the colour its piece is dyed with
 * @param turnX  degrees about its own middle, like y and z
 */
public record ClothesPart(Block block, float x, float y, float z, float wide, float high, float deep, boolean glows, boolean dyed, float turnX, float turnY, float turnZ, Motion motion) {
    /** What it does all the time. All of it is about the zero of its piece, but for {@link #SWAY}. */
    public enum Motion {
        STILL,
        /** Round and round, as the blades of a propeller. */
        SPIN,
        /** Slowly up and down, by half a pixel. */
        BOB,
        /** Hangs from its upper edge and swings a little out to the back. */
        SWAY,
        /** A wing: its inner edge stays at x = 0, and the left and the right one beat together. */
        FLAP
    }

    public static ClothesPart box(Block block, double x, double y, double z, double wide, double high, double deep) {
        return new ClothesPart(block, (float) x, (float) y, (float) z, (float) wide, (float) high, (float) deep, false, false, 0, 0, 0, Motion.STILL);
    }

    public ClothesPart glow() {
        return new ClothesPart(block, x, y, z, wide, high, deep, true, dyed, turnX, turnY, turnZ, motion);
    }

    /** For what is cloth, or whatever else the piece's main colour is. */
    public ClothesPart dye() {
        return new ClothesPart(block, x, y, z, wide, high, deep, glows, true, turnX, turnY, turnZ, motion);
    }

    public ClothesPart turn(double x, double y, double z) {
        return new ClothesPart(block, this.x, this.y, this.z, wide, high, deep, glows, dyed, (float) x, (float) y, (float) z, motion);
    }

    public ClothesPart by(double dx, double dy, double dz) {
        return new ClothesPart(block, (float) (x + dx), (float) (y + dy), (float) (z + dz), wide, high, deep, glows, dyed, turnX, turnY, turnZ, motion);
    }

    public ClothesPart moves(Motion how) {
        return new ClothesPart(block, x, y, z, wide, high, deep, glows, dyed, turnX, turnY, turnZ, how);
    }

    private static final Map<String, Block> COLOURED = new ConcurrentHashMap<>();

    /** Its block, or the same stuff in that colour. */
    public Block block(@Nullable DyeColor dye) {
        if (dye == null || !dyed) return block;
        String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
        String stuff = name.contains("concrete") ? "_concrete" : name.contains("terracotta") ? "_terracotta" : name.contains("glass") || name.contains("ice") ? "_stained_glass" : "_wool";
        return COLOURED.computeIfAbsent(dye.getName() + stuff, id -> BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace(id)));
    }

    /** From a cube of one with its middle at zero to where this is, in pixels. @param age ticks */
    public Matrix4f place(float age) {
        Matrix4f at = new Matrix4f();
        switch (motion) {
            case SPIN -> at.rotateY(age * 23 * Mth.DEG_TO_RAD);
            case BOB -> at.translate(0, 0.5f * Mth.sin(age * 0.09f), 0);
            case SWAY -> at.translate(0, y + high / 2, z).rotateX(-(6 + 5 * Mth.sin(age * 0.07f + x * 0.4f)) * Mth.DEG_TO_RAD).translate(0, -y - high / 2, -z);
            case FLAP -> at.rotateY(Math.signum(x) * (6 + 10 * Mth.sin(age * 0.16f)) * Mth.DEG_TO_RAD);
            case STILL -> {}
        }
        return at.translate(x, y, z).rotateZYX(turnZ * Mth.DEG_TO_RAD, turnY * Mth.DEG_TO_RAD, turnX * Mth.DEG_TO_RAD).scale(wide, high, deep);
    }
}
