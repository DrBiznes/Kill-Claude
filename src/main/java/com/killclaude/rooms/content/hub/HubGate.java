package com.killclaude.rooms.content.hub;

import com.killclaude.physics.rope.RopeLook;
import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The gate (docs/HUB.md §2): a portal frame everybody who ever played knows, as big as nobody ever built one. Claude's inbox
 * stands to its right, where the mail tubes end, and to its left is the yard where he cast the obsidian, with one block left over.
 *
 * <p>Dark until a run is asked for. What fills it then is {@code world/hub/GateLight}'s.
 */
public final class HubGate {
    private static final Plot PLOT = Homestead.plot("gate");
    /** The ground, and the floor of the platform the frame stands on. */
    private static final int G = PLOT.y(), F = G + 2, CX = PLOT.x();
    private static final int Z0 = PLOT.z() - 5, Z1 = PLOT.z() - 3, HALF = 7, HIGH = 22;

    /** The opening, from the floor up, in level coordinates. The light fills it, and nobody has to stand in it. */
    public static final AABB THROUGH = Site.box(CX - HALF, F + 1, Z0 - 1, CX + HALF, F + HIGH, Z1 + 1);
    public static final Vec3 MIDDLE = new Vec3(CX + 0.5, F + 1 + HIGH / 2.0, (Z0 + Z1 + 1) / 2.0);
    public static final double WIDE = HALF * 2 + 1, TALL = HIGH;
    /** Where Claude waits, beside his wall. */
    public static final Vec3 HOST = new Vec3(CX + 4.5, G + 1, PLOT.z() + 8.5);

    /** The bench for those who only watch, with its sign: a click on any of it (watch/Watchers). Across the path from Claude, in everybody's way to the gate. */
    private static final int BX = CX + 7, BZ = PLOT.z() + 14;
    public static final net.minecraft.world.level.levelgen.structure.BoundingBox BENCH = new net.minecraft.world.level.levelgen.structure.BoundingBox(BX - 2, G + 1, BZ, BX + 3, G + 1, BZ);

    /** The inbox's west end, its foot and its front, which faces south. */
    private static final int WX = CX + 6, WZ = PLOT.z() + 6, CARDS = 9;
    /** The middle of the inbox's screen, a little in front of its blocks, and its size. It faces south. */
    public static final Vec3 SCREEN = new Vec3(WX + CARDS / 2.0, G + 5, WZ + 0.03);
    public static final double SCREEN_WIDE = CARDS - 0.3, SCREEN_TALL = 3.7;

    /** Hangs over the west edge of the road, where you come up to the gate and before you stand in front of it, across from the bench. */
    static final BlockPos BELL = new BlockPos(CX - 4, G + 3, PLOT.z() + 15);

    private final Site site;
    private final Sculpt s;
    private final boolean before;

    private HubGate(Site site, boolean before) {
        this.site = site;
        this.s = site.sculpt;
        this.before = before;
    }

    static void build(Site site, boolean before) {
        new HubGate(site, before).make();
    }

    private void make() {
        platform();
        frame();
        wall();
        castingYard();
        bell();
        site.labels.put("host", HOST);
        Lodge.path(s, CX + 0.5, PLOT.z() + 16, CX + 0.5, PLOT.z() + 5, G, 3.6);
        Lodge.path(s, CX + 3, PLOT.z() + 10, WX + 5, WZ + 2, G, 1.8);
        Lodge.path(s, CX - 3, PLOT.z() + 9, CX - 15, PLOT.z() + 3, G, 2.3);
        Lodge.lawn(s, PLOT);
        bench();
        site.camera("gate_out", CX + 0.5, G + 3, PLOT.z() + 30, CX + 0.5, G + 15, Z0).camera("gate_side", CX + 24, G + 14, PLOT.z() + 20, CX, G + 9, Z0).camera("gate_wall", WX + 3, G + 3, WZ + 8, WX + 4.5, G + 4.5, WZ)
                .camera("gate_yard", CX + 1, G + 4, PLOT.z() + 19, CX - 11, G + 2, PLOT.z() + 9).camera("gate_far", CX + 0.5, 122, 30, CX + 0.5, G + 12, Z0);
    }

