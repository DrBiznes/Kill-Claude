package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.KcIds;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.StargazerEntity;
import com.killclaude.items.tool.Tool;
import com.killclaude.items.tool.ToolServer;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What the Stargazer's fight needs of the last room of Line of Sight (docs/BOSSES.md §3): a round floor in three
 * rings that goes a ring at a time, cover, and anchors to swing on. The room round it belongs to {@link LineOfSight}.
 */
final class StargazerArena {
    private StargazerArena() {}

    static final int FLOOR = 9;
    /** The floor's rings, outside in, by radius. The ledge by the entrance stays. */
    private static final double[] RINGS = {18.6, 13, 7.5, -1};
    private static final int CZ = 212, LEDGE = 197;
    static final Vec3 LEDGE_SPOT = new Vec3(0.5, FLOOR, 193.5);
    private static final Vec3 CENTRE = new Vec3(0.5, FLOOR, CZ + 0.5);
    /** In a ring over the edge of the middle, and one higher up in the middle of the room. Then two that lead up and out. */
    private static final int[][] ANCHORS = {{11, 22, 212}, {6, 22, 221}, {-6, 22, 221}, {-11, 22, 212}, {-6, 22, 203}, {6, 22, 203}, {0, 27, 212}};
    private static final int[] HIGH = {9, 27, 215}, LAST = {0, 30, 229};

    static void build(Site site, Sculpt s) {
        for (int x = -20; x <= 20; x++) {
            for (int z = LEDGE + 1; z <= 233; z++) {
                double r = Math.hypot(x, z - CZ);
                // Seams of a darker block show where it will come apart.
                if (r <= RINGS[0]) s.set(x, FLOOR - 1, z, seam(r) ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : s.look.floor.at(x, FLOOR - 1, z, s.seed, s.depth));
            }
        }
        for (int ring = 0; ring < 3; ring++) {
            int at = ring;
            site.stage("crack_" + ring, o -> ring(o, at, true));
            site.stage("drop_" + ring, o -> ring(o, at, false));
        }
        for (int[] c : new int[][] {{-11, 208}, {11, 208}, {-9, 220}, {9, 220}}) Halls.cover(s, c[0], FLOOR, c[1]);
        for (int[] a : ANCHORS) Halls.anchor(s, a[0], a[1], a[2]);
        Halls.anchor(s, HIGH[0], HIGH[1], HIGH[2]);
        Halls.anchor(s, LAST[0], LAST[1], LAST[2]);
        site.hook("exam", LEDGE_SPOT, new BlockPos(0, 23, 228), pos(ANCHORS[4]), pos(HIGH), pos(LAST));
        site.arrival("boss", LEDGE_SPOT.x, LEDGE_SPOT.y, LEDGE_SPOT.z, 0);
        site.fights.add(new Site.Fight("exam", box(-17, FLOOR, 199, 17, FLOOR + 4, 230), List.of("exam_in"), List.of("exam_out"),
                List.of(ground(-13, FLOOR, 214), ground(13, FLOOR, 214), ground(0, FLOOR, 226), ground(-4, FLOOR, 209), ground(4, FLOOR, 209), ground(0, FLOOR, 217)),
                0, BossEntity.ROUNDS, false, null, StargazerArena::free));
        site.bosses.put("exam", new Site.Boss(KcIds.STARGAZER, new Vec3(0.5, FLOOR + 7.5, 216.5), StargazerArena::enter, StargazerArena::roundLost,
                player -> ToolServer.grant(player, Tool.HOOKSHOT), List.of(
                        List.of(EnemyEntities.TOKEN.id(), EnemyEntities.TOKEN.id(), EnemyEntities.PING.id()),
                        List.of(EnemyEntities.CURSOR.id(), EnemyEntities.POP_UP.id(), EnemyEntities.POP_UP.id()),
                        List.of(EnemyEntities.PING.id(), EnemyEntities.PING.id(), EnemyEntities.POP_UP.id()))));
    }

    private static BlockPos pos(int[] p) {
        return new BlockPos(p[0], p[1], p[2]);
    }

    private static void enter(LiveSite live, BossEntity boss) {
        List<BlockPos> anchors = Arrays.stream(ANCHORS).map(a -> live.site.world(pos(a))).toList();
        // By the way out, clear of the last pull.
        boss.setPerch(live.site.world(new Vec3(-8.5, 24.5, 221.5)));
        ((StargazerEntity) boss).setArena(new StargazerEntity.Arena() {
            @Override
            public Vec3 centre() {
                return live.site.world(CENTRE);
            }

            @Override
            public double floorRadius(int round) {
                return RINGS[round - 1];
            }

            @Override
            public List<BlockPos> anchors() {
                return anchors;
            }

            @Override
            public void setAnchor(BlockPos at, boolean on) {
                live.set(at.subtract(live.site.origin), on ? Halls.anchorBlock() : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }
        });
    }

    private static void roundLost(LiveSite live, int round) {
        live.run.say(Component.translatable("killclaude.boss.stargazer.round" + round));
        // The middle stays, and so does whoever stood on the rest of it.
        drop(live, round - 1, 30, new Vec3(0.5, FLOOR, 208.5));
    }

    /** It is free: the last of the floor goes, and you leave by the ceiling. Whoever falls is back on the ledge by the entrance. */
    private static void free(LiveSite live) {
        live.run.say(Component.translatable("killclaude.boss.stargazer.free"));
        drop(live, 2, 90, LEDGE_SPOT);
    }

    private static void drop(LiveSite live, int ring, int delay, Vec3 back) {
        BlockPos middle = BlockPos.containing(CENTRE);
        live.after(delay, () -> {
            live.stage("crack_" + ring);
            live.sound(middle, SoundEvents.DEEPSLATE_BREAK, 3f, 0.5f);
        });
        live.after(delay + 45, () -> {
            live.stage("drop_" + ring);
            live.sound(middle, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, 0.6f);
            for (ServerPlayer player : live.playersHere()) live.safeAt(player, live.site.world(back));
        });
    }

    private static boolean seam(double r) {
        for (int i = 0; i < 3; i++) if (r <= RINGS[i] && r > RINGS[i] - 1) return true;
        return false;
    }

    private static void ring(Sculpt o, int ring, boolean crack) {
        for (int x = -20; x <= 20; x++) {
            for (int z = LEDGE + 1; z <= 233; z++) {
                double r = Math.hypot(x, z - CZ);
                if (r > RINGS[ring] || r <= RINGS[ring + 1]) continue;
                o.set(x, FLOOR - 1, z, crack ? ((x + z & 1) == 0 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.CRACKED_STONE_BRICKS).defaultBlockState() : Sculpt.AIR);
                // Whatever stands on it goes too.
                if (!crack) for (int y = FLOOR; y <= FLOOR + 2; y++) o.set(x, y, z, Sculpt.AIR);
            }
        }
    }
}
