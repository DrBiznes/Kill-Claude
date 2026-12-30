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
 * A simple fight, three rooms and a last one, and the one twist is what you fight with: Tool Use, lent at the door.
 *
 * <p>This is the first cut. What can be thrown is the kegs, which are the game's crates. Chairs, bottles, the bar that slides, the
 * chandelier, tables that tip and walk, weapons checked at the door and The Player Piano are still to come; its last room is an
 * ordinary fight with an elite.
 */
public final class LastCall {
    private LastCall() {}

    public static final String ID = "last_call";
    /** Agreed with the other worlds' threads (2026-12-28). */
    static final BlockPos ORIGIN = new BlockPos(2048, 112, 384);
    private static final BlockPos BUTTON = new BlockPos(-4, 2, 6);
    /** The floor everywhere. */
    private static final int F = 1;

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
        porch(site, s);
        lastRoom(site, s);
        Halls.corridor(s, 0, 9, 0, 19, F);
        Halls.corridor(s, 0, 51, 0, 59, F);
        Halls.corridor(s, 0, 93, 0, 101, F);
        Halls.corridor(s, 0, 133, 0, 139, F);
        Halls.corridor(s, 0, 153, 0, 159, F);
        Halls.corridor(s, 0, 197, 0, 205, F);
        Halls.woolRoom(site, s, ID, 0, 215, F, Direction.NORTH);
        Halls.gate(site, s, "tool_out", 0, F, 12, Direction.SOUTH, true);
        Halls.gate(site, s, "bar_in", 0, F, 17, Direction.SOUTH, false);
        Halls.gate(site, s, "bar_out", 0, F, 55, Direction.SOUTH, true);
        Halls.gate(site, s, "balcony_in", 0, F, 57, Direction.SOUTH, false);
        Halls.gate(site, s, "balcony_out", 0, F, 97, Direction.SOUTH, true);
        Halls.gate(site, s, "cards_in", 0, F, 99, Direction.SOUTH, false);
        Halls.gate(site, s, "cards_out", 0, F, 136, Direction.SOUTH, true);
        Halls.gate(site, s, "piano_in", 0, F, 156, Direction.SOUTH, false);
        Halls.gate(site, s, "piano_out", 0, F, 201, Direction.SOUTH, true);
        int[][] mouths = {{20, 0}, {50, 1}, {60, 0}, {92, 1}, {102, 0}, {132, 1}, {140, 0}, {152, 1}};
        for (int[] m : mouths) Halls.mouth(s, 0, F, m[0], m[1] == 0 ? Direction.SOUTH : Direction.NORTH);
        site.camera("lobby", -6, 5, -4, 2, 2, 8).camera("bar", -12, 8, 22, 6, 2, 44).camera("bar_back", 11, 7, 48, -6, 2, 26).camera("balcony", -12, 9, 62, 6, 5, 88)
                .camera("gallery", 10, 11, 90, -4, 3, 68).camera("cards", -12, 8, 104, 6, 2, 126).camera("porch", -6, 5, 141, 2, 2, 150).camera("piano", -8, 10, 166, 4, 2, 186)
                .camera("wool", 6, 5, 207, -2, 2, 216);
        site.hints(ID)
                .step("tool", live -> !live.facts().has("progress", "tool"))
                .step("bar", live -> !live.isCleared("bar"))
                .step("balcony", live -> !live.isCleared("balcony"))
                .step("cards", live -> !live.isCleared("cards"))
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
        site.sensors.add(new Site.Sensor("tool_porch", box(-8, F, 140, 8, F + 5, 152), true, 1e9, LastCall::take, null));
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

    private static void porch(Site site, Sculpt s) {
        Space.build(s, Sdf.slabRound(-8, F, 140, 8, F + 7, 152, 2), null, F, Space.Bays.STRAIGHT);
        site.supply("porch", -7, F, 146, Direction.EAST);
        site.arrival("boss", 0.5, F, 147.5, 0);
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

    /** 4. The Player Piano on its stage, and six kegs to throw into its top. */
    private static void lastRoom(Site site, Sculpt s) {
        int cz = 178;
        Space.build(s, Sdf.cylinder(0.5, cz + 0.5, 18.3, F, F + 14), null, F, Space.Bays.round(0.5, cz + 0.5, 12));
        // The stage it will play from.
        s.fill(Sdf.cylinder(0.5, cz + 12.5, 5.2, F - 1, F - 1), s.look.dark);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 3 * i + Math.PI / 6;
            Halls.crate(site, s, "piano_" + i, (int) Math.round(Math.sin(a) * 9), F, cz + (int) Math.round(Math.cos(a) * 9));
        }
        site.fights.add(new Site.Fight("piano", box(-17, F, cz - 17, 17, F + 5, cz + 17), List.of("piano_in"), List.of("piano_out"),
                List.of(ground(-14, F, cz), ground(14, F, cz), ground(0, F, cz + 14), ground(-5, F, cz + 12), ground(5, F, cz + 12), ground(-13, F, cz - 4), ground(13, F, cz + 4), Site.air(-7, F + 8, cz + 5),
                        Site.air(7, F + 8, cz + 5)), 24, 3, true, null, null));
        Halls.reset(site, s, "piano_", 5, F + 1, cz - 17, Direction.SOUTH);
        Vec3 middle = new Vec3(0.5, F, cz + 0.5);
        site.bosses.put("piano", new Site.Boss(EnemyEntities.PLAYER_PIANO.id(), middle.add(0, 0, 12), (live, boss) -> ((PlayerPianoEntity) boss).setRoom(new PlayerPianoEntity.Room() {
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
                for (int i = 0; i < 6; i++) {
                    java.util.UUID keg = live.bodyId("piano_" + i);
                    if (keg == null) continue;
                    Vec3 at = SableBridge.position(live.level, keg), speed = SableBridge.velocity(live.level, keg);
                    if (at != null && speed != null && at.distanceTo(top) < PlayerPianoEntity.REACH && speed.length() > 2.5) return true;
                }
                return false;
            }
        }), (live, round) -> live.run.say(Component.translatable("killclaude.boss.player_piano.round" + round)), player -> {}));
    }
}
