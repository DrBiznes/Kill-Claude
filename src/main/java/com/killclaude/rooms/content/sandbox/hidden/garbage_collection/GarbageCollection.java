package com.killclaude.rooms.content.sandbox.hidden.garbage_collection;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;
import static com.killclaude.rooms.level.Site.mid;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.SweeperEntity;
import com.killclaude.rooms.content.sandbox.HookBranch;
import com.killclaude.rooms.content.sandbox.SandboxLook;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Props;
import com.killclaude.rooms.style.Space;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Garbage Collection, a hidden Hookshot branch of The Sandbox (docs/layers/sandbox/HOOK_BRANCHES.md §2): an anchor crumbles once you hang
 * on it and falls as a weight. So you keep moving, then you drop them on things, and at last on the Sweeper.
 */
public final class GarbageCollection {
    private GarbageCollection() {}

    /** How long an anchor bears you: the pull itself takes up to 0.8 s of it. */
    static final int HOLD = 36;
    /** The second weight on the brittle floor must land within this of the first. */
    private static final int LID_WINDOW = 160;

    private static final int CX = 0, CZ = 276;
    private static final double OUTER = 19.6, INNER = 14;
    private static final int[][] OVER_ARENA = {{9, 276}, {4, 284}, {-5, 284}, {-9, 276}, {-5, 268}, {4, 268}};

    public static Site build() {
        Site site = new Site("garbage_collection", new BlockPos(1536, 112, 512), 0x6A2BA6EL);
        site.mapInside = true;
        Sculpt s = site.sculpt;
        s.look = SandboxLook.CASTLE;
        // No deeper than this, or rock and moss come through the walls, and sand has neither.
        s.depth = 0.2f;
        Halls.lobby(site, s, 0, 0, 1, Direction.SOUTH, null);
        site.hints(site.id)
                .step("plate", live -> !live.facts().has("progress", "plate"))
                .step("lid", live -> !live.facts().has("progress", "lid"))
                .step("sorting", live -> !live.isCleared("sorting"))
                .step("boss", live -> !live.isCleared("exam"))
                .step("wool", live -> true);
        first(site, s);
        chain(site, s);
        drop(site, s);
        fight(site, s);
        arena(site, s);
        Halls.corridor(s, 0, 9, 0, 19, 1);
        Halls.corridor(s, 0, 57, 0, 69, 1);
        Halls.corridor(s, 0, 141, 0, 153, 9);
        Halls.corridor(s, 0, 198, 0, 213, 1);
        Halls.corridor(s, 0, 244, 0, 258, 1);
        Halls.corridor(s, 0, 295, 0, 309, 1);
        Halls.woolRoom(site, s, "garbage_collection", 0, 318, 1, Direction.NORTH);
        Halls.gate(site, s, "hook_out", 0, 1, 14, Direction.SOUTH, true);
        Halls.gate(site, s, "fight_in", 0, 1, 205, Direction.SOUTH, false);
        Halls.gate(site, s, "fight_out", 0, 1, 247, Direction.SOUTH, true);
        Halls.gate(site, s, "exam_in", 0, 1, 252, Direction.SOUTH, false);
        Halls.gate(site, s, "exam_out", 0, 1, 302, Direction.SOUTH, true);
        HookBranch.mouths(s, new int[][] {{1, 20, 0}, {1, 58, 1}, {1, 68, 0}, {9, 142, 1}, {9, 152, 0}});
        HookBranch.pedestal(site, s);
        HookBranch.asked(site);
        site.camera("lobby", -6, 5, -4, 2, 2, 8).camera("first", -7, 7, 21, 2, 2, 48).camera("chain", 11, 11, 72, -3, 9, 108).camera("chain_end", -11, 18, 106, 2, 12, 134)
                .camera("plate", 10, 16, 154, 0, 10, 166).camera("lid", -10, 18, 171, 1, 9, 182).camera("below", 7, 4, 174, 0, 2, 196).camera("fight", 10, 5, 215, -4, 3, 232)
                .camera("exam", -12, 12, 262, 3, 2, 280).camera("exam_up", 0, 3, 262, 0, 13, 280).camera("wool", 6, 5, 310, -2, 2, 320);
        return site;
    }

