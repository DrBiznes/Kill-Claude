package com.killclaude.rooms.content.sandbox.hidden.pull_request;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.StackerEntity;
import com.killclaude.rooms.content.sandbox.HookBranch;
import com.killclaude.rooms.content.sandbox.SandboxLook;
import com.killclaude.rooms.hook.Drawers;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Props;
import com.killclaude.rooms.style.Space;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Pull Request, a hidden Hookshot branch of The Sandbox (docs/layers/sandbox/HOOK_BRANCHES.md §3): the hook takes orange handles, and
 * what they belong to comes out to you, a drawer for a bridge or a tray that carries you back with it. It ends at the Stacker.
 */
public final class PullRequest {
    private PullRequest() {}

    private static final double DRAWER_SPEED = 8.5, DRAWER_STAY = 4;
    /** Long enough to jump to the first and pull the second, with nothing to spare for looking round. */
    private static final double STEPS_STAY = 6;
    private static final Vec3 TRAY_TRAVEL = new Vec3(0, 0, -20);
    private static final double TRAY_SPEED = 9, TRAY_STAY = 3.5;
    private static final int CZ = 258, FEET = 9;
    private static final double RADIUS = 19;
    /** The four drawers in the walls of the Stacker's room: how fast, how long out, and how far. */
    private static final double WALL_SPEED = 8, WALL_STAY = 5, WALL_TRAVEL = 9.9;
    private static final String[] WALL = {"boss_nw", "boss_sw", "boss_ne", "boss_se"};
    /** The stack's drawers, from the floor up. */
    private static final Block[] STACK = {Blocks.ORANGE_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.TERRACOTTA};

    public static Site build() {
        Site site = new Site("pull_request", new BlockPos(1536, 112, 1024), 0x9111EEL);
        site.mapInside = true;
        Sculpt s = site.sculpt;
        s.look = SandboxLook.CABINET;
        // No deeper than this, or rock and moss come through the walls, and sand has neither.
        s.depth = 0.2f;
        Halls.lobby(site, s, 0, 0, 1, Direction.SOUTH, null);
        bridge(site, s);
        steps(site, s);
        tray(site, s);
        fight(site, s);
        arena(site, s);
        Halls.corridor(s, 0, 9, 0, 19, 1);
        Halls.corridor(s, 0, 57, 0, 69, 1);
        Halls.corridor(s, 0, 117, 0, 129, FEET);
        Halls.corridor(s, 0, 177, 0, 195, FEET);
        Halls.corridor(s, 0, 226, 0, 241, FEET);
        Halls.corridor(s, 0, 276, 0, 292, FEET);
        Halls.woolRoom(site, s, "pull_request", 0, 301, FEET, Direction.NORTH);
        Halls.gate(site, s, "hook_out", 0, 1, 14, Direction.SOUTH, true);
        Halls.gate(site, s, "fight_in", 0, FEET, 187, Direction.SOUTH, false);
        Halls.gate(site, s, "fight_out", 0, FEET, 230, Direction.SOUTH, true);
        Halls.gate(site, s, "exam_in", 0, FEET, 236, Direction.SOUTH, false);
        Halls.gate(site, s, "exam_out", 0, FEET, 284, Direction.SOUTH, true);
        // Last, so that no corridor builds over it.
        bridgeDrawer(site, s);
        HookBranch.mouths(s, new int[][] {{1, 20, 0}, {1, 58, 1}, {1, 68, 0}, {FEET, 118, 1}, {FEET, 128, 0}, {FEET, 178, 1}});
        HookBranch.pedestal(site, s);
        HookBranch.asked(site);
        site.hints(site.id)
                .step("hook", live -> !live.facts().has("progress", "hook"))
                .step("sorting", live -> !live.isCleared("sorting"))
                .step("boss", live -> !live.isCleared("exam"))
                .step("wool", live -> true);
        site.camera("lobby", -6, 5, -4, 2, 2, 8).camera("bridge", -7, 7, 21, 1, 0, 46).camera("steps", 12, 9, 71, -6, 3, 96).camera("steps_end", -12, 14, 74, 4, 6, 110)
                .camera("tray", 9, 14, 129, -4, 14, 160).camera("fight", 13, 18, 200, -5, 10, 214).camera("exam", -13, 19, 244, 2, 13, 260).camera("wool", 6, 13, 293, -2, 10, 303);
        return site;
    }

