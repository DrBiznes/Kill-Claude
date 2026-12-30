package com.killclaude.rooms.content.onboarding.hidden.line_of_sight;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.KcIds;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.StargazerEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * What the Stargazer's fight needs of the last room of Line of Sight (docs/BOSSES.md §3): a round floor of six slabs round
 * a middle, each of which can crack, go and come back, cover, and anchors to swing on. The room round it belongs to
 * {@link LineOfSight}. The Stargazer says which slabs are there; this knows what a slab is made of.
 */
final class StargazerArena {
    private StargazerArena() {}

    static final int FLOOR = 9;
    /** Six slabs like the petals of a flower, each under an anchor. What is between and inside them is the middle. */
    private static final int SLABS = 6, MIDDLE = SLABS;
    private static final double OUTER = 18.6, INNER = 6, HALF = 20;
    private static final int CZ = 212, LEDGE = 197;
    static final Vec3 LEDGE_SPOT = new Vec3(0.5, FLOOR, 193.5);
    private static final Vec3 CENTRE = new Vec3(0.5, FLOOR, CZ + 0.5);
    /** One over each slab, and one higher up in the middle of the room. Then two that lead up and out. */
    private static final int[][] ANCHORS = {{11, 22, 212}, {6, 22, 221}, {-6, 22, 221}, {-11, 22, 212}, {-6, 22, 203}, {6, 22, 203}, {0, 27, 212}};
    private static final int[] HIGH = {9, 27, 215}, LAST = {0, 30, 229};
    /** The floor's columns, by the piece they belong to: the slabs, then the middle. */
    private static final List<List<BlockPos>> CELLS = cells();

    private static final int THERE = 1, CRACKED = 2;

    static void build(Site site, Sculpt s) {
        for (int piece = 0; piece <= SLABS; piece++) {
            for (BlockPos c : CELLS.get(piece)) {
                // A darker line round every slab shows where the floor comes apart.
                s.set(c.getX(), FLOOR - 1, c.getZ(), piece < SLABS && rim(c.getX(), c.getZ()) ? Blocks.POLISHED_DEEPSLATE.defaultBlockState()
                        : s.look.floor.at(c.getX(), FLOOR - 1, c.getZ(), s.seed, s.depth));
            }
        }
        // On four of the slabs, well inside them.
        for (int slab : new int[] {1, 2, 4, 5}) {
            Vec3 at = spot(slab, 14.5);
            Halls.cover(s, Mth.floor(at.x), FLOOR, Mth.floor(at.z));
        }
        for (int[] a : ANCHORS) Halls.anchor(s, a[0], a[1], a[2]);
        Halls.anchor(s, HIGH[0], HIGH[1], HIGH[2]);
        Halls.anchor(s, LAST[0], LAST[1], LAST[2]);
        site.hook("exam", LEDGE_SPOT, new BlockPos(0, 23, 228), pos(ANCHORS[4]), pos(HIGH), pos(LAST));
        site.arrival("boss", LEDGE_SPOT.x, LEDGE_SPOT.y, LEDGE_SPOT.z, 0);
        // Who joins it stands on a slab, or in the middle while that is there. The fight only sends them where there is a floor.
        List<Site.Spawn> spawns = new ArrayList<>(List.of(ground(-4, FLOOR, 209), ground(4, FLOOR, 209), ground(0, FLOOR, 217)));
        for (int slab = 0; slab < SLABS; slab++) {
            Vec3 at = spot(slab, 10);
            spawns.add(ground(Mth.floor(at.x), FLOOR, Mth.floor(at.z)));
        }
        site.fights.add(new Site.Fight("exam", box(-17, FLOOR, 199, 17, FLOOR + 4, 230), List.of("exam_in"), List.of("exam_out"), spawns,
                0, BossEntity.ROUNDS, false, null, StargazerArena::free));
        site.bosses.put("exam", new Site.Boss(KcIds.STARGAZER, new Vec3(0.5, FLOOR + 7.5, 216.5), StargazerArena::enter, StargazerArena::roundLost,
                player -> {}, List.of(
                        List.of(EnemyEntities.TOKEN.id(), EnemyEntities.TOKEN.id(), EnemyEntities.PING.id()),
                        List.of(EnemyEntities.CURSOR.id(), EnemyEntities.POP_UP.id(), EnemyEntities.POP_UP.id()),
                        List.of(EnemyEntities.PING.id(), EnemyEntities.PING.id(), EnemyEntities.POP_UP.id()))));
    }

