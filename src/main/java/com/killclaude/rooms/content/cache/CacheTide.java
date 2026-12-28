package com.killclaude.rooms.content.cache;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Show;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/**
 * The tide in a run (docs/layers/cache/README.md §3): the wheel sends it up or down, a layer of blocks a second, and the rafts
 * go with it. Every block goes through {@link LiveSite#set}, so the run takes the water out again however it ends.
 *
 * <p>Water that is put beside an empty block flows into it. So each layer is worked out from the level itself, right up to the
 * nearest wall, tunnels included. {@link Tide} is the same with a plain ring, for the playground's plot.
 */
final class CacheTide extends Show {
    static final int LOW = Cache.LAGOON_WATER, HIGH = Cache.SAND - 1;
    /** Further out than this no tide may get. {@code CacheGameTests} asks. */
    static final int LIMIT = 68;
    private static final int TICKS = 20;
    private static final String KEY = "tide";

    private static final Map<Site, List<List<BlockPos>>> LAYERS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** The highest layer with water in it, and where it is going. */
    private int at = LOW, want = LOW, wait;
    private boolean over;

    private CacheTide(LiveSite live) {
        super(live);
        live.memory().put(KEY, this);
        if (!live.facts().has(KEY, "high")) return;
        want = HIGH;
        while (at < HIGH) rise();
    }

    static void setup(LiveSite live) {
        live.play(new CacheTide(live));
    }

    static CacheTide of(LiveSite live) {
        return (CacheTide) live.memory().get(KEY);
    }

    /** The wheel. */
    void turn() {
        if (!over) send(want == LOW);
    }

    /** For the last fight. */
    void lowForGood() {
        over = true;
        if (want == HIGH) send(false);
    }

    private void send(boolean high) {
        want = high ? HIGH : LOW;
        site.facts().set(KEY, "high", high ? 1 : 0);
        wait = TICKS;
        for (int side = -1; side <= 1; side += 2) site.sound(new BlockPos(side * 50, HIGH, 20), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(0).value(), 5, high ? 0.85f : 0.65f);
        foam();
    }

    @Override
    protected boolean play() {
        if (at == want || --wait > 0) return false;
        wait = TICKS;
        if (at < want) rise();
        else fall();
        foam();
        return false;
    }

    private void rise() {
        at++;
        // First the rafts, or whoever stands on one is in the water for a moment.
        for (ServerPlayer player : site.playersHere()) {
            Vec3 feet = player.position().subtract(Vec3.atLowerCornerOf(site.site.origin));
            BlockPos on = BlockPos.containing(feet.x, at, feet.z);
            if (feet.y > at && feet.y < at + 1.9 && CacheLagoon.RAFTS.contains(on.atY(LOW))) player.teleportTo(player.getX(), site.site.origin.getY() + at + 2.05, player.getZ());
        }
        rafts(at + 1, at);
        for (BlockPos cell : layers(site.site).get(at - LOW - 1)) if (state(cell).isAir()) site.set(cell, Blocks.WATER.defaultBlockState());
    }

    private void fall() {
        for (BlockPos cell : layers(site.site).get(at - LOW - 1)) if (state(cell).is(Blocks.WATER)) site.set(cell, Blocks.AIR.defaultBlockState());
        rafts(at, at + 1);
        at--;
    }

    /** From one layer to another. */
    private void rafts(int to, int from) {
        for (BlockPos cell : CacheLagoon.RAFTS) {
            site.set(cell.atY(to), CacheLagoon.raft(cell));
            site.set(cell.atY(from), Blocks.AIR.defaultBlockState());
        }
    }

    private BlockState state(BlockPos cell) {
        return site.level.getBlockState(site.site.world(cell));
    }

    private void foam() {
        for (int i = 0; i < 72; i++) {
            double a = Math.PI * 2 * i / 72, r = i % 2 == 0 ? Cache.LAGOON_IN + 0.7 : Cache.LAGOON_OUT - 0.4;
            Vec3 p = site.site.world(new Vec3(Math.cos(a) * r, at + 1.1, Math.sin(a) * r));
            site.level.sendParticles(ParticleTypes.SPLASH, p.x, p.y, p.z, 5, 0.6, 0.1, 0.6, 0.05);
        }
    }

    /** What each layer above the low water fills, lowest first. */
    static List<List<BlockPos>> layers(Site site) {
        return LAYERS.computeIfAbsent(site, CacheTide::flood);
    }

    private static List<List<BlockPos>> flood(Site site) {
        Set<BlockPos> wet = reach(site);
        // Nothing below the low water is empty (CacheLagoon.still).
        List<List<BlockPos>> out = new ArrayList<>();
        for (int y = LOW + 1; y <= HIGH; y++) {
            int layer = y;
            out.add(wet.stream().filter(p -> p.getY() == layer).toList());
        }
        return List.copyOf(out);
    }

    /** Every empty block the lagoon's water can get to, up to the high water: up, sideways and down into each hollow on the way. */
    static Set<BlockPos> reach(Site site) {
        Set<BlockPos> wet = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        for (int x = -LIMIT; x <= LIMIT; x++) for (int z = -LIMIT; z <= LIMIT; z++) if (Math.hypot(x, z) <= LIMIT && site.volume.at(x, LOW, z).getFluidState().is(Fluids.WATER)) next.add(new BlockPos(x, LOW, z));
        while (!next.isEmpty()) {
            BlockPos p = next.poll();
            for (Direction way : Direction.values()) {
                BlockPos q = p.relative(way);
                if (q.getY() <= HIGH && Math.hypot(q.getX(), q.getZ()) <= LIMIT && free(site, q) && wet.add(q)) next.add(q);
            }
        }
        return wet;
    }

    /** A raft makes way. */
    private static boolean free(Site site, BlockPos p) {
        return site.volume.isAir(p.getX(), p.getY(), p.getZ()) || p.getY() == LOW + 1 && CacheLagoon.RAFTS.contains(p.atY(LOW));
    }
}