    /** One of them over a pit that is no deeper than a cellar, with steps back up. It lands beside you. */
    private static void first(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-11, -3, 20, 11, 15, 58, 2);
        Space.build(s, hall, Space.barrel(-11, 11, 9, 7, true), 1, Space.Bays.STRAIGHT);
        HookBranch.solid(s, hall, -11, 20, 11, 28, -3, -1);
        HookBranch.solid(s, hall, -11, 46, 11, 58, -3, -1);
        Halls.platform(s, hall, Sdf.box(-14, 0, 18, 14, 0, 28), 1);
        Halls.platform(s, hall, Sdf.box(-14, 0, 46, 14, 0, 60), 1);
        s.flight(-10, -3, 32, Direction.NORTH, 3, 4, s.look.step, s.look.fill);
        s.flight(7, -3, 32, Direction.NORTH, 3, 4, s.look.step, s.look.fill);
        HookBranch.crumbling(site, s, 0, 8, 48, HOLD + 10, null);
        site.hook("first", mid(0, 1, 28), new BlockPos(0, 1, 47), new BlockPos(0, 8, 48));
        HookBranch.words(site, "first", 0.5, 4.2, 34.5);
    }

    /** Three to an island and two on from there, over a real drop. */
    private static void chain(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-14, -24, 68, 14, 29, 142, 2);
        Space.build(s, hall, Space.barrel(-14, 14, 20, 9.5, true), 1, Space.Bays.STRAIGHT);
        Props.cloud(s, hall, -24);
        Halls.platform(s, hall, Sdf.box(-20, 0, 66, 20, 0, 78), 1);
        Halls.platform(s, hall, Sdf.slabRound(-6, 4, 104, 6, 4, 112, 2), 5);
        Halls.platform(s, hall, Sdf.box(-20, 8, 130, 20, 8, 144), 9);
        int[][] at = {{-5, 10, 90}, {5, 12, 98}, {0, 13, 108}, {6, 16, 120}, {0, 17, 133}};
        for (int[] a : at) HookBranch.crumbling(site, s, a[0], a[1], a[2], HOLD, null);
        site.hook("chain", mid(0, 1, 77), new BlockPos(0, 5, 107), new BlockPos(-5, 10, 90), new BlockPos(5, 12, 98), new BlockPos(0, 13, 108));
        site.hook("chain_on", mid(1, 5, 111), new BlockPos(0, 9, 132), new BlockPos(6, 16, 120), new BlockPos(0, 17, 133));
        site.supply("chain", -4, 5, 106, Direction.EAST, SupplyKind.MONEY);
        site.pits.add(box(-20, -30, 66, 20, -3, 144));
        HookBranch.words(site, "chain", 0.5, 4.2, 80.5);
    }

    /** What falls is good for something: first a plate, then a floor that needs two in a row, as the boss will. */
    private static void drop(Site site, Sculpt s) {
        Sdf below = Sdf.box(-9, 1, 172, 9, 6, 199);
        Space.build(s, below, null, 1, Space.Bays.STRAIGHT);
        Sdf hall = Sdf.slabRound(-12, 9, 152, 12, 26, 194, 2);
        Space.build(s, hall, Space.barrel(-12, 12, 18, 8, true), 9, Space.Bays.STRAIGHT);
        // The wall between the two halves, with the door that the plate opens.
        for (int x = -12; x <= 12; x++) for (int y = 9; y <= 26; y++) for (int z = 167; z <= 169; z++) if (hall.at(x + 0.5, y + 0.5, z + 0.5) <= 0) s.set(x, y, z, y < 11 ? s.look.base : s.look.body);
        Halls.corridor(s, 0, 167, 0, 169, 9);
        Halls.gate(site, s, "plate_out", 0, 9, 168, Direction.SOUTH, true);

        s.box(-2, 8, 158, 2, 8, 162, s.look.dark);
        s.box(-1, 8, 159, 1, 8, 161, Blocks.CHISELED_COPPER);
        site.stage("plate_lit", o -> o.box(-1, 8, 159, 1, 8, 161, s.look.light));
        HookBranch.crumbling(site, s, 0, 17, 160, HOLD, (live, at) -> {
            if (!live.facts().mark("progress", "plate")) return;
            plate(live);
        });
        HookBranch.words(site, "plate", 0.5, 11.4, 165.5);

        s.box(-4, 7, 177, 4, 8, 185, s.look.rim);
        s.box(-3, 5, 178, 3, 7, 184, Sculpt.AIR);
        s.box(-3, 8, 178, 3, 8, 184, Blocks.ORANGE_TERRACOTTA);
        site.stage("lid_cracked", o -> {
            for (int x = -3; x <= 3; x++) for (int z = 178; z <= 184; z++) o.set(x, 8, z, (x * 7 + z * 3) % 5 == 0 ? Blocks.RED_SANDSTONE : Blocks.CHISELED_RED_SANDSTONE);
        });
        site.stage("lid_gone", o -> o.box(-3, 8, 178, 3, 8, 184, Sculpt.AIR));
        // Something soft to come down on.
        s.fill(Sdf.cone(0.5, 181.5, 5.2, 2.2, 1, 2), Mix.of(Blocks.SAND));
        HookBranch.crumbling(site, s, -3, 17, 179, HOLD, GarbageCollection::onLid);
        HookBranch.crumbling(site, s, 3, 17, 183, HOLD, GarbageCollection::onLid);
        site.route(0, 9, 176, 0, 4, 181);
        HookBranch.words(site, "lid", 0.5, 11.6, 187.5);
        site.onSetup.add(live -> {
            if (live.facts().has("progress", "plate")) plate(live);
            if (live.facts().has("progress", "lid")) live.stage("lid_gone");
        });
        site.supply("below", -7, 1, 190, Direction.EAST, SupplyKind.MONEY);
    }

    private static void plate(LiveSite live) {
        live.stage("plate_lit");
        live.sound(new BlockPos(0, 9, 160), SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, 1.4f, 0.6f);
        live.openDoor("plate_out");
    }

    private static void onLid(LiveSite live, Vec3 at) {
        if (live.facts().has("progress", "lid")) return;
        BlockPos middle = new BlockPos(0, 9, 181);
        if (live.memory().remove("lid") != null) {
            live.facts().mark("progress", "lid");
            live.stage("lid_gone");
            live.sound(middle, SoundEvents.DECORATED_POT_SHATTER, 2f, 0.5f);
            live.sound(middle, SoundEvents.GENERIC_EXPLODE.value(), 1f, 0.8f);
            return;
        }
        Object mine = new Object();
        live.memory().put("lid", mine);
        live.stage("lid_cracked");
        live.sound(middle, SoundEvents.SUSPICIOUS_SAND_BREAK, 2f, 0.5f);
        live.after(LID_WINDOW, () -> {
            if (!live.memory().remove("lid", mine)) return;
            // It settles: too slow.
            live.unstage("lid_cracked");
            live.sound(middle, SoundEvents.SAND_PLACE, 1.5f, 0.6f);
        });
    }

    /** Weights over a fight. Whoever stands on a mark when one comes down is in trouble. */
    private static void fight(Site site, Sculpt s) {
        Sdf hall = Sdf.cylinder(0.5, 228.5, 17.3, 1, 17);
        Space.build(s, hall, Space.dome(0.5, 228.5, 17.3, 9, 8.5), 1, Space.Bays.round(0.5, 228.5, 12));
        for (int[] w : new int[][] {{-8, 222}, {8, 222}, {0, 229}, {-8, 236}, {8, 236}}) {
            HookBranch.mark(s, w[0], 1, w[1]);
            HookBranch.crumbling(site, s, w[0], 10, w[1], HOLD, null);
        }
        Halls.cover(s, -12, 1, 229);
        Halls.cover(s, 12, 1, 229);
        site.fights.add(new Site.Fight("sorting", box(-15, 1, 215, 15, 6, 242), List.of("fight_in"), List.of("fight_out"),
                List.of(ground(-10, 1, 236), ground(10, 1, 236), ground(0, 1, 240), ground(-5, 1, 230), ground(5, 1, 230), ground(-12, 1, 224), ground(12, 1, 224), air(-9, 8, 229), air(9, 8, 229)), 14, 3, false,
                null, null));
        site.supply("sorting", 15, 1, 228, Direction.WEST);
    }

    // ---- The Sweeper's floor --------------------------------------------------------------------

    private static void arena(Site site, Sculpt s) {
        double cx = CX + 0.5, cz = CZ + 0.5;
        Sdf hall = Sdf.cylinder(cx, cz, 20.3, -14, 21);
        Space.build(s, hall, Space.dome(cx, cz, 20.3, 12, 9), 1, Space.Bays.round(cx, cz, 14));
        Props.cloud(s, hall, -14);
        for (int x = -21; x <= 21; x++) {
            for (int z = CZ - 21; z <= CZ + 21; z++) {
                double r = Math.hypot(x, z - CZ);
                if (hall.at(x + 0.5, 1.5, z + 0.5) > 0) continue;
                boolean seam = r <= INNER && r > INNER - 1;
                s.set(x, 0, z, seam ? s.look.dark : s.look.floor);
                s.set(x, -1, z, s.look.fill);
            }
        }
        // The outer ring, but for the two ledges by the doors.
        for (boolean crack : new boolean[] {true, false}) {
            site.stage(crack ? "ring_cracked" : "ring_gone", o -> {
                for (int x = -21; x <= 21; x++) {
                    for (int z = CZ - 21; z <= CZ + 21; z++) {
                        double r = Math.hypot(x, z - CZ);
                        if (r > OUTER + 0.7 || r <= INNER || hall.at(x + 0.5, 1.5, z + 0.5) > 0 || Math.abs(x) <= 4) continue;
                        o.set(x, 0, z, crack ? ((x + z & 1) == 0 ? Blocks.RED_SANDSTONE : Blocks.CHISELED_RED_SANDSTONE).defaultBlockState() : Sculpt.AIR);
                        if (!crack) o.set(x, -1, z, Sculpt.AIR);
                    }
                }
            });
        }
        for (int[] w : OVER_ARENA) {
            HookBranch.mark(s, w[0], 1, w[1]);
            HookBranch.crumbling(site, s, w[0], 11, w[1], HOLD, null);
        }
        site.pits.add(box(-24, -20, CZ - 24, 24, -5, CZ + 24));
        site.arrival("boss", 0.5, 1, 260.5, 0);
        site.fights.add(new Site.Fight("exam", box(-17, 1, 262, 17, 5, 293), List.of("exam_in"), List.of("exam_out"),
                List.of(ground(-12, 1, 276), ground(12, 1, 276), ground(0, 1, 288), ground(-3, 1, 266), ground(3, 1, 266)), 0, BossEntity.ROUNDS, false, null, GarbageCollection::free));
        site.bosses.put("exam", new Site.Boss(EnemyEntities.SWEEPER.id(), new Vec3(0.5, 1, 281.5), GarbageCollection::enter, GarbageCollection::roundLost, player -> {}));
        HookBranch.words(site, "exam", 0.5, 4.4, 259.5);
    }

    private static void enter(LiveSite live, BossEntity boss) {
        boss.setPerch(live.site.world(new Vec3(-5.5, 1, 292.5)));
        List<BlockPos> weights = Arrays.stream(OVER_ARENA).map(w -> new BlockPos(w[0], 11, w[1])).toList();
        ((SweeperEntity) boss).setArena(new SweeperEntity.Arena() {
            @Override
            public Vec3 centre() {
                return live.site.world(new Vec3(CX + 0.5, 1, CZ + 0.5));
            }

            @Override
            public double radius(int round) {
                return round < BossEntity.ROUNDS ? OUTER - 2 : INNER - 1.5;
            }

            @Override
            public List<Vec3> comingDown() {
                return weights.stream().filter(live.weights()::isComingDown).map(w -> live.site.world(new Vec3(w.getX() + 0.5, 1, w.getZ() + 0.5))).toList();
            }
        });
    }

    private static void roundLost(LiveSite live, int round) {
        live.run.say(Component.translatable("killclaude.boss.sweeper.round" + round));
        if (round != 2) return;
        BlockPos middle = new BlockPos(CX, 1, CZ);
        live.after(20, () -> {
            live.stage("ring_cracked");
            live.sound(middle, SoundEvents.SUSPICIOUS_SAND_BREAK, 3f, 0.5f);
        });
        live.after(75, () -> {
            live.stage("ring_gone");
            live.sound(middle, SoundEvents.SAND_BREAK, 3f, 0.5f);
            for (ServerPlayer player : live.playersHere()) live.safeAt(player, live.site.world(new Vec3(0.5, 1, 268.5)));
        });
    }

    /** The floor comes back, so everyone walks out. */
    private static void free(LiveSite live) {
        live.run.say(Component.translatable("killclaude.boss.sweeper.free"));
        live.after(100, () -> {
            live.unstage("ring_gone");
            live.sound(new BlockPos(CX, 1, CZ), SoundEvents.SAND_PLACE, 3f, 0.5f);
        });
    }
}