    /** One drawer, as long as the pit is wide, right in front of you. The pit is a cellar with steps. */
    private static void bridge(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-11, -3, 20, 11, 15, 58, 2);
        Space.build(s, hall, null, 1, Space.Bays.STRAIGHT);
        HookBranch.solid(s, hall, -11, 20, 11, 28, -3, -1);
        HookBranch.solid(s, hall, -11, 46, 11, 58, -3, -1);
        Halls.platform(s, hall, Sdf.box(-14, 0, 18, 14, 0, 28), 1);
        Halls.platform(s, hall, Sdf.box(-14, 0, 46, 14, 0, 60), 1);
        s.flight(-10, -3, 32, Direction.NORTH, 3, 4, s.look.step, s.look.fill);
        s.flight(7, -3, 32, Direction.NORTH, 3, 4, s.look.step, s.look.fill);
        HookBranch.words(site, "bridge", 0.5, 4.2, 34.5);
    }

    private static void bridgeDrawer(Site site, Sculpt s) {
        // Under the floor of the far side, with a little room all round.
        s.box(-4, -4, 46, 4, -3, 64, s.look.dark);
        s.box(-4, -2, 47, 4, -1, 64, s.look.dark);
        s.box(-3, -2, 46, 3, -1, 63, Sculpt.AIR);
        s.box(-4, 0, 46, 4, 0, 64, s.look.floor);
        s.box(-4, 0, 46, 4, 0, 46, s.look.rim);
        board(s, -2, -1, 46, 2, 62);
        Drawers.add(site, "bridge", new BlockPos(-2, -1, 46), new BlockPos(2, -1, 62), new Vec3(0.5, -0.5, 45.6), Direction.NORTH, new Vec3(0, -0.1, -16.9), DRAWER_SPEED, DRAWER_STAY);
        site.route(0, 1, 28, 0, 1, 47);
    }

    /** The bottom of a drawer: copper, as everything you ride on, with a striped front edge because it moves. */
    private static void board(Sculpt s, int x0, int y, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean rim = x == x0 || x == x1 || z == z0 || z == z1;
                s.set(x, y, z, rim ? s.look.deckRim.at(x, y, z, s.seed, s.depth) : s.look.deck.at(x, y, z, s.seed, s.depth));
            }
        }
    }

    /** Two drawers over a real drop, one from either wall. Either handle can be reached from the ledge, but both slide back in. */
    private static void steps(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-16, -24, 68, 16, 27, 118, 2);
        Space.build(s, hall, null, 1, Space.Bays.STRAIGHT);
        Props.cloud(s, hall, -24);
        Halls.platform(s, hall, Sdf.box(-20, 0, 66, 20, 0, 77), 1);
        Halls.platform(s, hall, Sdf.box(-20, 8, 107, 20, 8, 120), FEET);
        side(site, s, "west", -1, 81, 86);
        side(site, s, "east", 1, 90, 95);
        Halls.anchor(s, 0, 16, 110);
        site.route(0, 1, 77, 0, FEET, 109);
        site.supply("steps", 12, FEET, 112, Direction.WEST, SupplyKind.MONEY);
        site.pits.add(box(-22, -30, 64, 22, -3, 120));
        HookBranch.words(site, "steps", 0.5, 4.2, 80.5);
    }

    /** A drawer nineteen long out of a side wall. {@code way} is -1 for the west wall. */
    private static void side(Site site, Sculpt s, String id, int way, int z0, int z1) {
        int front = 17 * way, back = front + 18 * way, lo = Math.min(front, back), hi = Math.max(front, back);
        // Its chest, behind the wall.
        s.box(Math.min(lo, back + 2 * way), -4, z0 - 3, Math.max(hi, back + 2 * way), 5, z1 + 3, s.look.dark);
        s.box(Math.min(lo, back + way), -1, z0 - 1, Math.max(hi, back + way), 1, z1 + 1, Sculpt.AIR);
        // No post stands in its way.
        s.box(Math.min(14 * way, 16 * way), -2, z0 - 1, Math.max(14 * way, 16 * way), 5, z1 + 1, Sculpt.AIR);
        // A white frame round the slot, so it shows from the ledge.
        for (int z = z0 - 2; z <= z1 + 2; z++) for (int y = -2; y <= 2; y++) if (y == -2 || y == 2 || z == z0 - 2 || z == z1 + 2) s.set(front, y, z, s.look.rim);
        board(s, lo, 0, z0, hi, z1);
        double x = front + 0.5 - 0.95 * way;
        Drawers.add(site, id, new BlockPos(lo, 0, z0), new BlockPos(hi, 0, z1), new Vec3(x, 0.5, (z0 + z1 + 1) / 2.0), way < 0 ? Direction.EAST : Direction.WEST, new Vec3(-18.9 * way, 0, 0), DRAWER_SPEED, STEPS_STAY);
    }

    /** A tray on a rail, with an anchor under it. It comes when you call it, and goes home as soon as you hang on. */
    private static void tray(Site site, Sculpt s) {
        Sdf hall = Sdf.slabRound(-15, -18, 128, 15, 27, 178, 2);
        Space.build(s, hall, null, FEET, Space.Bays.STRAIGHT);
        Props.cloud(s, hall, -18);
        Halls.platform(s, hall, Sdf.box(-20, 8, 126, 20, 8, 140), FEET);
        Halls.platform(s, hall, Sdf.box(-20, 8, 162, 20, 8, 180), FEET);
        // The rail, hung from the ceiling.
        s.box(-1, 20, 143, 1, 20, 170, s.look.dark);
        s.box(0, 20, 143, 0, 20, 170, s.look.beam);
        for (int z = 145; z <= 169; z += 8) s.box(0, 21, z, 0, 27, z, Blocks.CHAIN);
        s.box(-1, 18, 166, 1, 18, 168, s.look.deckRim);
        s.set(0, 18, 167, s.look.light);
        s.set(0, 17, 167, Halls.anchorBlock());
        Drawers.add(site, "tray", new BlockPos(-1, 17, 166), new BlockPos(1, 18, 168), null, Direction.NORTH, TRAY_TRAVEL, TRAY_SPEED, TRAY_STAY);
        // Its handle is on the wall at your side.
        s.box(-15, 10, 133, -15, 14, 137, s.look.rim);
        int rest = new Drawers.Errand(TRAY_TRAVEL, TRAY_SPEED, TRAY_STAY).length() + 5;
        site.handles.add(new Site.Handle("tray", new Vec3(-13.5, 12.5, 135.5), Direction.EAST, null, rest, (live, player) -> call(live)));
        site.route(0, FEET, 140, 0, FEET, 166);
        site.supply("tray", 12, FEET, 170, Direction.WEST, SupplyKind.MONEY);
        site.pits.add(box(-22, -24, 126, 22, 4, 180));
        HookBranch.words(site, "tray", 0.5, 12.4, 143.5);
    }

    private static void call(LiveSite live) {
        Drawers.Errand errand = Drawers.pull(live, "tray", TRAY_TRAVEL, TRAY_SPEED, TRAY_STAY);
        watch(live, errand, errand.length() / 2 + 10);
    }

    private static void watch(LiveSite live, Drawers.Errand errand, int left) {
        if (left <= 0 || live.playersHere().isEmpty()) return;
        if (Drawers.ridden(live, "tray")) {
            errand.recall();
            return;
        }
        live.after(2, () -> watch(live, errand, left - 2));
    }

    /** Two handles in the walls, and three sacks each that they let down on the marks. */
    private static void fight(Site site, Sculpt s) {
        Sdf hall = Sdf.cylinder(0.5, 210.5, 17.3, FEET, FEET + 16);
        Space.build(s, hall, Space.dome(0.5, 210.5, 17.3, FEET + 8, 8.5), FEET, Space.Bays.round(0.5, 210.5, 12));
        for (int way = -1; way <= 1; way += 2) {
            List<BlockPos> sacks = List.of(new BlockPos(8 * way, 18, 203), new BlockPos(4 * way, 18, 211), new BlockPos(8 * way, 18, 218));
            for (BlockPos sack : sacks) {
                HookBranch.mark(s, sack.getX(), FEET, sack.getZ());
                HookBranch.sack(site, s, sack.getX(), sack.getY(), sack.getZ());
            }
            s.fill(Sdf.box(16 * way, FEET + 1, 208, 16 * way + (way > 0 ? 1 : 0), FEET + 5, 212), s.look.rim);
            site.handles.add(new Site.Handle("sacks" + (way < 0 ? "_west" : "_east"), new Vec3(0.5 + 14.9 * way, FEET + 3.5, 210.5), way < 0 ? Direction.EAST : Direction.WEST, null, 180,
                    (live, player) -> sacks.forEach(at -> live.weights().drop(at, player))));
        }
        Halls.cover(s, 0, FEET, 203);
        Halls.cover(s, 0, FEET, 219);
        site.fights.add(new Site.Fight("sorting", box(-15, FEET, 197, 15, FEET + 5, 224), List.of("fight_in"), List.of("fight_out"),
                List.of(ground(-10, FEET, 216), ground(10, FEET, 216), ground(0, FEET, 222), ground(-6, FEET, 212), ground(6, FEET, 212), ground(-12, FEET, 206), ground(11, FEET, 212), air(-9, 15, 210), air(9, 15, 210)),
                14, 3, false, null, null));
        site.supply("sorting", 13, FEET, 206, Direction.WEST);
    }

    // ---- The Stacker's floor --------------------------------------------------------------------

    private static void arena(Site site, Sculpt s) {
        double cx = 0.5, cz = CZ + 0.5;
        Sdf hall = Sdf.cylinder(cx, cz, RADIUS + 0.3, FEET, FEET + 21);
        Space.build(s, hall, Space.dome(cx, cz, RADIUS + 0.3, FEET + 13, 8), FEET, Space.Bays.round(cx, cz, 14));
        s.fill(Sdf.cylinder(cx, cz, 14, FEET - 1, FEET - 1).cut(Sdf.cylinder(cx, cz, 13, FEET - 1, FEET - 1)), s.look.border);
        s.fill(Sdf.cylinder(cx, cz, 4, FEET - 1, FEET - 1), s.look.dark);
        for (int i = 0; i < 3; i++) {
            int low = FEET + i * StackerEntity.STEP;
            Block look = STACK[i];
            Sdf ring = Sdf.cylinder(cx, cz, StackerEntity.STACK_RADIUS, low, low + StackerEntity.STEP - 1);
            s.fill(ring, (x, y, z, seed, depth) -> (y == low + StackerEntity.STEP - 1 ? Blocks.STRIPPED_ACACIA_WOOD : look).defaultBlockState());
            site.stage("without_" + i, o -> o.fill(ring, (x, y, z, seed, depth) -> Sculpt.AIR));
        }
        // Four drawers out of the walls, and over the tip of each an anchor to get up onto it by: any further out and the drawer hides it.
        for (int i = 0; i < WALL.length; i++) {
            int way = i < 2 ? -1 : 1, z = CZ + (i % 2 == 0 ? -8 : 8);
            wall(site, s, WALL[i], way, z - 2, z + 2);
            Halls.anchor(s, 8 * way, FEET + 10, z);
        }
        site.arrival("boss", 0.5, FEET, 241.5, 0);
        site.fights.add(new Site.Fight("exam", box(-17, FEET, 244, 17, FEET + 8, 275), List.of("exam_in"), List.of("exam_out"),
                List.of(ground(-13, FEET, 258), ground(13, FEET, 258), ground(0, FEET, 271), ground(-9, FEET, 268), ground(9, FEET, 268)), 0, BossEntity.ROUNDS, false, null,
                live -> live.run.say(Component.translatable("killclaude.boss.stacker.free"))));
        site.bosses.put("exam", new Site.Boss(EnemyEntities.STACKER.id(), new Vec3(0.5, FEET + 9, CZ + 0.5), PullRequest::enter,
                (live, round) -> live.run.say(Component.translatable("killclaude.boss.stacker.round" + round)), player -> {}));
        HookBranch.words(site, "exam", 0.5, FEET + 3.4, 242.5);
    }

    /** A drawer out of the east or west wall, high enough that only the anchor over it gets you on. {@code way} is -1 for west. */
    private static void wall(Site site, Sculpt s, String id, int way, int z0, int z1) {
        int front = 17 * way, back = front + 10 * way, y = FEET + 4;
        int lo = Math.min(front, back), hi = Math.max(front, back);
        // Its chest, behind the wall, and the slot it comes out of.
        s.box(Math.min(front + way, back + 2 * way), y - 2, z0 - 2, Math.max(front + way, back + 2 * way), y + 4, z1 + 2, s.look.dark);
        s.box(lo, y, z0 - 1, hi, y + 2, z1 + 1, Sculpt.AIR);
        // No post stands in its way.
        s.box(Math.min(14 * way, 16 * way), y - 1, z0 - 1, Math.max(14 * way, 16 * way), y + 3, z1 + 1, Sculpt.AIR);
        // A white sill under the slot, so it shows from the floor.
        for (int z = z0 - 1; z <= z1 + 1; z++) s.set(16 * way, y - 1, z, s.look.rim);
        board(s, lo, y, z0, hi, z1);
        Vec3 travel = new Vec3(-WALL_TRAVEL * way, 0, 0);
        Direction faces = way < 0 ? Direction.EAST : Direction.WEST;
        Drawers.add(site, id, new BlockPos(lo, y, z0), new BlockPos(hi, y, z1), null, faces, travel, WALL_SPEED, WALL_STAY);
        int rest = new Drawers.Errand(travel, WALL_SPEED, WALL_STAY).length() + 5;
        // Kept, so that the Stacker can send it home early.
        site.handles.add(new Site.Handle(id, new Vec3(front + 0.5 - 0.95 * way, y + 0.5, (z0 + z1 + 1) / 2.0), faces, id, rest,
                (live, player) -> live.memory().put(id, Drawers.pull(live, id, travel, WALL_SPEED, WALL_STAY))));
    }

    private static void recall(LiveSite live, String id) {
        if (live.memory().get(id) instanceof Drawers.Errand errand) errand.recall();
    }

    private static void enter(LiveSite live, BossEntity boss) {
        boss.setPerch(live.site.world(new Vec3(-6.5, FEET, 273.5)));
        ((StackerEntity) boss).setArena(new StackerEntity.Arena() {
            @Override
            public Vec3 centre() {
                return live.site.world(new Vec3(0.5, FEET, CZ + 0.5));
            }

            @Override
            public double radius() {
                return RADIUS - 1;
            }

            @Override
            public void setStack(int drawers) {
                for (int i = 0; i < 3; i++) {
                    if (i < drawers) live.unstage("without_" + i);
                    else live.stage("without_" + i);
                }
                live.sound(new BlockPos(0, FEET + 2, CZ), SoundEvents.BARREL_CLOSE, 2f, 0.5f);
            }

            @Override
            public void shut(Vec3 at) {
                Vec3 local = at.subtract(centre());
                recall(live, WALL[(local.x < 0 ? 0 : 2) + (local.z < 0 ? 0 : 1)]);
            }

            @Override
            public void shutAll() {
                for (String id : WALL) recall(live, id);
            }
        });
    }
}
