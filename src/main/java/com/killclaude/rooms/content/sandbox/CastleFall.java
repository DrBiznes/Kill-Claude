package com.killclaude.rooms.content.sandbox;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Beach;
import com.killclaude.rooms.style.Monument;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The biggest sandcastle ever comes down (docs/layers/sandbox/README.md §3): the top bucket drops into the middle one, both drop into the
 * lowest, and that one breaks up from its rim down and spills over the wall. The hall under it stays free until then, so nobody is buried.
 *
 * <p>Every step is a stage, worked out from the castle as {@link Massing} built it. A step only holds the blocks that differ from the last.
 */
final class CastleFall {
    /** Counted from the court's floor: where the middle and the top bucket stand on the one below. */
    private static final int MIDDLE = 26, TOP = 46;
    /** How far each drops: until its battlements are gone. */
    private static final int TOP_DROPS = 20, MIDDLE_DROPS = 23;
    /** The lowest one goes in so many pieces, so often. */
    private static final int PIECES = 10, PIECE_EVERY = 4, PAUSE = 8;
    private static final int FEET = Sandbox.COURT + 1;

    private final Site site;
    private final int top;
    private final List<Consumer<LiveSite>> steps = new ArrayList<>();
    private final List<Integer> at = new ArrayList<>();
    private int length = 1;

    /** Authors all stages. */
    CastleFall(Site site) {
        this.site = site;
        this.top = site.volume.bounds()[4];
        for (int k = 1; k <= TOP_DROPS; k++) sink(k, 0, k);
        lands(TOP, 9);
        for (int k = 1; k <= MIDDLE_DROPS; k++) sink(TOP_DROPS, k, k);
        lands(MIDDLE, 14);
        for (int k = 0; k < PIECES; k++) piece(k);
        site.stage("rubble", CastleFall::rubble);
    }

    /** Ticks from the bell until the court is bare. */
    int length() {
        return length;
    }

    void start(LiveSite live) {
        for (int i = 0; i < steps.size(); i++) {
            Consumer<LiveSite> step = steps.get(i);
            live.after(at.get(i), () -> step.accept(live));
        }
    }

    private void then(int wait, Consumer<LiveSite> step) {
        at.add(length);
        steps.add(step);
        length += wait;
    }

    // ---- What stands ------------------------------------------------------------------------------

    /** Of the top bucket and its flag, and not the battlements it stands behind. */
    private static boolean ofTop(double d, int up) {
        return up >= TOP && (d < 9.2 || up >= TOP + 3);
    }

    private static boolean ofMiddle(double d, int up) {
        return up >= MIDDLE && !ofTop(d, up) && (d < 14.2 || up >= MIDDLE + 3);
    }

    private BlockState built(int x, int up, int z) {
        return up + FEET > top ? Sculpt.AIR : site.volume.isAir(x, up + FEET, z) ? Sculpt.AIR : site.volume.at(x, up + FEET, z);
    }

    /** @param a how far the top bucket has dropped into the middle one. @param b how far that has dropped into the lowest */
    private BlockState during(int x, int up, int z, int a, int b) {
        if (up < MIDDLE) return built(x, up, z);
        double d = Math.hypot(x + 0.5, z + 0.5);
        if (ofTop(d, up + a + b)) {
            // Hidden in the one below as soon as it is past its rim.
            BlockState state = built(x, up + a + b, z);
            if (!state.isAir() && up + b >= TOP - 2) return state;
        }
        if (ofMiddle(d, up + b)) {
            BlockState state = built(x, up + b, z);
            if (!state.isAir()) return state;
        }
        return ofTop(d, up) || ofMiddle(d, up) ? Sculpt.AIR : built(x, up, z);
    }

    private void sink(int a, int b, int k) {
        String id = "sink_" + (a + b);
        int a0 = b > 0 ? a : a - 1, b0 = b > 0 ? b - 1 : 0;
        site.stage(id, o -> Court.inside((x, z) -> {
            for (int up = MIDDLE; up <= top - FEET; up++) {
                BlockState now = during(x, up, z, a, b);
                if (now != during(x, up, z, a0, b0)) o.set(x, up + FEET, z, now);
            }
        }));
        int rim = b > 0 ? MIDDLE : TOP;
        double wide = b > 0 ? 12 : 8;
        // It gives way slowly, and then all at once.
        then(Math.max(1, 4 - k / 3), live -> {
            live.stage(id);
            if (k % 2 == 1) ring(live, rim, wide, 10, 0.4);
            if (k % 4 == 1) live.sound(new BlockPos(0, FEET + rim, 0), SoundEvents.SAND_BREAK, 4f, 0.5f);
        });
    }

