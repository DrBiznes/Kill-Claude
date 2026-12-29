package com.killclaude.rooms.content.frontier;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What each wool changes on the land (README §2). First: a signal arm goes up, and the lamps along Main Street are lit. Second: the
 * second arm, and a flash flood comes out of the Squeeze and down the Long Hall once, after ten seconds of rumble; then the riverbed
 * is a river with two fords. It throws whoever it meets downstream and hurts nobody. Third: the third arm, and the standing train
 * blows its whistle, which nobody knew it could.
 */
final class Wools {
    private Wools() {}

    private static final int F = Frontier.FLOOR, WATER = F - 1;
    /** The two fords: {x, z} on the river's line. */
    static final int[][] FORDS = {{86, -58}, {135, -33}};
    /** Where the river stops, short of the glare. */
    private static final int END = 204;
    private static final int RUMBLE = 200;
    /** Blocks a tick. */
    private static final double SPEED = 1.4;
    /** The way the water takes: down the hall from the Squeeze, then along the bed. */
    private static final List<Vec3> WAY = way();

    static void build(Site site, Sculpt s, Land land) {
        fords(s, land);
        site.stage("lamps_lit", o -> {
            for (int[] at : Street.LAMPS) o.set(at[0], F + 5, at[1], Blocks.LANTERN);
        });
        for (int k = 0; k < 3; k++) {
            int arm = k;
            site.stage("arm_" + (k + 1), o -> Town.arm(o, arm, true));
        }
        List<BlockPos> wet = new ArrayList<>(), banks = new ArrayList<>();
        river(s, land, wet, banks);
        // In four reaches, so that it fills behind the flood.
        for (int part = 0; part < 4; part++) {
            int from = part == 0 ? -999 : 34 + part * 43, to = part == 3 ? 999 : 34 + (part + 1) * 43;
            site.stage("river_" + part, o -> {
                for (BlockPos p : banks) if (p.getX() >= from && p.getX() < to) o.set(p.getX(), p.getY(), p.getZ(), Blocks.WHITE_TERRACOTTA);
                for (BlockPos p : wet) if (p.getX() >= from && p.getX() < to) o.set(p.getX(), p.getY(), p.getZ(), Blocks.WATER);
            });
        }
        site.onWool = Wools::placed;
        site.camera("river", 70, F + 14, -40, 110, F, -46).camera("ford", 80, F + 4, -50, 90, F, -60);
    }

    /** Stones laid across the bed, a block higher than the rest of it: dry feet when the river runs. */
    private static void fords(Sculpt s, Land land) {
        for (int[] ford : FORDS) for (int dx = -14; dx <= 14; dx++) for (int dz = -14; dz <= 14; dz++) {
            int x = ford[0] + dx, z = ford[1] + dz, top = land.top(x, z);
            // Across the bed, which here runs from the north-west to the south-east.
            if (top == Land.NONE || top >= WATER || Math.abs(dx * 0.5 + dz * 0.86) > 2.2) continue;
            s.box(x, top + 1, z, x, WATER, z, s.roll(x, 0, z, 77) < 0.5 ? Blocks.COBBLESTONE : Blocks.ANDESITE);
        }
    }

