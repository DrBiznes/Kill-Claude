package com.killclaude.rooms.content.branches.finders_keepers;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The scales of Finders Keepers (docs/layers/cache/README.md §7c): nine lost things, and one of them is only brass and weighs less. A hit
 * sends a thing from the counter to the left pan, to the right pan and back. The scales work twice. Whoever then leaves one thing alone on a
 * pan and rings the bell hands that one in. The wrong one, and another is the brass one. Server thread only.
 */
public final class LostScales {
    static final int THINGS = 9, WEIGHINGS = 2;
    private static final int COUNTER = 0, ROOM = 4, DROP = 1;
    private static final int COUNTER_X = 8, FIRST_Z = 164, PAN_X = -8, LEFT_Z = 172, RIGHT_Z = 163, PAN_Y = 3;
    /** So that they can be told apart, and nothing about them tells which is brass. */
    private static final List<Block> CARPETS = List.of(Blocks.WHITE_CARPET, Blocks.ORANGE_CARPET, Blocks.MAGENTA_CARPET, Blocks.LIGHT_BLUE_CARPET, Blocks.LIME_CARPET,
            Blocks.PINK_CARPET, Blocks.GRAY_CARPET, Blocks.BLUE_CARPET, Blocks.RED_CARPET);
    private static final BlockPos HANDLE = new BlockPos(-6, 2, 168), BELL = new BlockPos(4, 2, 175);
    private static final String DOOR = "scales_out";
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final LiveSite live;
    /** Where each thing is: 0 on the counter, 1 on the left pan, 2 on the right. And its place there. */
    private final int[] on = new int[THINGS], place = new int[THINGS];
    private int brass, used;
    /** Below 0 the left pan is up. */
    private int tilt;

    private LostScales(LiveSite live) {
        this.live = live;
        brass = live.level.random.nextInt(THINGS);
    }

    public static LostScales of(LiveSite live) {
        return (LostScales) live.memory().get("lost_scales");
    }

    // ---- The rules ---------------------------------------------------------------------------------------

    /** Which side goes down: -1 the right, 1 the left, 0 neither. */
    static int weigh(int[] on, int brass) {
        int left = 0, right = 0;
        for (int i = 0; i < THINGS; i++) {
            int weight = i == brass ? 9 : 10;
            if (on[i] == 1) left += weight;
            if (on[i] == 2) right += weight;
        }
        return Integer.compare(left, right);
    }

    // ---- The room ----------------------------------------------------------------------------------------

    static void build(Site site, Sculpt s) {
        s.box(COUNTER_X, 1, FIRST_Z - 1, COUNTER_X, 1, FIRST_Z + THINGS, Blocks.DARK_OAK_PLANKS);
        for (int i = 0; i < THINGS; i++) {
            put(s, new BlockPos(COUNTER_X, 2, FIRST_Z + i), Blocks.GOLD_BLOCK.defaultBlockState());
            put(s, new BlockPos(COUNTER_X, 3, FIRST_Z + i), CARPETS.get(i).defaultBlockState());
        }
        // The post, the beam and two pans on chains.
        s.box(-8, 1, 168, -7, 8, 168, Blocks.WAXED_CUT_COPPER);
        s.box(-8, 8, RIGHT_Z, -7, 8, LEFT_Z + 1, Blocks.WAXED_COPPER_BLOCK);
        for (int pan = 1; pan <= 2; pan++) pan(pan, 0, (at, block) -> put(s, at, block));
        s.set(HANDLE.getX(), 1, HANDLE.getZ(), Blocks.WAXED_COPPER_BLOCK);
        put(s, HANDLE, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        for (int i = 0; i < WEIGHINGS; i++) put(s, lamp(i), bulb(true));
        s.set(BELL.getX(), 1, BELL.getZ(), Blocks.DARK_OAK_PLANKS);
        put(s, BELL, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR).setValue(BellBlock.FACING, Direction.NORTH));
        s.sign(5, 1, FIRST_Z - 1, Direction.NORTH, "killclaude.sign.finders_keepers.scales", 4);

        site.interacts.add(new Site.Interact("scales_weigh", HANDLE, (live, player) -> of(live).weigh()));
        site.interacts.add(new Site.Interact("scales_bell", BELL, (live, player) -> of(live).handIn()));
        for (int i = 0; i < THINGS; i++) {
            BlockPos at = new BlockPos(COUNTER_X, 2, FIRST_Z + i);
            site.interacts.add(new Site.Interact("scales_thing_" + i, at, (live, player) -> of(live).hit(at)));
        }
        site.onSetup.add(live -> {
            live.memory().put("lost_scales", new LostScales(live));
            if (live.facts().has(FindersKeepers.ID, "scales")) live.openDoor(DOOR);
            // The things on the pans move up and down with them.
            for (int pan = 1; pan <= 2; pan++) for (int slot = 0; slot < ROOM; slot++) for (int tilt = -DROP; tilt <= DROP; tilt++) {
                BlockPos at = slot(pan, slot, tilt);
                live.onClick(at, player -> of(live).hit(at));
            }
        });
    }

    private static void put(Sculpt s, BlockPos at, BlockState block) {
        s.set(at.getX(), at.getY(), at.getZ(), block);
    }

    private static BlockState bulb(boolean lit) {
        return Blocks.WAXED_COPPER_BULB.defaultBlockState().setValue(CopperBulbBlock.LIT, lit);
    }