    private void lands(int up, double wide) {
        then(PAUSE, live -> {
            ring(live, up, wide, 24, 1.6);
            crumbs(live, up + 2, wide + 1, 16);
            live.sound(new BlockPos(0, FEET + up, 0), SoundEvents.GENERIC_EXPLODE.value(), 4f, 0.5f);
        });
    }

    /** Which piece of the lowest bucket a block goes with: from the top, with a ragged edge that starts on one side. */
    private static int pieceOf(int x, int up, int z) {
        double ragged = (Noise.fbm(83, x / 6.0 + up / 9.0, z / 6.0, 2) - 0.5) * 16 + Math.cos(Math.atan2(z, x) - 0.8) * 4;
        double part = (MIDDLE + 6 - up - ragged) / (MIDDLE + 8.0) * PIECES;
        // Near the floor all at once: the monument may have bloomed there by then.
        return up < Monument.HEIGHT ? PIECES - 1 : Math.max(0, Math.min(PIECES - 1, (int) part));
    }

    private void piece(int k) {
        String id = "fall_" + k;
        site.stage(id, o -> Court.inside((x, z) -> {
            for (int up = 0; up <= top - FEET; up++) {
                if (pieceOf(x, up, z) == k && (up < Monument.HEIGHT || !during(x, up, z, TOP_DROPS, MIDDLE_DROPS).isAir())) o.set(x, up + FEET, z, Sculpt.AIR);
            }
        }));
        then(PIECE_EVERY, live -> {
            live.stage(id);
            int up = Math.max(2, MIDDLE - k * MIDDLE / PIECES);
            ring(live, up, 16, 20, 1);
            crumbs(live, up + 1, 17, 9);
            if (k == PIECES / 2) live.stage("rubble");
            live.sound(new BlockPos(0, FEET + up, 0), SoundEvents.SAND_BREAK, 4f, 0.5f);
            if (k % 3 == 0) live.sound(new BlockPos(0, FEET + up, 0), SoundEvents.GENERIC_EXPLODE.value(), 3f, 0.6f);
        });
    }

    /** What spilled over the wall: heaps on it and down its outside, but not before a gate. The court itself stays flat for the fight. */
    private static void rubble(Sculpt o) {
        for (int x = -35; x <= 35; x++) for (int z = -35; z <= 35; z++) {
            double d = Math.hypot(x + 0.5, z + 0.5);
            if (d <= Court.GONE + 0.5 || d > 34 || Math.min(Math.abs(x), Math.abs(z)) < 7) continue;
            int high = (int) Math.round(8 + 9 * Noise.fbm(84, x / 6.0, z / 6.0, 2) - Math.abs(d - 29.5) * 1.1);
            for (int up = 8; up < high; up++) o.set(x, FEET + up, z, Beach.CASTLE.at(x, FEET + up, z, 0, 0));
        }
    }

    // ---- Dust and pieces --------------------------------------------------------------------------

    private static void ring(LiveSite live, int up, double wide, int many, double speed) {
        var sand = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8 + up;
            Vec3 at = live.site.world(new Vec3(0.5 + Math.cos(a) * wide, FEET + up, 0.5 + Math.sin(a) * wide));
            // To everybody, however far below they stand. The cloud is one, sent outward.
            for (ServerPlayer player : live.playersHere()) {
                live.level.sendParticles(player, sand, true, at.x, at.y, at.z, many, 1.5, 1.2, 1.5, 0.1);
                live.level.sendParticles(player, ParticleTypes.CLOUD, true, at.x, at.y, at.z, 0, Math.cos(a), 0.1, Math.sin(a), 0.25 * speed);
            }
        }
    }

    /** Lumps that fly out over the court. They hurt nobody, and are gone where they land. */
    private static void crumbs(LiveSite live, int up, double wide, int many) {
        for (int i = 0; i < many; i++) {
            double a = i * Math.PI * 2 / many + up, out = 0.25 + live.level.random.nextDouble() * 0.35;
            BlockPos from = BlockPos.containing(live.site.world(new Vec3(Math.cos(a) * wide, FEET + up, Math.sin(a) * wide)));
            if (!live.level.getBlockState(from).isAir()) continue;
            FallingBlockEntity lump = FallingBlockEntity.fall(live.level, from, (i % 3 == 0 ? Blocks.CUT_RED_SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState());
            lump.disableDrop();
            lump.setDeltaMovement(Math.cos(a) * out, 0.35, Math.sin(a) * out);
        }
    }
}
