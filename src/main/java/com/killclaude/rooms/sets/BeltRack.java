package com.killclaude.rooms.sets;

import com.killclaude.combat.belt.BeltBlock;
import com.killclaude.combat.belt.BeltSwitchEntity;
import com.killclaude.combat.belt.BeltTuning;
import com.killclaude.combat.belt.Belts;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A layout's belts, switches and presses during a run. Every switch of a room turns all belts of that room. Server thread only. */
final class BeltRack {
    private static final String KEY = "belt_rack";
    private static final double NEAR = 56;
    /** For this long, what falls into a chute was sent there by whoever turned the belts. */
    private static final int CREDIT = 300;

    private final LiveSite live;
    private final Layout layout;
    private final List<Post> posts = new ArrayList<>();
    private final List<Stamp> stamps = new ArrayList<>();
    /** Rooms whose belts run the other way than they were built. */
    private final Set<String> turned = new HashSet<>();
    private @Nullable ServerPlayer turner;
    private int turnedAt;
    private int ticks;

    private static final class Post {
        final Piece.SwitchSpot spec;
        @Nullable BeltSwitchEntity target;

        Post(Piece.SwitchSpot spec) {
            this.spec = spec;
        }
    }

    private static final class Stamp {
        final Piece.Press spec;
        final AABB under;
        /** When one that waits comes down, or -1. */
        int due = -1;
        int restsUntil;
        int liftAt = -1;

        Stamp(Piece.Press spec, AABB under) {
            this.spec = spec;
            this.under = under;
        }
    }

    private BeltRack(LiveSite live, Layout layout) {
        this.live = live;
        this.layout = layout;
        layout.switches.forEach(s -> posts.add(new Post(s)));
        layout.presses.forEach(p -> stamps.add(new Stamp(p, live.site.world(p.under()))));
    }

    static void start(LiveSite live, Layout layout) {
        BeltRack rack = new BeltRack(live, layout);
        live.memory().put(KEY, rack);
        if (!rack.posts.isEmpty()) live.after(1, rack::tick);
    }

    static BeltRack of(LiveSite live) {
        return (BeltRack) live.memory().get(KEY);
    }

    /** Who sent things down the chutes a moment ago, if anybody did. */
    @Nullable ServerPlayer turner() {
        return turner != null && !turner.isRemoved() && ticks - turnedAt < CREDIT ? turner : null;
    }

    private void tick() {
        live.after(1, this::tick);
        ticks++;
        List<ServerPlayer> here = live.playersHere();
        if (ticks % 10 == 0) {
            for (Post post : posts) {
                if (post.target != null && !post.target.isRemoved()) continue;
                Vec3 at = live.site.world(post.spec.at());
                if (!near(here, at) || !live.level.isPositionEntityTicking(BlockPos.containing(at))) continue;
                post.target = BeltSwitchEntity.put(live.level, at, by -> hit(post.spec.room(), by));
                post.target.addTag(Site.RUN_TAG);
            }
        }
        for (Stamp stamp : stamps) stamp(stamp, here);
    }

    private static boolean near(List<ServerPlayer> here, Vec3 at) {
        return here.stream().anyMatch(p -> p.position().closerThan(at, NEAR));
    }

    // ---- Belts --------------------------------------------------------------------------------------

    private void hit(String room, ServerPlayer by) {
        turner = by;
        turnedAt = ticks;
        turn(room, !turned.contains(room));
    }

    /** @param other whether they run the other way than they were built */
    void turn(String room, boolean other) {
        if (!(other ? turned.add(room) : turned.remove(room))) return;
        for (BlockPos cell : layout.belts.getOrDefault(room, List.of())) {
            BlockState built = live.site.authored(cell);
            live.set(cell, other ? built.setValue(BeltBlock.FACING, built.getValue(BeltBlock.FACING).getOpposite()) : built);
        }
        for (Post post : posts) {
            if (post.spec.room().equals(room)) live.sound(BlockPos.containing(post.spec.at()), SoundEvents.PISTON_CONTRACT, 0.8f, 0.6f);
        }
    }

    // ---- Presses ------------------------------------------------------------------------------------

    private void stamp(Stamp stamp, List<ServerPlayer> here) {
        if (stamp.liftAt == ticks) {
            stamp.liftAt = -1;
            stamp.spec.head().forEach(cell -> live.set(cell, Sculpt.AIR));
        }
        Vec3 middle = stamp.under.getCenter();
        if (!near(here, middle)) return;
        int left;
        if (stamp.spec.waits()) {
            if (stamp.due < 0 && ticks >= stamp.restsUntil && !live.level.getEntitiesOfClass(LivingEntity.class, stamp.under,
                    e -> e instanceof BossEntity b ? !b.isFreed() && !b.isDown() && stamp.under.contains(b.position().add(0, 0.1, 0)) : e instanceof ServerPlayer p && !p.isSpectator()).isEmpty()) {
                stamp.due = ticks + BeltTuning.PRESS_WAITS;
            }
            if (stamp.due < 0) return;
            left = stamp.due - ticks;
        } else {
            left = BeltTuning.PRESS_EVERY - 1 - Math.floorMod(ticks + stamp.spec.offset(), BeltTuning.PRESS_EVERY);
        }
        if (left > BeltTuning.PRESS_WARNING) return;
        if (left > 0) {
            // Sand trickles out of it, and it creaks.
            if (left % 2 == 0) live.level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()), middle.x, stamp.under.minY + 4.9, middle.z, 10, stamp.under.getXsize() * 0.3, 0, stamp.under.getZsize() * 0.3, 0);
            if (left == BeltTuning.PRESS_WARNING || left == BeltTuning.PRESS_WAITS) live.level.playSound(null, BlockPos.containing(middle), SoundEvents.PISTON_EXTEND, net.minecraft.sounds.SoundSource.BLOCKS, 1f, 0.5f);
            return;
        }
        stamp.due = -1;
        stamp.restsUntil = ticks + BeltTuning.PRESS_RESTS;
        stamp.liftAt = ticks + BeltTuning.PRESS_DOWN;
        int low = stamp.spec.head().stream().mapToInt(BlockPos::getY).min().orElseThrow();
        for (BlockPos cell : stamp.spec.head()) live.set(cell, cell.getY() == low ? BuildingBlocks.HAZARD_STRIPE.get().defaultBlockState() : layout.set.look().shaft);
        live.level.playSound(null, BlockPos.containing(middle), SoundEvents.ANVIL_LAND, net.minecraft.sounds.SoundSource.BLOCKS, 0.7f, 0.5f);
        live.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SMOOTH_SANDSTONE.defaultBlockState()), middle.x, stamp.under.minY + 0.2, middle.z, 40, stamp.under.getXsize() * 0.4, 0.1, stamp.under.getZsize() * 0.4, 0.1);
        Belts.press(live.level, stamp.under, turner());
    }
}