    private void bench() {
        s.clear(BX - 2, G + 1, BZ - 1, BX + 3, G + 3, BZ);
        Lodge.bench(s, BX, G + 1, BZ, Direction.NORTH);
        s.sign(BX + 3, G + 1, BZ, Direction.SOUTH, "killclaude.watch.sign", 4, "key.use");
    }

    private void platform() {
        Mix stone = (x, y, z, seed, depth) -> {
            // Where the frame has stood for years the stone has turned, as it does round a portal in the wild.
            double near = Math.hypot(x - CX, (z - Z0 - 1) * 1.6);
            double turned = Noise.at(seed + 1301, x / 3.0, y / 3.0, z / 3.0);
            if (near < 13 && turned > 0.72 - (13 - near) * 0.012) return (turned > 0.86 ? Blocks.CRIMSON_NYLIUM : Blocks.NETHERRACK).defaultBlockState();
            return Lodge.BRICK.at(x, y, z, seed, depth);
        };
        s.fill(Sdf.slabRound(CX - 14, G - 1, PLOT.z() - 11, CX + 14, F, PLOT.z() + 2, 5), stone);
        s.fill(Sdf.slabRound(CX - 13, F, PLOT.z() - 10, CX + 13, F, PLOT.z() + 1, 4.5), stone);
        s.carve(Sdf.slabRound(CX - 14, F + 1, PLOT.z() - 11, CX + 14, F + HIGH + 8, PLOT.z() + 2, 5));
        s.flight(CX - 6, G + 1, PLOT.z() + 4, Direction.NORTH, 13, 2, Blocks.STONE_BRICK_STAIRS, Lodge.BRICK);
        for (int side : new int[] {-1, 1}) {
            for (int z : new int[] {PLOT.z() + 3, PLOT.z() + 4}) s.box(CX + side * 7 + (side > 0 ? 0 : 0), G + 1, z, CX + side * 7, F, z, Lodge.BRICK);
            brazier(CX + side * 7, F + 1, PLOT.z() + 3);
            brazier(CX + side * 12, F + 1, PLOT.z() - 1);
        }
        for (int side : new int[] {-1, 1}) for (int z = PLOT.z() - 6; z <= PLOT.z() - 3; z++) s.set(CX + side * 13, F + 1, z, Blocks.STONE_BRICK_WALL);
        s.box(CX - 7, F + 1, PLOT.z() - 11, CX + 7, F + 1, PLOT.z() - 11, Sculpt.AIR);
    }