    private static BlockPos lamp(int nth) {
        return new BlockPos(-6, 5, 167 + 2 * nth);
    }

    /** How far a pan hangs from its place: the light one goes up, the heavy one down. */
    private static int lift(int pan, int tilt) {
        return pan == 1 ? -tilt : tilt;
    }

    /** Where a thing stands on a pan. */
    private static BlockPos slot(int pan, int slot, int tilt) {
        return new BlockPos(PAN_X + slot % 2, PAN_Y + lift(pan, tilt), (pan == 1 ? LEFT_Z : RIGHT_Z) + slot / 2);
    }

    private static void pan(int pan, int tilt, java.util.function.BiConsumer<BlockPos, BlockState> put) {
        int z = pan == 1 ? LEFT_Z : RIGHT_Z, y = PAN_Y - 1 + lift(pan, tilt);
        for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) {
            for (int up = PAN_Y - 1 - DROP; up <= 7; up++) {
                BlockPos at = new BlockPos(PAN_X + dx, up, z + dz);
                put.accept(at, up == y ? Blocks.WAXED_CUT_COPPER.defaultBlockState() : up > y + 2 ? Blocks.CHAIN.defaultBlockState() : AIR);
            }
        }
    }

    // ---- In a run ----------------------------------------------------------------------------------------

    private BlockPos at(int thing) {
        return on[thing] == COUNTER ? new BlockPos(COUNTER_X, 2, FIRST_Z + thing) : slot(on[thing], place[thing], tilt);
    }

    private void show(int thing, boolean there) {
        BlockPos at = at(thing);
        live.set(at.above(), there ? CARPETS.get(thing).defaultBlockState() : AIR);
        live.set(at, there ? Blocks.GOLD_BLOCK.defaultBlockState() : AIR);
    }

    private void hit(BlockPos where) {
        if (live.facts().has(FindersKeepers.ID, "scales")) return;
        for (int thing = 0; thing < THINGS; thing++) if (at(thing).equals(where)) {
            show(thing, false);
            do on[thing] = (on[thing] + 1) % 3; while (on[thing] != COUNTER && !seat(thing));
            show(thing, true);
            live.sound(at(thing), SoundEvents.COPPER_PLACE, 1, 1.2f);
            level();
            return;
        }
    }

    /** The first free place on the pan it goes to. */
    private boolean seat(int thing) {
        boolean[] taken = new boolean[ROOM];
        for (int i = 0; i < THINGS; i++) if (i != thing && on[i] == on[thing]) taken[place[i]] = true;
        for (int slot = 0; slot < ROOM; slot++) if (!taken[slot]) {
            place[thing] = slot;
            return true;
        }
        return false;
    }

    /** Between two weighings the pans hang level. */
    private void level() {
        if (tilt != 0) tip(0);
    }

    private void tip(int to) {
        for (int i = 0; i < THINGS; i++) if (on[i] != COUNTER) show(i, false);
        tilt = to;
        for (int pan = 1; pan <= 2; pan++) pan(pan, to, live::set);
        for (int i = 0; i < THINGS; i++) if (on[i] != COUNTER) show(i, true);
    }

    private void weigh() {
        boolean empty = Arrays.stream(on).allMatch(where -> where == COUNTER);
        if (empty || used >= WEIGHINGS || live.facts().has(FindersKeepers.ID, "scales")) {
            live.sound(HANDLE, SoundEvents.COPPER_HIT, 1, 0.6f);
            return;
        }
        live.set(lamp(WEIGHINGS - 1 - used), bulb(false));
        used++;
        tip(weigh(on, brass));
        live.sound(HANDLE, tilt == 0 ? SoundEvents.COPPER_PLACE : SoundEvents.ANVIL_LAND, 0.8f, tilt == 0 ? 0.8f : 1.4f);
    }

    /** One thing alone on the pans is handed in. */
    private void handIn() {
        live.sound(BELL, SoundEvents.BELL_BLOCK, 1.4f, 1.6f);
        int[] out = java.util.stream.IntStream.range(0, THINGS).filter(i -> on[i] != COUNTER).toArray();
        if (out.length != 1 || live.facts().has(FindersKeepers.ID, "scales")) return;
        if (out[0] == brass) {
            live.facts().mark(FindersKeepers.ID, "scales");
            live.set(at(brass), Blocks.WAXED_COPPER_BLOCK.defaultBlockState());
            live.sound(BELL, SoundEvents.PLAYER_LEVELUP, 1, 1.2f);
            live.openDoor(DOOR);
            return;
        }
        live.sound(BELL, SoundEvents.VILLAGER_NO, 1.2f, 0.9f);
        level();
        show(out[0], false);
        on[out[0]] = COUNTER;
        show(out[0], true);
        brass = live.level.random.nextInt(THINGS);
        used = 0;
        for (int i = 0; i < WEIGHINGS; i++) live.set(lamp(i), bulb(true));
    }

    // ---- For the robot -----------------------------------------------------------------------------------

    public BlockPos where(int thing) {
        return at(thing);
    }

    public int side(int thing) {
        return on[thing];
    }

    /** Which pan is down: 1 the left, 2 the right, 0 neither. */
    public int down() {
        return tilt == 0 ? 0 : tilt > 0 ? 1 : 2;
    }

    public static BlockPos handle() {
        return HANDLE;
    }

    public static BlockPos bell() {
        return BELL;
    }
}
