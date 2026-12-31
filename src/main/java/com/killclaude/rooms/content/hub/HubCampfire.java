package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The campfire (docs/HUB.md §2): where the gossip is, and where whoever is new sits first. */
public final class HubCampfire {
    private HubCampfire() {}

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        Plot p = Homestead.plot("campfire");
        int x = p.x(), z = p.z(), g = p.y(), f = g + 1;
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < 4.6) s.set(x + dx, g, z + dz, Mix.patches(Blocks.COARSE_DIRT, 3, Blocks.PACKED_MUD, 2, Blocks.ROOTED_DIRT, 1));
                if (d < 1.9 && d > 0.9) s.set(x + dx, f, z + dz, slab(Blocks.COBBLESTONE_SLAB, false));
            }
        }
        s.set(x, g, z, Blocks.HAY_BLOCK);
        s.set(x, f, z, Blocks.CAMPFIRE);
        // A pot over the fire on three legs that meet.
        for (int d : new int[] {-2, 2}) s.box(x, f, z + d, x, f + 3, z + d, Blocks.SPRUCE_FENCE);
        s.box(x, f + 4, z - 2, x, f + 4, z + 2, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        s.set(x, f + 3, z, Blocks.CHAIN);
        s.set(x, f + 2, z, Blocks.CAULDRON);
        // Logs to sit on, one shorter than the others.
        BlockState along = Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), across = Blocks.STRIPPED_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        s.box(x + 2, f, z - 4, x + 3, f, z - 4, along);
        s.box(x - 2, f, z - 4, x - 1, f, z - 4, along);
        s.box(x - 1, f, z + 4, x + 1, f, z + 4, along);
        s.box(x + 4, f, z - 1, x + 4, f, z + (before ? 0 : 1), across);
        // The tent of whoever is new, open to the fire.
        for (int k = 0; k < 3; k++) {
            for (int dx = -6; dx <= -4; dx++) {
                for (int side : new int[] {-1, 1}) s.set(x + dx, f + k, z + side * (2 - k), dx % 2 == 0 ? Blocks.ORANGE_WOOL : Blocks.WHITE_WOOL);
            }
        }
        s.set(x - 6, f, z, Blocks.WHITE_WOOL);
        s.set(x - 6, f + 1, z, Blocks.WHITE_WOOL);
        s.set(x - 5, f, z, Blocks.ORANGE_CARPET);
        s.set(x - 4, f + 1, z, Lodge.HANGING);
        s.set(x + 3, f, z + 4, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(x + 3, f + 1, z + 4, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        music(s, x - 2, f, z - 5);
        Lodge.lawn(s, p, (px, pz) -> Math.hypot(px - x, pz - z) < 4.6);
        // Where whoever is here for the gossip sits.
        site.labels.put("fire_1", Site.mid(x, f, z - 4));
        site.labels.put("fire_2", Site.mid(x + 3, f, z + 3));
        site.labels.put("fire_3", Site.mid(x - 3, f, z + 3));
        site.camera("fire_out", x + 9, f + 5, z + 7, x - 1, f + 1, z).camera("fire_in", x + 4.5, f + 1.8, z + 1, x - 5, f + 1, z);
    }

    /**
     * The music corner, which was a bay of the class hall: three note blocks behind a log, each with a sound of its own from what it
     * stands on, and a bell. They can be played; nothing else in the hub can be used.
     */
    private static void music(Sculpt s, int x, int f, int z) {
        Block[] under = {Blocks.CLAY, Blocks.GOLD_BLOCK, Blocks.PACKED_ICE};
        NoteBlockInstrument[] sounds = {NoteBlockInstrument.FLUTE, NoteBlockInstrument.BELL, NoteBlockInstrument.CHIME};
        for (int i = 0; i < 3; i++) {
            s.set(x + i, f - 1, z, under[i]);
            s.set(x + i, f, z, Blocks.NOTE_BLOCK.defaultBlockState().setValue(BlockStateProperties.NOTEBLOCK_INSTRUMENT, sounds[i]).setValue(BlockStateProperties.NOTE, 4 * i));
        }
        s.set(x + 3, f, z, Blocks.SPRUCE_FENCE);
        s.set(x + 3, f + 1, z, Blocks.BELL);
        s.sign(x - 1, f, z, Direction.SOUTH, "killclaude.hub.music.sign", 4, "key.use");
    }
}