    private static BlockPos pos(int[] p) {
        return new BlockPos(p[0], p[1], p[2]);
    }

    // ---------------------------------------------------------------- the floor's pieces

    /** Which way a slab lies from the middle, in degrees: 0 is east, 90 south. */
    private static double bearing(int slab) {
        return slab * 360.0 / SLABS;
    }

    /** A spot on a slab's middle line, this far out. Level coordinates, at foot height. */
    private static Vec3 spot(int slab, double out) {
        double a = Math.toRadians(bearing(slab));
        return new Vec3(0.5 + Math.cos(a) * out, FLOOR, CZ + 0.5 + Math.sin(a) * out);
    }

    /** The piece this column of the floor belongs to, or -1 if the fight leaves it alone. */
    private static int piece(int x, int z) {
        double r = Math.hypot(x, z - CZ);
        if (r > OUTER || z <= LEDGE) return -1;
        if (r <= INNER) return MIDDLE;
        double degrees = Math.toDegrees(Math.atan2(z - CZ, x));
        int slab = Math.floorMod(Math.round((float) (degrees * SLABS / 360)), SLABS);
        return Math.abs(Mth.wrapDegrees(degrees - bearing(slab))) <= HALF ? slab : MIDDLE;
    }

    /** On the edge of its slab. */
    private static boolean rim(int x, int z) {
        int piece = piece(x, z);
        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (piece(x + d[0], z + d[1]) != piece) return true;
        return false;
    }

    private static List<List<BlockPos>> cells() {
        List<List<BlockPos>> out = new ArrayList<>();
        for (int i = 0; i <= SLABS; i++) out.add(new ArrayList<>());
        for (int x = -20; x <= 20; x++) {
            for (int z = LEDGE + 1; z <= 233; z++) {
                int piece = piece(x, z);
                if (piece >= 0) out.get(piece).add(new BlockPos(x, FLOOR - 1, z));
            }
        }
        return out;
    }

    /** Puts a piece there, cracks it or takes it away, with whatever stands on it. */
    private static void paint(LiveSite live, int piece, int state) {
        for (BlockPos c : CELLS.get(piece)) {
            BlockState floor = state == 0 ? Sculpt.AIR : state == CRACKED
                    ? ((c.getX() + c.getZ() & 1) == 0 ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.CRACKED_STONE_BRICKS).defaultBlockState() : authored(live, c);
            live.set(c, floor);
            for (int y = 1; y <= 3; y++) live.set(c.above(y), state == 0 ? Sculpt.AIR : authored(live, c.above(y)));
        }
    }

    private static BlockState authored(LiveSite live, BlockPos at) {
        BlockState state = live.site.authored(at);
        return state == null ? Sculpt.AIR : state;
    }

    private static int state(int up, int cracked, int piece) {
        return (up >> piece & 1) == 0 ? 0 : (cracked >> piece & 1) != 0 ? CRACKED : THERE;
    }

    // ---------------------------------------------------------------- the fight

