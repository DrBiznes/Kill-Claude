package com.killclaude.rooms.style;

import com.killclaude.rooms.content.fine_print.PaperBlocks;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A world's shrine spot out of doors, each dressed as its world (docs/LOOT.md, "Shrines"): a run puts a Shrine of Chance or the Copy
 * Press in the middle of it, so nothing here may speak of either. All keep the 3 by 3 by 3 that {@code LevelChecks} asks for.
 *
 * <p>{@code f} is feet, level with the ground in the middle; {@code faces} the side people come from.
 */
public final class ShrineNooks {
    private ShrineNooks() {}

    /** Places by how far ahead of the middle, towards the people, and how far across. */
    record Spot(Sculpt s, int x, int f, int z, Direction faces) {
        int wx(int ahead, int across) {
            return x + faces.getStepX() * ahead + faces.getClockWise().getStepX() * across;
        }

        int wz(int ahead, int across) {
            return z + faces.getStepZ() * ahead + faces.getClockWise().getStepZ() * across;
        }

        void set(int ahead, int up, int across, BlockState state) {
            s.set(wx(ahead, across), f + up, wz(ahead, across), state);
        }

        void set(int ahead, int up, int across, Block block) {
            set(ahead, up, across, block.defaultBlockState());
        }

        /** Five by five of floor, held up where the ground falls away, with the air over it cleared. */
        void floor(Block middle, Block edge, Block fill) {
            for (int ahead = -2; ahead <= 2; ahead++) for (int across = -2; across <= 2; across++) {
                set(ahead, -1, across, Math.max(Math.abs(ahead), Math.abs(across)) == 2 ? edge : middle);
                for (int y = f - 2; y > f - 8 && s.v.isAir(wx(ahead, across), y, wz(ahead, across)); y--) s.set(wx(ahead, across), y, wz(ahead, across), fill);
                s.clear(wx(ahead, across), f, wz(ahead, across), wx(ahead, across), f + 6, wz(ahead, across));
            }
        }
    }