    /** Every cell of the bed that holds water, found by walking out from the river's line; and what has to be raised so that none runs off. */
    private static void river(Sculpt s, Land land, List<BlockPos> wet, List<BlockPos> banks) {
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        Set<Long> seen = new HashSet<>();
        for (Vec3 p : WAY) if (p.x >= 34 && p.z > -104) queue.add(new int[] {(int) p.x, (int) p.z});
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            int x = at[0], z = at[1];
            if (!seen.add(BlockPos.asLong(x, 0, z))) continue;
            int top = s.top(x, z, WATER + 1, F - 8);
            if (top >= WATER) continue;
            if (Frontier.toRiver(x, z) > 16 || x > END || top < F - 7) {
                // Too far out, or the edge of the world: a bank instead.
                for (int y = Math.max(top + 1, F - 6); y <= WATER; y++) banks.add(new BlockPos(x, y, z));
                continue;
            }
            for (int y = top + 1; y <= WATER; y++) wet.add(new BlockPos(x, y, z));
            queue.add(new int[] {x + 1, z});
            queue.add(new int[] {x - 1, z});
            queue.add(new int[] {x, z + 1});
            queue.add(new int[] {x, z - 1});
        }
    }

    private static List<Vec3> way() {
        List<Vec3> out = new ArrayList<>();
        double[][] hall = Frontier.HALL;
        List<double[]> points = new ArrayList<>();
        for (int i = hall.length - 1; i >= 0; i--) points.add(new double[] {hall[i][0], hall[i][1], Frontier.YARD + 1});
        for (double[] p : new double[][] {{34, -100}, {62, -72}, {110, -44}, {160, -22}, {END, -12}}) points.add(new double[] {p[0], p[1], F});
        for (int i = 0; i + 1 < points.size(); i++) {
            double[] a = points.get(i), b = points.get(i + 1);
            double length = Math.hypot(b[0] - a[0], b[1] - a[1]);
            for (double t = 0; t < length; t += SPEED) out.add(new Vec3(a[0] + (b[0] - a[0]) * t / length, a[2] + (b[2] - a[2]) * t / length, a[1] + (b[1] - a[1]) * t / length));
        }
        return out;
    }

    /** With this many wools in. Also called when a saved run comes back, and then nothing happens twice. */
    private static void placed(LiveSite live, int count) {
        var facts = live.facts();
        if (count >= 1) {
            live.stage("lamps_lit");
            live.stage("arm_1");
        }
        if (count >= 2) {
            live.stage("arm_2");
            if (facts.mark("progress", "flooded")) flood(live);
            else for (int part = 0; part < 4; part++) live.stage("river_" + part);
        }
        if (count >= 3) {
            live.stage("arm_3");
            if (facts.mark("progress", "whistled")) whistle(live, 0);
        }
    }

    /** The playground's button: what the next wool does, without a wool. Only in a run, because only a run's land can change. */
    static void next(ServerPlayer player) {
        com.killclaude.run.Run run = FrontierWalk.run();
        if (run == null) {
            player.displayClientMessage(Component.literal("Start The Frontier as a run first (Play it)."), false);
            return;
        }
        LiveSite live = run.hub();
        for (int count = 1; count <= 3; count++) if (live.facts().mark("progress", "dev_wool_" + count)) {
            placed(live, count);
            return;
        }
    }

    private static void flood(LiveSite live) {
        BlockPos mouth = new BlockPos(20, Frontier.YARD + 1, -112);
        for (ServerPlayer player : live.playersHere()) player.displayClientMessage(Component.translatable("killclaude.frontier.flood"), false);
        for (int t = 0; t < RUMBLE; t += 20) {
            float loud = 1.5f + t / 40f;
            live.after(t, () -> live.sound(mouth, SoundEvents.GENERIC_EXPLODE.value(), loud, 0.5f));
        }
        live.after(RUMBLE, () -> wave(live, 0));
    }

    /** The front of the water, one step further each tick. Behind it the river is there. */
    private static void wave(LiveSite live, int step) {
        if (step >= WAY.size()) {
            for (int part = 0; part < 4; part++) live.stage("river_" + part);
            return;
        }
        Vec3 local = WAY.get(step), at = live.site.world(local), next = WAY.get(Math.min(WAY.size() - 1, step + 4));
        Vec3 along = next.subtract(local).multiply(1, 0, 1);
        if (along.lengthSqr() > 1e-4) along = along.normalize();
        // Narrow and tall in the Squeeze, wide and low in the open.
        double wide = local.z < -172 ? 2 : local.z < -104 ? 9 : 6;
        live.level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1.5, at.z, 40, wide * 0.5, 1.2, wide * 0.5, 0.05);
        live.level.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 1, at.z, 120, wide * 0.5, 1.5, wide * 0.5, 0.4);
        live.level.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y + 3, at.z, 60, wide * 0.5, 1.5, wide * 0.5, 0);
        if (step % 6 == 0) live.sound(BlockPos.containing(local), SoundEvents.GENERIC_SPLASH, 3, 0.6f);
        for (ServerPlayer player : live.playersHere()) {
            Vec3 feet = player.position();
            if (Math.hypot(feet.x - at.x, feet.z - at.z) > wide + 2 || Math.abs(feet.y - at.y) > 5 || player.isSpectator()) continue;
            player.stopRiding();
            player.setDeltaMovement(along.scale(1.6).add(0, 0.55, 0));
            player.hurtMarked = true;
            player.resetFallDistance();
        }
        // The bed fills reach by reach as the front passes.
        for (int part = 0; part < 4; part++) if (local.z > -104 && local.x >= 34 + (part + 1) * 43 - SPEED && local.x < 34 + (part + 1) * 43) live.stage("river_" + part);
        live.after(1, () -> wave(live, step + 1));
    }

    /** Two short and one long, with steam. */
    private static void whistle(LiveSite live, int note) {
        BlockPos stack = new BlockPos(Town.ENGINE_FRONT - 2, Frontier.YARD + 13, 0);
        Vec3 at = live.site.world(Vec3.atCenterOf(stack));
        live.sound(stack, SoundEvents.NOTE_BLOCK_FLUTE.value(), 10, note == 2 ? 1.26f : 1.5f);
        live.level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y, at.z, note == 2 ? 30 : 10, 0.3, 0.4, 0.3, 0.03);
        if (note == 0) for (ServerPlayer player : live.playersHere()) player.displayClientMessage(Component.translatable("killclaude.frontier.whistle"), false);
        if (note < 6) live.after(note == 1 ? 12 : note < 2 ? 8 : 3, () -> whistle(live, note < 2 ? note + 1 : note + 1));
    }
}
