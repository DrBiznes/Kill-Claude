package com.killclaude.rooms.content.frontier.hidden.last_call;

import com.killclaude.physics.SableBridge;
import com.killclaude.enemy.boss.PlayerPianoEntity;
import com.killclaude.enemy.EnemyEntities;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.Tag;
import com.killclaude.items.tool.Tool;
import com.killclaude.physics.PhysicsModule;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.HeldPlates;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Space;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Last Call, a hidden branch of The Frontier (README §5c): a bar-room brawl. Through the saloon's doors, and it is larger inside.
 * A simple fight, three rooms, a stockroom and a last one, and the one twist is what you fight with: Tool Use, lent at the door.
 *
 * <p>What can be thrown is the kegs, which are the game's crates, and the chairs. The stockroom is the branch's puzzle: a keg's
 * weight on a brass plate holds the bar's shutter up, and the plates are a block up, where only Tool Use puts a keg. The Player Piano asks
 * for the same in its last round, over its own top ({@link #room}).
 */
public final class LastCall {
    private LastCall() {}

    public static final String ID = "last_call";
    /** Agreed with the other worlds' threads (2026-12-28). */
    static final BlockPos ORIGIN = new BlockPos(2048, 112, 384);
    private static final BlockPos BUTTON = new BlockPos(-4, 2, 6);
    /** The floor everywhere. */
    private static final int F = 1;
    /** The middle of the last room, and the two brass plates beside its stage: {x, z}. */
    private static final int CZ = 212;
    private static final int[][] PEDALS = {{-9, CZ + 6}, {9, CZ + 6}};
    private static final int KEGS = 6;
    /** The stockroom's plates, each a block up, as the piano's are: {x, z}. */
    private static final int[][] TREADLES = {{-6, 158}, {6, 158}};
    /** The locker's plate, across the room from it: {x, z}. */
    private static final int[] LOCKER = {-6, 147};
    /** The locker's front: seen through from the door, and nothing is grabbed through it. */
    private static final BlockState BARS = Blocks.IRON_BARS.defaultBlockState().setValue(BlockStateProperties.NORTH, true).setValue(BlockStateProperties.SOUTH, true);
    /** The brass that joins a plate to what it works. */
    private static final BlockState BRASS = Blocks.GOLD_BLOCK.defaultBlockState();
    /** What the bar is shut with, here and over the piano. */
    private static final BlockState SHUTTER = Blocks.WAXED_COPPER_GRATE.defaultBlockState();
    /** For the playground: where a practice run of this branch begins, if it starts before {@link #practiseUntil}. 0 is as always. */
    private static int practiseWave;
    private static boolean practiseStock;
    private static long practiseUntil;

    /** The practice run that is started next, within two minutes, begins in the stockroom or with the piano in this round. */
    static void practise(int wave, boolean stock) {
        practiseWave = wave;
        practiseStock = stock;
        practiseUntil = System.currentTimeMillis() + 120_000;
    }

    private static boolean asked() {
        return System.currentTimeMillis() < practiseUntil;
    }

    /** Dark boards, a green baize band and brass lamps. Plain: a hidden branch has to be read, not admired (ROOM_KIT §3c). */
    public static final Look SALOON = new Look() {
        {
            base = under = Mix.of(Blocks.DARK_OAK_PLANKS);
            body = Mix.of(Blocks.SPRUCE_PLANKS);
            course = frieze = Mix.of(Blocks.GREEN_TERRACOTTA);
            pier = Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD);
            floor = (x, y, z, seed, depth) -> (Math.floorMod(x, 5) == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS).defaultBlockState();
            border = dark = Mix.of(Blocks.DARK_OAK_PLANKS);
            rim = Mix.of(Blocks.CUT_COPPER);
            fill = Mix.of(Blocks.SPRUCE_PLANKS);
            ceiling = roof = cover = Mix.of(Blocks.DARK_OAK_PLANKS);
            light = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            beam = shaft = jamb = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
            foot = head = frame = stand = Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState();
            step = stair = Blocks.SPRUCE_STAIRS;
            slab = Blocks.SPRUCE_SLAB;
        }

        @Override
        public net.minecraft.world.level.block.state.BlockState post(int bay, int v, int down) {
            return v % storey == 4 && down > 2 ? light : shaft;
        }
    };

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0x1A57CA11L);
        site.mapInside = true;
        site.biome = Biomes.BADLANDS;
        Sculpt s = site.sculpt;
        s.look = SALOON;
        Halls.lobby(site, s, 0, 0, F, Direction.SOUTH, null);
        pedestal(site, s);
        bar(site, s);
        balcony(site, s);
        cardRoom(site, s);
        stockroom(site, s);
        porch(site, s);
        lastRoom(site, s);
        Halls.corridor(s, 0, 9, 0, 19, F);
        Halls.corridor(s, 0, 51, 0, 59, F);
        Halls.corridor(s, 0, 93, 0, 101, F);
        Halls.corridor(s, 0, 133, 0, 139, F);
        Halls.corridor(s, 0, 167, 0, 173, F);
        Halls.corridor(s, 0, 187, 0, 193, F);
        Halls.corridor(s, 0, 231, 0, 239, F);
        Halls.woolRoom(site, s, ID, 0, 249, F, Direction.NORTH);
        // The stockroom's shutter, in the mouth of the way on, so that the porch is seen through it. After the corridor it stands in.
        site.door("stock_out", -2, F, 167, 2, F + 4, 167, SHUTTER, true);
        Halls.gate(site, s, "tool_out", 0, F, 12, Direction.SOUTH, true);
        Halls.gate(site, s, "bar_in", 0, F, 17, Direction.SOUTH, false);
        Halls.gate(site, s, "bar_out", 0, F, 55, Direction.SOUTH, true);
        Halls.gate(site, s, "balcony_in", 0, F, 57, Direction.SOUTH, false);
        Halls.gate(site, s, "balcony_out", 0, F, 97, Direction.SOUTH, true);
        Halls.gate(site, s, "cards_in", 0, F, 99, Direction.SOUTH, false);
        Halls.gate(site, s, "cards_out", 0, F, 136, Direction.SOUTH, true);
        Halls.gate(site, s, "piano_in", 0, F, 190, Direction.SOUTH, false);
        Halls.gate(site, s, "piano_out", 0, F, 235, Direction.SOUTH, true);
        int[][] mouths = {{20, 0}, {50, 1}, {60, 0}, {92, 1}, {102, 0}, {132, 1}, {140, 0}, {166, 1}, {174, 0}, {186, 1}};
        for (int[] m : mouths) Halls.mouth(s, 0, F, m[0], m[1] == 0 ? Direction.SOUTH : Direction.NORTH);
        site.camera("lobby", -6, 5, -4, 2, 2, 8).camera("bar", -12, 8, 22, 6, 2, 44).camera("bar_back", 11, 7, 48, -6, 2, 26).camera("balcony", -12, 9, 62, 6, 5, 88)
                .camera("gallery", 10, 11, 90, -4, 3, 68).camera("cards", -12, 8, 104, 6, 2, 126).camera("stock", -10, 8, 142, 5, 2, 162).camera("stock_back", 9, 7, 164, -6, 3, 146)
                .camera("porch", -6, 5, 175, 2, 2, 184).camera("piano", -8, 10, 200, 4, 2, 220).camera("stage", 0, 6, CZ - 2, 0, 5, CZ + 12).camera("wool", 6, 5, 241, -2, 2, 250);
        site.hints(ID)
                .step("tool", live -> !live.facts().has("progress", "tool"))
                .step("bar", live -> !live.isCleared("bar"))
                .step("balcony", live -> !live.isCleared("balcony"))
                .step("cards", live -> !live.isCleared("cards"))
                .step("stock", live -> !live.facts().has(HeldPlates.FACT, "treadle_0") && !live.fighting("piano") && !live.isCleared("piano") && !live.memory().containsKey("practise"))
                .step("boss", live -> !live.isCleared("piano"))
                .step("wool", live -> true);
        return site;
    }

    // ---- The tool -------------------------------------------------------------------------------

    /** Tool Use on a stand in the lobby. Pressing its button lends it to the whole party and opens the way. */
    private static void pedestal(Site site, Sculpt s) {
        s.fill(Sdf.cylinder(-3.5, 6.5, 1.8, 0, 0), s.look.dark);
        s.set(-4, 0, 6, s.look.light);
        s.set(-4, 1, 6, s.look.stand);
        s.set(BUTTON.getX(), BUTTON.getY(), BUTTON.getZ(), Sculpt.facing(Blocks.POLISHED_BLACKSTONE_BUTTON, Direction.NORTH).setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        site.onSetup.add(live -> {
            if (live.facts().has("progress", "tool")) {
                live.openDoor("tool_out");
                return;
            }
            live.label("tool", Component.translatable("item.killclaude.tool_use"), 0xFFFFFF, new Vec3(-3.5, 4.1, 6.5));
            live.show("tool", new ItemStack(PhysicsModule.TOOL_USE.get()), new Vec3(-3.5, 3.1, 6.5));
        });
        site.interacts.add(new Site.Interact("tool", BUTTON, (live, player) -> take(live)));
        // Someone who joined late, and whoever starts at the last room.
        site.sensors.add(new Site.Sensor("tool_again", box(-6, F, 20, 6, F + 4, 25), true, 1e9, LastCall::take, null));
        site.sensors.add(new Site.Sensor("tool_porch", box(-8, F, 174, 8, F + 5, 186), true, 1e9, live -> {
            take(live);
            // Practice begins past the first three rooms, and nobody is told to win them.
            if (live.memory().containsKey("practise")) List.of("bar", "balcony", "cards").forEach(live::skip);
            toStock(live);
        }, null));
        site.lendTool(Tool.TOOL_USE, "tool");
    }

    private static void take(LiveSite live) {
        if (!live.facts().mark("progress", "tool")) return;
        live.hide("tool");
        live.openDoor("tool_out");
        live.sound(BUTTON, SoundEvents.BEACON_ACTIVATE, 1.4f, 1.4f);
    }

    // ---- The rooms ------------------------------------------------------------------------------

    /** 1. The bar: a long counter down one side, kegs standing about, and a crowd of small ones. */
    private static void bar(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-14, F, 20, 14, F + 10, 50, 2), null, F, Space.Bays.STRAIGHT);
        // The counter, its brass rail, and the shelves behind it.
        s.box(-9, F, 25, -9, F, 45, Blocks.STRIPPED_DARK_OAK_WOOD);
        s.box(-9, F + 1, 25, -9, F + 1, 45, Sculpt.slab(Blocks.DARK_OAK_SLAB, false));
        for (int z = 25; z <= 45; z += 2) s.set(-8, F, z, Blocks.SPRUCE_FENCE);
        for (int y = F + 2; y <= F + 6; y += 2) s.box(-13, y, 26, -13, y, 44, Sculpt.slab(Blocks.SPRUCE_SLAB, true));
        for (int z = 26; z <= 44; z += 3) s.set(-13, F + 3, z, (z / 3 & 1) == 0 ? Blocks.GREEN_STAINED_GLASS : Blocks.BROWN_STAINED_GLASS);
        s.box(-13, F + 4, 31, -13, F + 5, 39, Blocks.GLASS);
        int[][] kegs = {{-6, 23}, {-5, 30}, {-6, 38}, {-5, 46}, {2, 26}, {7, 32}, {3, 40}, {9, 44}, {10, 24}, {-11, 23}};
        for (int i = 0; i < kegs.length; i++) Halls.crate(site, s, "bar_" + i, kegs[i][0], F, kegs[i][1]);
        // Stools along the counter, chairs at the tables, and the spittoon.
        furniture(site, s, "bar", F, new int[][] {{-7, 27, 3}, {-7, 34, 3}, {-7, 42, 3}, {2, 29, 3}, {8, 29, 1}, {3, 42, 3}, {9, 42, 1}, {-7, 48, -1}});
        // Two round tables to fight round.
        for (int[] at : new int[][] {{5, 29}, {6, 42}}) table(s, at[0], at[1]);
        site.fights.add(new Site.Fight("bar", box(-14, F, 21, 14, F + 5, 50), List.of("bar_in"), List.of("bar_out"),
                List.of(ground(-11, F, 48), ground(11, F, 48), ground(12, F, 36), ground(12, F, 24), ground(0, F, 47), ground(-4, F, 48), ground(6, F, 47), ground(-11, F, 24)),
                15, 3, false, null, null).wave(Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.one(Tag.GROUND, Tag.NORMAL)));
        Halls.reset(site, s, "bar_", 5, F + 1, 20, Direction.SOUTH);
    }

    /** One leg and a top, which nothing can get under. */
    private static void table(Sculpt s, int x, int z) {
        s.set(x, F, z, Blocks.SPRUCE_FENCE);
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 1.6, F + 1, F + 1), Mix.of(Blocks.GREEN_CARPET));
        s.set(x, F + 1, z, Blocks.GREEN_CARPET);
    }

    /** 2. The balcony: a gallery across the far end with something on it that throws down, and stairs up both sides. */
    private static void balcony(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-14, F, 60, 14, F + 13, 92, 2), null, F, Space.Bays.STRAIGHT);
        int up = F + 5;
        // The gallery, on posts, with a rail.
        s.box(-13, up - 1, 84, 13, up - 1, 91, s.look.stand);
        for (int x = -12; x <= 12; x += 6) s.box(x, F, 84, x, up - 2, 84, s.look.shaft);
        for (int x = -13; x <= 13; x++) if (Math.abs(x) > 2) s.set(x, up, 84, Blocks.SPRUCE_FENCE);
        // The way through under it, and stairs up along both walls.
        for (int side : new int[] {-1, 1}) {
            for (int k = 0; k < 5; k++) {
                int z = 79 + k;
                s.box(side * 13, F, z, side * 11, F + k - 1, z, s.look.stand);
                s.box(side * 13, F + k, z, side * 11, F + k, z, Sculpt.stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH, false));
            }
        }
        int[][] kegs = {{-6, 64}, {6, 64}, {-9, 72}, {9, 72}, {0, 70}, {-4, 78}, {4, 78}, {-8, 88}, {8, 88}};
        for (int i = 0; i < kegs.length; i++) Halls.crate(site, s, "balcony_" + i, kegs[i][0], kegs[i][1] > 84 ? up : F, kegs[i][1]);
        Halls.cover(s, -6, F, 74);
        Halls.cover(s, 6, F, 74);
        site.fights.add(new Site.Fight("balcony", box(-14, F, 61, 14, F + 9, 92), List.of("balcony_in"), List.of("balcony_out"),
                List.of(Site.turret(0, up, 88), Site.turret(-10, up, 88), Site.turret(10, up, 88), ground(-11, F, 66), ground(11, F, 66), ground(-5, F, 81), ground(5, F, 81), ground(0, F, 76)),
                18, 3, false, null, null).wave(Asks.one(Tag.SHOOTER), Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.one(Tag.LOBBER), Asks.many(Tag.GROUND, Tag.FODDER)));
        Halls.reset(site, s, "balcony_", 5, F + 1, 60, Direction.SOUTH);
    }

    /** 3. The card room: four tables, and four behind them. */
    private static void cardRoom(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-14, F, 102, 14, F + 9, 132, 2), null, F, Space.Bays.STRAIGHT);
        int[][] tables = {{-7, 110}, {7, 110}, {-7, 124}, {7, 124}};
        for (int[] at : tables) {
            table(s, at[0], at[1]);
            Halls.cover(s, at[0], F, at[1] - 3);
        }
        int[][] kegs = {{0, 106}, {-11, 117}, {11, 117}, {0, 117}, {-3, 128}, {3, 128}, {-11, 105}, {11, 105}};
        for (int i = 0; i < kegs.length; i++) Halls.crate(site, s, "cards_" + i, kegs[i][0], F, kegs[i][1]);
        furniture(site, s, "cards", F, new int[][] {{-10, 110, 3}, {-4, 110, 1}, {4, 110, 3}, {10, 110, 1}, {-10, 124, 3}, {-4, 124, 1}, {4, 124, 3}, {10, 124, 1}});
        site.fights.add(new Site.Fight("cards", box(-14, F, 103, 14, F + 5, 132), List.of("cards_in"), List.of("cards_out"),
                List.of(ground(-7, F, 113), ground(7, F, 113), ground(-7, F, 127), ground(7, F, 127), ground(-12, F, 130), ground(12, F, 130), ground(0, F, 130), ground(0, F, 121)),
                20, 3, false, null, null).wave(Asks.some(4, Tag.GROUND, Tag.NORMAL)).wave(Asks.many(Tag.GROUND, Tag.FODDER), Asks.two(Tag.GROUND, Tag.NORMAL)));
        Halls.reset(site, s, "cards_", 5, F + 1, 102, Direction.SOUTH);
    }

    /**
     * 4. The stockroom, and nobody to fight: last call, and the bar's shutter is down across the way on. Two brass plates before it
     * hold it up for as long as a keg stands on each, and there is one keg. The other is in a locker behind bars, which
     * a third plate opens. So the first keg opens the locker, and the turn is to see that it needn't stay there: once the second
     * is out, it is free. The plates are a block up, so that no keg is pushed onto one.
     */
    private static void stockroom(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-12, F, 140, 12, F + 9, 166, 2), null, F, Space.Bays.STRAIGHT);
        // A cellar's stone floor, which the brass and the kegs stand out against.
        s.box(-11, F - 1, 141, 11, F - 1, 165, Blocks.STONE_BRICKS);
        String[] plates = new String[TREADLES.length];
        for (int i = 0; i < TREADLES.length; i++) {
            int x = TREADLES[i][0], z = TREADLES[i][1], side = Integer.signum(x);
            plates[i] = "treadle_" + i;
            brass(site, s, plates[i], x, z, new int[][] {{x, z + 3, x, 165}, {Math.min(x, side * 2), 165, Math.max(x, side * 2), 165}, {side * 2, 166, side * 2, 166}});
            lamp(s, x, z, F + 6, F + 9);
        }
        Halls.heldDoor(site, "stock_out", Direction.SOUTH, plates);
        // The locker on the left as you come in, with its plate across from it, and the brass between them right in front of whoever comes in.
        int lz = LOCKER[1];
        brass(site, s, "locker_plate", LOCKER[0], lz, new int[][] {{LOCKER[0] + 3, lz, 7, lz}});
        lamp(s, LOCKER[0], lz, F + 6, F + 9);
        s.box(8, F, lz - 2, 12, F + 3, lz + 2, s.look.shaft);
        s.box(9, F, lz - 1, 11, F + 2, lz + 1, Sculpt.AIR);
        s.set(12, F + 2, lz, s.look.light);
        s.box(9, F - 1, lz - 1, 11, F - 1, lz + 1, s.look.light);
        s.box(8, F + 4, lz - 2, 12, F + 4, lz + 2, Sculpt.slab(Blocks.DARK_OAK_SLAB, false));
        site.door("locker", 8, F, lz - 1, 8, F + 2, lz + 1, BARS, true);
        Halls.heldGate(site, "locker", Direction.EAST, 4, "locker_plate");
        Halls.crate(site, s, "stock_0", 0, F, 151);
        Halls.crate(site, s, "stock_1", 10, F, lz + 1);
        shelves(s);
        // Too light for a plate.
        furniture(site, s, "stock", F, new int[][] {{-9, 153, 1}, {9, 153, 3}});
        Halls.reset(site, s, "stock_", 5, F + 1, 140, Direction.SOUTH);
        site.arrival("stock", 0.5, F, 142.5, 0);
    }

    /** Shelves of bottles and jugs along both walls, hay and jugs on the floor under them. Nothing here looks like a keg. */
    private static void shelves(Sculpt s) {
        BlockState[] bottles = {Blocks.GREEN_STAINED_GLASS.defaultBlockState(), Blocks.BROWN_STAINED_GLASS.defaultBlockState(), Blocks.DECORATED_POT.defaultBlockState(), Blocks.ORANGE_STAINED_GLASS.defaultBlockState()};
        for (int[] rack : new int[][] {{-12, 142, 145}, {-12, 151, 163}, {12, 151, 163}}) {
            int x = rack[0], z0 = rack[1], z1 = rack[2];
            for (int y = F + 2; y <= F + 4; y += 2) {
                s.box(x, y, z0, x, y, z1, Sculpt.slab(Blocks.SPRUCE_SLAB, true));
                for (int z = z0; z <= z1; z++) if (Math.floorMod(z * 7 + y, 5) != 0) s.set(x, y + 1, z, bottles[Math.floorMod(z * 3 + y + x, bottles.length)]);
            }
            for (int z = z0; z <= z1; z += 6) s.box(x, F, z, x, F + 4, z, Blocks.STRIPPED_SPRUCE_WOOD);
            for (int z = z0 + 1; z <= z1; z += 3) s.set(x, F, z, z % 2 == 0 ? Blocks.HAY_BLOCK : Blocks.DECORATED_POT);
        }
    }

    /** A held plate a block up with a brass rim, and brass in the floor from it to what it works: {x0, z0, x1, z1} each. All of it lights up while a keg is on it. */
    private static void brass(Site site, Sculpt s, String id, int x, int z, int[][] line) {
        Halls.heldPlate(site, s, id, x, F + 1, z);
        s.box(x - 2, F, z - 2, x + 2, F, z - 2, BRASS);
        s.box(x - 2, F, z + 2, x + 2, F, z + 2, BRASS);
        s.box(x - 2, F, z - 2, x - 2, F, z + 2, BRASS);
        s.box(x + 2, F, z - 2, x + 2, F, z + 2, BRASS);
        for (int[] l : line) s.box(l[0], F - 1, l[1], l[2], F - 1, l[3], BRASS);
        BlockState lit = s.look.light;
        site.stage(id + "_lit", o -> {
            o.box(x - 1, F, z - 1, x + 1, F, z + 1, lit);
            for (int[] l : line) o.box(l[0], F - 1, l[1], l[2], F - 1, l[3], lit);
        });
    }

    /** A lamp on a chain. */
    private static void lamp(Sculpt s, int x, int z, int y, int ceiling) {
        s.box(x, y + 1, z, x, ceiling, z, Blocks.CHAIN);
        s.set(x, y, z, s.look.light);
    }

    /** For the playground: a practice run that was asked to begin in the stockroom goes there from the porch. */
    private static void toStock(LiveSite live) {
        if (!practiseStock || !asked() || !live.memory().containsKey("practise")) return;
        practiseStock = false;
        live.memory().remove("practise");
        Site.Arrival at = live.site.arrivals.get("stock");
        for (net.minecraft.server.level.ServerPlayer player : live.playersHere()) live.run.teleport(player, live.site.world(at.pos()), at.yaw());
    }

    private static void porch(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-8, F, 174, 8, F + 7, 186, 2), null, F, Space.Bays.STRAIGHT);
        site.supply("porch", -7, F, 180, Direction.EAST);
        site.arrival("boss", 0.5, F, 181.5, 0);
    }

    /**
     * Something lighter than a keg that Tool Use can grab and throw: a chair, a stool, a spittoon. It hurts less than a keg and
     * flies as far. Its id begins like the room's kegs, so the room's button puts it back with them.
     */
    private static void loose(Site site, Sculpt s, String id, int x, int y, int z, BlockState what) {
        s.set(x, y, z, what);
        site.body(new Site.Body(id, new BlockPos(x, y, z), new BlockPos(x, y, z), 0.3, null, null, null));
    }

    /** Chairs and stools round a room: {x, z, which way a chair's back is}. */
    private static void furniture(Site site, Sculpt s, String room, int y, int[][] at) {
        Direction[] backs = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (int i = 0; i < at.length; i++) {
            BlockState what = at[i][2] < 0 ? Blocks.CAULDRON.defaultBlockState() : Sculpt.facing(i % 2 == 0 ? Blocks.SPRUCE_STAIRS : Blocks.DARK_OAK_STAIRS, backs[at[i][2]]);
            loose(site, s, room + "_chair_" + i, at[i][0], y, at[i][1], what);
        }
    }

    /**
     * 5. The Player Piano on its stage, six kegs to throw into its top, and a brass plate either side of the stage. In its last
     * round the shutter comes down over its top, and the plates hold it up as the stockroom's did.
     */
    private static void lastRoom(Site site, Sculpt s) {
        int cz = CZ;
        Space.build(s, Sdf.cylinder(0.5, cz + 0.5, 18.3, F, F + 14), null, F, Space.Bays.round(0.5, cz + 0.5, 12));
        // The stage it will play from.
        s.fill(Sdf.cylinder(0.5, cz + 12.5, 5.2, F - 1, F - 1), s.look.dark);
        for (int i = 0; i < KEGS; i++) {
            double a = Math.PI / 3 * i + Math.PI / 6;
            Halls.crate(site, s, "piano_" + i, (int) Math.round(Math.sin(a) * 9), F, cz + (int) Math.round(Math.cos(a) * 9));
        }
        for (int i = 0; i < PEDALS.length; i++) {
            int x = PEDALS[i][0], z = PEDALS[i][1], side = Integer.signum(x);
            // The same brass, to the foot of the stage.
            brass(site, s, "pedal_" + i, x, z, new int[][] {{x, z + 3, x, cz + 12}, {Math.min(x, side * 6), cz + 12, Math.max(x, side * 6), cz + 12}});
        }
        // The shutter hangs under the ceiling with lamps at its corners, which shine on the piano's top. In the last round it is
        // let down over that top on its chains, and the lamps are gone.
        shutter(s, F + 12, true, false);
        site.stage("piano_lid", o -> {
            shutter(o, F + 12, true, true);
            shutter(o, F + 6, false, false);
        });
        site.fights.add(new Site.Fight("piano", box(-17, F, cz - 17, 17, F + 5, cz + 17), List.of("piano_in"), List.of("piano_out"),
                List.of(ground(-14, F, cz), ground(14, F, cz), ground(0, F, cz + 14), ground(-5, F, cz + 12), ground(5, F, cz + 12), ground(-13, F, cz - 4), ground(13, F, cz + 4), Site.air(-7, F + 8, cz + 5),
                        Site.air(7, F + 8, cz + 5)), 24, 3, true, null, null));
        Halls.reset(site, s, "piano_", 5, F + 1, cz - 17, Direction.SOUTH);
        site.bosses.put("piano", new Site.Boss(EnemyEntities.PLAYER_PIANO.id(), new Vec3(0.5, F, cz + 12.5), (live, boss) -> {
            PlayerPianoEntity piano = (PlayerPianoEntity) boss;
            // The playground asked for a later round.
            if (practiseWave > 1 && asked() && live.memory().containsKey("practise")) piano.prepare(1, practiseWave);
            practiseWave = 0;
            piano.setRoom(room(live));
            live.memory().put("piano_lid_of", piano.getUUID());
            watchLid(live, piano);
        }, (live, round) -> live.run.say(Component.translatable("killclaude.boss.player_piano.round" + round)), player -> {}));
    }

    /** The piano's shutter with its lid at this height: the lid, a skirt two deep, lamps at the skirt's corners, and its chains. */
    private static void shutter(Sculpt o, int top, boolean lamps, boolean gone) {
        int z0 = CZ + 9, z1 = CZ + 15;
        BlockState what = gone ? Sculpt.AIR : SHUTTER;
        o.box(-3, top, z0, 3, top, z1, what);
        for (int y = top - 2; y < top; y++) for (int x = -3; x <= 3; x++) for (int z = z0; z <= z1; z++) if (Math.abs(x) == 3 || z == z0 || z == z1) o.set(x, y, z, what);
        for (int x : new int[] {-3, 3}) for (int z : new int[] {z0, z1}) {
            o.box(x, top + 1, z, x, F + 14, z, Blocks.CHAIN);
            if (lamps) o.set(x, top - 2, z, gone ? Sculpt.AIR : SALOON.light);
        }
    }

    /** What the piano knows of its room: the floor, the kegs that fly, and the two plates that hold its shutter up. */
    public static PlayerPianoEntity.Room room(LiveSite live) {
        Vec3 middle = new Vec3(0.5, F, CZ + 0.5);
        return new PlayerPianoEntity.Room() {
            @Override
            public Vec3 centre() {
                return live.site.world(middle);
            }

            @Override
            public double radius() {
                return 16;
            }

            /** A keg that still flies. One that was rolled against its foot does nothing. */
            @Override
            public boolean struck(Vec3 top) {
                for (int i = 0; i < KEGS; i++) {
                    java.util.UUID keg = live.bodyId("piano_" + i);
                    if (keg == null) continue;
                    Vec3 at = SableBridge.position(live.level, keg), speed = SableBridge.velocity(live.level, keg);
                    if (at != null && speed != null && at.distanceTo(top) < PlayerPianoEntity.REACH && speed.length() > 2.5) return true;
                }
                return false;
            }

            @Override
            public boolean open() {
                for (int i = 0; i < PEDALS.length; i++) if (!HeldPlates.down(live, "pedal_" + i)) return false;
                return true;
            }

            /** It stamps one pedal, in turn, and the keg on it flies off toward the middle of the floor. If that one is bare, the other. */
            @Override
            public void stamp(int turn) {
                for (int k = 0; k < PEDALS.length; k++) {
                    int[] pedal = PEDALS[(turn + k) % PEDALS.length];
                    Vec3 on = live.site.world(new Vec3(pedal[0] + 0.5, F + 1.5, pedal[1] + 0.5));
                    boolean any = false;
                    for (int i = 0; i < KEGS; i++) {
                        java.util.UUID keg = live.bodyId("piano_" + i);
                        Vec3 at = keg == null ? null : SableBridge.position(live.level, keg);
                        if (at == null || Math.abs(at.x - on.x) > 1.6 || Math.abs(at.z - on.z) > 1.6 || Math.abs(at.y - on.y) > 1.5) continue;
                        Vec3 away = centre().subtract(on).multiply(1, 0, 1).normalize();
                        SableBridge.addVelocity(live.level, keg, new Vec3(away.x * 5, 7, away.z * 5));
                        any = true;
                    }
                    if (!any) continue;
                    live.sound(new BlockPos(pedal[0], F + 1, pedal[1]), SoundEvents.PISTON_EXTEND, 2f, 0.6f);
                    return;
                }
            }
        };
    }

    /** Whether the shutter is over the piano's top now. */
    public static boolean lidShut(LiveSite live) {
        return live.memory().containsKey("piano_lid");
    }

    private static void lid(LiveSite live, boolean shut) {
        if (shut == lidShut(live)) return;
        BlockPos at = new BlockPos(0, F + 6, CZ + 12);
        if (shut) {
            live.memory().put("piano_lid", Boolean.TRUE);
            live.stage("piano_lid");
            live.sound(at, SoundEvents.IRON_DOOR_CLOSE, 3f, 0.5f);
            live.sound(at, SoundEvents.CHAIN_PLACE, 3f, 0.6f);
        } else {
            live.memory().remove("piano_lid");
            live.unstage("piano_lid");
            live.sound(at, SoundEvents.IRON_DOOR_OPEN, 3f, 0.5f);
            live.sound(at, SoundEvents.CHAIN_BREAK, 3f, 0.6f);
            live.sound(at, SoundEvents.BELL_BLOCK, 3f, 1.2f);
            shine(live, 40);
        }
    }

    /** Sparks over its open top. */
    private static void shine(LiveSite live, int count) {
        Vec3 at = live.site.world(new Vec3(0.5, F + 7.5, CZ + 12.5));
        live.level.sendParticles(net.minecraft.core.particles.ParticleTypes.WAX_ON, at.x, at.y, at.z, count, 1.2, 1, 1.2, 0.5);
    }

    /**
     * Again and again for as long as this piano is the one in the room: in its last round the shutter is down unless both plates
     * are held. Gone with the piano, so a fight that is lost leaves the room as it was.
     */
    public static void watchLid(LiveSite live, PlayerPianoEntity piano) {
        if (!piano.getUUID().equals(live.memory().get("piano_lid_of"))) return;
        boolean here = piano.isAlive() && !piano.isRemoved() && !piano.isFreed();
        lid(live, here && piano.round() == PlayerPianoEntity.ROUNDS && !piano.entering() && !room(live).open());
        if (!here) {
            live.memory().remove("piano_lid_of");
            return;
        }
        if (here && piano.round() == PlayerPianoEntity.ROUNDS && !lidShut(live) && !piano.entering() && piano.tickCount % 6 < 2) shine(live, 3);
        live.after(2, () -> watchLid(live, piano));
    }
}