    private static BlockState hung(Block lantern) {
        return lantern.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    private static void finish(Site site, Spot p) {
        // Out in front of the floor, clear of the corner posts and the row you walk up by.
        if (p.s.v.isAir(p.wx(3, 2), p.f - 1, p.wz(3, 2))) p.set(3, -1, 2, Blocks.COARSE_DIRT);
        p.s.clear(p.wx(3, 2), p.f, p.wz(3, 2), p.wx(3, 2), p.f + 1, p.wz(3, 2));
        p.s.sign(p.wx(3, 2), p.f, p.wz(3, 2), p.faces, "killclaude.sign.shrine_spot", 3);
        site.shrineSpot(p.x, p.f, p.z, p.faces);
        site.camera("shrine_spot", p.x + 0.5 + p.faces.getStepX() * 8 + p.faces.getClockWise().getStepX() * 4, p.f + 4.0, p.z + 0.5 + p.faces.getStepZ() * 8 + p.faces.getClockWise().getStepZ() * 4,
                p.x + 0.5, p.f + 2.2, p.z + 0.5);
    }

    /** The Terraces: a garden pavilion with the welcome arch's red tile, a low wall behind and lamps under its eaves. */
    public static void pavilion(Site site, Sculpt s, int x, int f, int z, Direction faces) {
        Spot p = new Spot(s, x, f, z, faces);
        p.floor(Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.TERRACOTTA);
        for (int ahead : new int[] {-2, 2}) for (int across : new int[] {-2, 2}) {
            p.set(ahead, 0, across, Blocks.SMOOTH_SANDSTONE);
            for (int up = 1; up <= 3; up++) p.set(ahead, up, across, Blocks.STRIPPED_BIRCH_LOG);
        }
        // Behind: a wall to sit on, with flowers along it.
        for (int across = -1; across <= 1; across++) p.set(-2, 0, across, across == 0 ? Blocks.CHISELED_SANDSTONE : Blocks.FLOWERING_AZALEA);
        // Two rings of tile and a cap.
        Direction side = faces.getClockWise();
        for (int ahead = -2; ahead <= 2; ahead++) for (int across = -2; across <= 2; across++) {
            if (Math.max(Math.abs(ahead), Math.abs(across)) != 2) continue;
            Direction up = Math.abs(ahead) == 2 ? (ahead > 0 ? faces.getOpposite() : faces) : (across > 0 ? side.getOpposite() : side);
            p.set(ahead, 4, across, Sculpt.stairs(Blocks.BRICK_STAIRS, up, false));
        }
        for (int ahead = -1; ahead <= 1; ahead++) for (int across = -1; across <= 1; across++) p.set(ahead, 5, across, Sculpt.slab(Blocks.BRICK_SLAB, false));
        p.set(0, 5, 0, Blocks.BRICKS);
        p.set(0, 6, 0, Blocks.LANTERN);
        for (int ahead : new int[] {-1, 1}) for (int across : new int[] {-2, 2}) p.set(ahead, 3, across, hung(Blocks.LANTERN));
        finish(site, p);
    }

    /** The Sandbox: a beach umbrella in red and white over a striped towel, with the bucket and spade left beside it. */
    public static void parasol(Site site, Sculpt s, int x, int f, int z, Direction faces) {
        Spot p = new Spot(s, x, f, z, faces);
        p.floor(Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE);
        for (int ahead = -1; ahead <= 2; ahead++) for (int across = -2; across <= 2; across++) p.set(ahead, -1, across, across % 2 == 0 ? Blocks.LIGHT_BLUE_WOOL : Blocks.WHITE_WOOL);
        for (int up = 0; up <= 5; up++) p.set(-2, up, 0, Blocks.STRIPPED_BIRCH_LOG);
        // Eight gores, wide enough that the pole stands under its back half.
        for (int dome = 0; dome < 2; dome++) for (int ahead = -4; ahead <= 2; ahead++) for (int across = -3; across <= 3; across++) {
            double far = Math.hypot(ahead + 1, across);
            if (far > (dome == 0 ? 3.4 : 2.0)) continue;
            boolean red = Math.floorMod((int) Math.floor(Math.atan2(across, ahead + 1 + 0.001) / (Math.PI / 4)), 2) == 0;
            p.set(ahead, 5 + dome, across, red ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
        }
        p.set(-1, 7, 0, Blocks.YELLOW_WOOL);
        p.set(-2, 0, 2, Blocks.CAULDRON);
        p.set(-2, 0, -2, Blocks.BIRCH_FENCE);
        p.set(-2, 1, -2, Blocks.BIRCH_FENCE);
        p.set(-2, 2, -2, Sculpt.slab(Blocks.RED_SANDSTONE_SLAB, false));
        for (int across : new int[] {-2, 2}) p.set(-1, 0, across, Blocks.LANTERN);
        finish(site, p);
    }

    /** Fine Print: a folded sheet of paper stood up as a roof, a red ribbon bookmark down its back, paper lanterns on the posts. */
    public static void bookmark(Site site, Sculpt s, int x, int f, int z, Direction faces) {
        Spot p = new Spot(s, x, f, z, faces);
        p.floor(PaperBlocks.CARD_PALE.get(), PaperBlocks.BAND.get(), PaperBlocks.CARD.get());
        Direction side = faces.getClockWise();
        for (int ahead : new int[] {-2, 2}) for (int across : new int[] {-2, 2}) {
            for (int up = 0; up <= 2; up++) p.set(ahead, up, across, Blocks.BIRCH_FENCE);
            p.set(ahead, 3, across, PaperBlocks.LANTERN.get());
        }
        // The fold: up from both sides to a ridge.
        for (int ahead = -2; ahead <= 2; ahead++) {
            for (int across = 1; across <= 2; across++) {
                p.set(ahead, 6 - across, across, Sculpt.stairs(Blocks.QUARTZ_STAIRS, side.getOpposite(), false));
                p.set(ahead, 6 - across, -across, Sculpt.stairs(Blocks.QUARTZ_STAIRS, side, false));
            }
            p.set(ahead, 5, 0, Blocks.SMOOTH_QUARTZ);
            p.set(ahead, 6, 0, Blocks.RED_WOOL);
        }
        for (int up = 0; up <= 4; up++) p.set(-2, up, 0, up == 0 ? Blocks.RED_CARPET : Blocks.RED_WOOL);
        p.set(-2, 0, -1, PaperBlocks.CARD_BLACK.get());
        p.set(-2, 0, 1, PaperBlocks.CARD_BLACK.get());
        finish(site, p);
    }

    /** The Frontier: a card dealer's awning in red and black, with a wheel of fortune stood up at the back. */
    public static void wheel(Site site, Sculpt s, int x, int f, int z, Direction faces) {
        Spot p = new Spot(s, x, f, z, faces);
        p.floor(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.TERRACOTTA);
        for (int ahead : new int[] {-2, 2}) for (int across : new int[] {-2, 2}) {
            for (int up = 0; up <= 3; up++) p.set(ahead, up, across, Blocks.SPRUCE_FENCE);
        }
        for (int ahead = -2; ahead <= 2; ahead++) for (int across = -2; across <= 2; across++) p.set(ahead, 4, across, across % 2 == 0 ? Blocks.RED_WOOL : Blocks.BLACK_WOOL);
        for (int across = -1; across <= 1; across++) for (int up = 0; up <= 2; up++) {
            p.set(-2, up, across, up == 1 && across == 0 ? Blocks.GOLD_BLOCK : (up + across + 2) % 2 == 0 ? Blocks.BLACK_WOOL : Blocks.OCHRE_FROGLIGHT);
        }
        for (int across : new int[] {-2, 2}) {
            p.set(-1, 0, across, Blocks.BARREL);
            p.set(-1, 1, across, Blocks.LANTERN);
        }
        finish(site, p);
    }

    /** Cold Storage: a shelter cut from packed ice, with a blue ice back and lamps under its roof. */
    public static void icehouse(Site site, Sculpt s, int x, int f, int z, Direction faces) {
        Spot p = new Spot(s, x, f, z, faces);
        p.floor(Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE, Blocks.PACKED_ICE);
        for (int ahead : new int[] {-2, 2}) for (int across : new int[] {-2, 2}) {
            for (int up = 0; up <= 3; up++) p.set(ahead, up, across, Blocks.PACKED_ICE);
        }
        for (int across = -1; across <= 1; across++) for (int up = 0; up <= 2; up++) p.set(-2, up, across, Blocks.BLUE_ICE);
        for (int ahead = -2; ahead <= 2; ahead++) for (int across = -2; across <= 2; across++) p.set(ahead, 4, across, Blocks.SNOW_BLOCK);
        for (int ahead = -1; ahead <= 1; ahead++) for (int across = -1; across <= 1; across++) p.set(ahead, 5, across, Blocks.SNOW_BLOCK);
        for (int ahead : new int[] {-1, 1}) for (int across : new int[] {-2, 2}) p.set(ahead, 3, across, hung(Blocks.SOUL_LANTERN));
        finish(site, p);
    }
}