    private void brazier(int x, int y, int z) {
        s.set(x, y, z, Blocks.CHISELED_STONE_BRICKS);
        s.set(x, y + 1, z, Blocks.STONE_BRICK_WALL);
        s.set(x, y + 2, z, Blocks.HAY_BLOCK);
        s.set(x, y + 3, z, Blocks.CAMPFIRE);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            s.set(x + d.getStepX(), y + 2, z + d.getStepZ(), facing(Blocks.SPRUCE_TRAPDOOR, d).setValue(BlockStateProperties.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
        }
    }

    private void frame() {
        Mix obsidian = (x, y, z, seed, depth) -> (Noise.at(seed + 1302, x / 2.2, y / 2.2, z / 2.2) > 0.8 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState();
        s.box(CX - HALF - 3, F - 2, Z0, CX + HALF + 3, F + HIGH + 3, Z1, obsidian);
        s.clear(CX - HALF, F + 1, Z0, CX + HALF, F + HIGH, Z1);
        // Big corners and a step in every beam, so that it is a made thing and not a box.
        for (int side : new int[] {-1, 1}) {
            int in = CX + side * HALF, out = CX + side * (HALF + 3);
            for (int k = 0; k < 3; k++) {
                s.box(in, F + HIGH - k, Z0, in - side * (2 - k), F + HIGH - k, Z1, obsidian);
                for (int z = Z0; z <= Z1; z++) if (k == 0) s.set(in, F + 1, z, obsidian);
            }
            s.box(out, F + 1, Z0 - 1, in + side, F + 3, Z1 + 1, obsidian);
            s.box(out, F + HIGH + 1, Z0 - 1, in, F + HIGH + 4, Z1 + 1, obsidian);
            s.box(out + side, F + 1, Z0, out + side, F + 6, Z1, obsidian);
            s.box(out + side, F + HIGH - 3, Z0, out + side, F + HIGH + 3, Z1, obsidian);
            // Clamps, the way a ruined one has its gold.
            for (int y : new int[] {F + 9, F + 15}) s.box(out + side, y, Z0 - 1, in + side, y, Z1 + 1, (x, py, z, seed, depth) -> (x == out + side || z < Z0 || z > Z1 ? Blocks.WAXED_CUT_COPPER : Blocks.OBSIDIAN).defaultBlockState());
        }
        s.box(CX - 2, F + HIGH + 1, Z0 - 1, CX + 2, F + HIGH + 5, Z1 + 1, obsidian);
        s.box(CX - 1, F + HIGH + 2, Z1 + 2, CX + 1, F + HIGH + 4, Z1 + 2, Blocks.WAXED_COPPER_BLOCK);
        s.set(CX, F + HIGH + 3, Z1 + 2, Blocks.WAXED_COPPER_BULB.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        // Chains from the upper clamps to the platform: it is very heavy, and he is careful.
        for (int side : new int[] {-1, 1}) {
            s.rope(new Vec3(CX + 0.5 + side * 11, F + 14.5, Z1 + 2.5), new Vec3(CX + 0.5 + side * 13, F + 1.5, PLOT.z() + 0.5), 1.2, RopeLook.HEAVY_CHAIN);
        }
        // One corner was never quite closed. It has a flat gray plug, or a mend you are meant to see.
        s.box(CX + HALF + 1, F + HIGH + 3, Z1 + 1, CX + HALF + 3, F + HIGH + 4, Z1 + 1, before ? Blocks.GRAY_CONCRETE : Blocks.WAXED_CUT_COPPER);
    }

    /**
     * Claude's inbox, where the mail tubes end: a screen as wide as the old wall, on which what people ask him arrives and he answers
     * (drawn by {@code world/hub/gate/client/Inbox}), and under it the cards he pinned up. The first card is the one he hands you.
     */
    private void wall() {
        int x1 = WX + CARDS - 1, y = G + 1, mid = WX + CARDS / 2, back = WZ - 1;
        s.clear(WX - 2, y, back - 1, x1 + 2, y + 10, WZ + 1);
        s.box(WX - 1, G, back, x1 + 1, G, WZ, Lodge.FOOT);
        s.box(WX, y, back, x1, y, back, Lodge.FOOT);
        s.box(WX, y + 1, back, x1, y + 1, back, Blocks.STRIPPED_SPRUCE_WOOD);
        // What the screen is drawn on. Dark also from behind and for whoever is too far off to be shown it.
        s.box(WX, y + 2, back, x1, y + 5, back, Blocks.BLACK_CONCRETE);
        for (int x : new int[] {WX - 1, x1 + 1}) {
            s.set(x, y, back, Lodge.FOOT);
            s.box(x, y + 1, back, x, y + 6, back, Lodge.POST);
            s.set(x, y + 4, WZ, Blocks.SPRUCE_FENCE);
            s.set(x, y + 5, WZ, Blocks.LANTERN);
        }
        s.box(WX, y + 6, back, x1, y + 6, back, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        // A small roof: a screen and rain.
        for (int x = WX - 2; x <= x1 + 2; x++) {
            s.set(x, y + 7, WZ + 1, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
            s.set(x, y + 7, WZ, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, Direction.NORTH, false));
            s.set(x, y + 8, back, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
            s.set(x, y + 7, back, Blocks.WAXED_CUT_COPPER);
            s.set(x, y + 7, back - 1, stairs(Blocks.WAXED_CUT_COPPER_STAIRS, Direction.SOUTH, false));
        }
        // The mail comes down into a funnel on the ridge, and what he has answered goes out by the aerials. He isn't sure they do anything.
        s.set(mid, y + 8, back, Blocks.WAXED_COPPER_BLOCK);
        s.set(mid, y + 9, back, Blocks.HOPPER);
        for (int x : new int[] {WX - 1, x1 + 1}) {
            s.set(x, y + 8, back, Blocks.WAXED_CUT_COPPER);
            s.set(x, y + 9, back, Blocks.LIGHTNING_ROD);
        }
        for (int x : new int[] {mid - 3, mid + 3}) s.set(x, y + 6, back, Blocks.WAXED_COPPER_BULB.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        // The ones he built, pinned up at eye level.
        for (int i = 0; i < CARDS; i++) s.wallSign(WX + i, y + 1, WZ, Direction.SOUTH, "killclaude.hub.card." + (i + 1), 4);
        // Somebody has to sort them.
        s.set(x1 + 1, y, WZ + 2, Blocks.CARTOGRAPHY_TABLE);
        s.set(x1 + 1, y, WZ + 1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
    }

    /** Ring it and Claude comes running. One post with an arm: between the road and the casting yard there is no room for more. */
    private void bell() {
        int x = BELL.getX(), y = G + 1, z = BELL.getZ(), post = x - 1;
        s.clear(post, y, z - 1, x + 1, y + 5, z + 1);
        s.box(post, G - 1, z, post, G, z, Lodge.FOOT);
        s.box(post, y, z, post, y + 3, z, Lodge.POST);
        s.set(x, y + 3, z, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int px = post - 1; px <= x + 1; px++) s.set(px, y + 4, z, slab(Blocks.WAXED_CUT_COPPER_SLAB, false));
        s.set(x, BELL.getY(), z, Blocks.BELL.defaultBlockState().setValue(BlockStateProperties.BELL_ATTACHMENT, BellAttachType.CEILING).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        s.wallSign(post, y + 1, z + 1, Direction.SOUTH, "killclaude.hub.bell", 4);
        site.camera("gate_bell", x + 3, G + 3, z + 7, x, G + 3, z);
    }

    /** Where the mail's thin pipe ends (docs/HUB.md §3): over the funnel on the ridge of the inbox's roof. */
    static BlockPos cardsArrive() {
        return new BlockPos(WX + CARDS / 2, G + 11, WZ - 1);
    }

    /** Water over lava, bucket by bucket. South of the way that goes up to the ledge, which must stay clear. */
    private void castingYard() {
        int x = CX - 12, z = PLOT.z() + 11, y = G + 1;
        s.clear(x - 1, y, z - 1, x + 6, y + 6, z + 4);
        s.box(x, G - 1, z, x + 4, G, z + 3, Lodge.FOOT);
        s.box(x, y, z, x + 4, y, z + 3, Blocks.STONE_BRICKS);
        s.box(x + 1, y, z + 1, x + 3, y, z + 2, Blocks.LAVA_CAULDRON);
        s.box(x + 1, y, z + 1, x + 1, y, z + 2, Blocks.OBSIDIAN);
        for (int px : new int[] {x, x + 4}) s.box(px, y + 1, z, px, y + 4, z, Lodge.POST);
        s.box(x, y + 5, z, x + 4, y + 5, z, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        for (int k = 1; k <= 2; k++) s.set(x + 2, y + 5 - k, z, Blocks.CHAIN);
        s.set(x + 2, y + 2, z, Blocks.OBSIDIAN);
        s.set(x + 5, y, z + 2, Blocks.CRAFTING_TABLE);
        s.set(x + 5, y, z + 1, facing(Blocks.CHEST, Direction.EAST));
        s.set(x - 1, y, z + 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        s.chat(x + 5, y, z + 4, "killclaude.hub." + (before ? "before" : "after") + ".sign.obsidian");
    }
}