    private static void enter(LiveSite live, BossEntity boss) {
        List<BlockPos> anchors = Arrays.stream(ANCHORS).map(a -> live.site.world(pos(a))).toList();
        // By the way out, clear of the last pull.
        boss.setPerch(live.site.world(new Vec3(-8.5, 24.5, 221.5)));
        ((StargazerEntity) boss).setArena(new StargazerEntity.Arena() {
            /** What the floor is now. A boss that is put back finds it as the last one left it. */
            private int up = -1, cracked;

            @Override
            public Vec3 centre() {
                return live.site.world(CENTRE);
            }

            @Override
            public double floorRadius(int round) {
                return OUTER;
            }

            @Override
            public List<BlockPos> anchors() {
                return anchors;
            }

            @Override
            public void setAnchor(BlockPos at, boolean on) {
                live.set(at.subtract(live.site.origin), on ? Halls.anchorBlock() : Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            }

            @Override
            public int slabs() {
                return SLABS;
            }

            @Override
            public Vector3f slabShape() {
                return new Vector3f((float) INNER, (float) OUTER, (float) HALF);
            }

            @Override
            public Vec3 slabMiddle(int slab) {
                return live.site.world(spot(slab, 12));
            }

            @Override
            public int pieceAt(Vec3 at) {
                BlockPos local = BlockPos.containing(at).subtract(live.site.origin);
                return piece(local.getX(), local.getZ());
            }

            @Override
            public void floor(int nowUp, int nowCracked) {
                boolean went = false, came = false;
                for (int piece = 0; piece <= SLABS; piece++) {
                    int before = up < 0 ? -1 : state(up, cracked, piece), now = state(nowUp, nowCracked, piece);
                    if (before == now) continue;
                    paint(live, piece, now);
                    if (before < 0) continue;
                    went |= now == 0;
                    came |= before == 0;
                    if (now == 0) dust(live, piece);
                    if (now == CRACKED) live.sound(CELLS.get(piece).get(CELLS.get(piece).size() / 2), SoundEvents.DEEPSLATE_BREAK, 2.5f, 0.5f);
                }
                up = nowUp;
                cracked = nowCracked;
                BlockPos middle = BlockPos.containing(CENTRE);
                if (went) {
                    live.sound(middle, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, 0.6f);
                    fallers(live, nowUp);
                }
                if (came) live.sound(middle, SoundEvents.PISTON_EXTEND, 2f, 0.6f);
            }

            @Override
            public void coming(int pieces) {
                for (int piece = 0; piece <= SLABS; piece++) {
                    if ((pieces >> piece & 1) == 0) continue;
                    List<BlockPos> cells = CELLS.get(piece);
                    for (int i = (int) (live.level.getGameTime() % 5); i < cells.size(); i += 5) {
                        Vec3 at = live.site.world(Vec3.atCenterOf(cells.get(i)));
                        live.level.sendParticles(ParticleTypes.GLOW, at.x, at.y + 0.6, at.z, 1, 0.3, 0.1, 0.3, 0);
                    }
                }
                if ((int) (live.level.getGameTime() % 5) == 0) live.sound(BlockPos.containing(CENTRE), SoundEvents.AMETHYST_BLOCK_CHIME, 2f, 1.2f);
            }
        });
    }

    /** Whoever was last on a piece that went, or is in the air, comes back on the ledge by the entrance: that never goes. */
    private static void fallers(LiveSite live, int up) {
        for (ServerPlayer player : live.playersHere()) {
            Vec3 last = live.lastGround(player);
            BlockPos local = BlockPos.containing(last).subtract(live.site.origin);
            int piece = piece(local.getX(), local.getZ());
            if (!player.onGround() || piece >= 0 && (up >> piece & 1) == 0) live.safeAt(player, live.site.world(LEDGE_SPOT));
        }
    }

    private static void dust(LiveSite live, int piece) {
        List<BlockPos> cells = CELLS.get(piece);
        for (int i = 0; i < cells.size(); i += 4) {
            Vec3 at = live.site.world(Vec3.atCenterOf(cells.get(i)));
            live.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE_TILES.defaultBlockState()), at.x, at.y, at.z, 4, 0.4, 0.3, 0.4, 0.05);
        }
    }

    private static void roundLost(LiveSite live, int round) {
        live.run.say(Component.translatable("killclaude.boss.stargazer.round" + round));
    }

    /** It is free: what is left of the floor goes, and you leave by the ceiling. Whoever falls is back on the ledge by the entrance. */
    private static void free(LiveSite live) {
        live.run.say(Component.translatable("killclaude.boss.stargazer.free"));
        BlockPos middle = BlockPos.containing(CENTRE);
        live.after(90, () -> {
            for (int piece = 0; piece <= SLABS; piece++) if (!live.level.getBlockState(live.site.world(CELLS.get(piece).get(0))).isAir()) paint(live, piece, CRACKED);
            live.sound(middle, SoundEvents.DEEPSLATE_BREAK, 3f, 0.5f);
        });
        live.after(135, () -> {
            for (int piece = 0; piece <= SLABS; piece++) paint(live, piece, 0);
            live.sound(middle, SoundEvents.GENERIC_EXPLODE.value(), 1.4f, 0.6f);
            for (ServerPlayer player : live.playersHere()) live.safeAt(player, live.site.world(LEDGE_SPOT));
        });
    }
}
