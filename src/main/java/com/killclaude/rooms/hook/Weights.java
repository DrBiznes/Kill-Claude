package com.killclaude.rooms.hook;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.tool.HookEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The heavy things that hang in a {@link LiveSite} and what brings them down: an anchor of sand once somebody has hold of it,
 * or a sack once {@link #drop} is called. Each cracks, falls, hits what is under it, and is back a while later. A site without
 * any costs nothing. Server thread only.
 */
public final class Weights {
    public static final ResourceLocation HIT = KcIds.id("falling_weight");
    /** Under it when it lands. */
    private static final double RADIUS = 2.4, PLAYER_RADIUS = 1.2, BOSS_REACH = 0.9;
    private static final double DAMAGE = 36, PLAYER_DAMAGE = 3;
    /** What a sack gives you to get out from under it. */
    private static final int SACK_CRACKS = 22;
    private static final DustParticleOptions RING = new DustParticleOptions(new Vector3f(0.62f, 0.24f, 0.08f), 1.3f);

    private enum Phase { HANGING, CRACKING, FALLING, GONE }

    private final class One {
        final Site.Weight spec;
        Phase phase = Phase.HANGING;
        int ticks, hold;
        @Nullable ServerPlayer by;
        final List<FallingBlockEntity> falling = new ArrayList<>();
        /** Where its lowest block was last. */
        Vec3 at = Vec3.ZERO;

        One(Site.Weight spec) {
            this.spec = spec;
        }

        List<BlockPos> cells() {
            List<BlockPos> out = new ArrayList<>(spec.with());
            out.add(spec.pos());
            return out;
        }
    }

    private final LiveSite live;
    private final Map<BlockPos, One> all = new LinkedHashMap<>();

    public Weights(LiveSite live) {
        this.live = live;
        for (Site.Weight weight : live.site.weights) all.put(weight.pos(), new One(weight));
    }

    public void tick(List<ServerPlayer> here) {
        if (all.isEmpty()) return;
        for (ServerPlayer player : here) {
            HookEntity hook = HookEntity.live(player);
            BlockPos held = hook == null ? null : hook.anchorHeld();
            One one = held == null ? null : all.get(held.subtract(live.site.origin));
            if (one != null && one.spec.hold() > 0) crack(one, player, one.spec.hold());
        }
        for (One one : all.values()) {
            one.ticks++;
            switch (one.phase) {
                case CRACKING -> cracking(one);
                case FALLING -> falling(one);
                case GONE -> comeBack(one);
                default -> {}
            }
        }
    }

    /** Brings one down as if somebody had cut it loose, if it hangs there now. */
    public void drop(BlockPos local, @Nullable ServerPlayer by) {
        One one = all.get(local);
        if (one != null) crack(one, by, SACK_CRACKS);
    }

    /** Whether it is on its way down or about to be, for a boss that wants to be under it. */
    public boolean isComingDown(BlockPos local) {
        One one = all.get(local);
        return one != null && (one.phase == Phase.CRACKING || one.phase == Phase.FALLING);
    }

    public boolean isHanging(BlockPos local) {
        One one = all.get(local);
        return one != null && one.phase == Phase.HANGING;
    }

    /** Nothing is left in the air when the run ends. The blocks are the site's to put back. */
    public void end() {
        for (One one : all.values()) one.falling.forEach(Entity::discard);
    }

    private void crack(One one, @Nullable ServerPlayer by, int hold) {
        if (one.phase != Phase.HANGING) return;
        one.phase = Phase.CRACKING;
        one.ticks = 0;
        one.hold = hold;
        one.by = by;
        if (live.site.authored(one.spec.pos()).is(HookParts.CRUMBLING_ANCHOR.get())) live.set(one.spec.pos(), HookParts.crumbling(true));
        live.sound(one.spec.pos(), SoundEvents.SUSPICIOUS_SAND_BREAK, 1.6f, 0.7f);
    }

    private void cracking(One one) {
        Vec3 at = live.site.world(Vec3.atCenterOf(one.spec.pos()));
        if (one.ticks % 2 == 0) live.level.sendParticles(sand(one.spec.pos()), at.x, at.y - 0.5, at.z, 2 + 5 * one.ticks / one.hold, 0.3, 0.05, 0.3, 0);
        if (one.ticks % 8 == 0) live.sound(one.spec.pos(), SoundEvents.SAND_BREAK, 0.9f, 0.8f + 0.7f * one.ticks / one.hold);
        if (one.ticks % 4 == 0) ring(at);
        if (one.ticks < one.hold) return;
        one.phase = Phase.FALLING;
        one.ticks = 0;
        one.at = at.subtract(0, 0.5, 0);
        for (BlockPos cell : one.cells()) {
            BlockState state = live.site.authored(cell);
            if (state.is(HookParts.CRUMBLING_ANCHOR.get())) state = HookParts.crumbling(true);
            // Through the site, so that it is put back when the run ends in this moment.
            live.set(cell, Blocks.AIR.defaultBlockState());
            FallingBlockEntity block = FallingBlockEntity.fall(live.level, live.site.world(cell), state);
            block.disableDrop();
            block.dropItem = false;
            block.addTag(Site.RUN_TAG);
            one.falling.add(block);
        }
        live.sound(one.spec.pos(), SoundEvents.DECORATED_POT_SHATTER, 1.5f, 0.6f);
    }

    /** Where it will land, drawn on the floor. */
    private void ring(Vec3 at) {
        BlockPos.MutableBlockPos p = BlockPos.containing(at).mutable();
        for (int down = 0; down < 40; down++) {
            p.move(0, -1, 0);
            if (live.level.getBlockState(p).getCollisionShape(live.level, p).isEmpty()) continue;
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8;
                live.level.sendParticles(RING, at.x + Math.cos(a) * RADIUS * 0.8, p.getY() + 1.12, at.z + Math.sin(a) * RADIUS * 0.8, 1, 0, 0, 0, 0);
            }
            return;
        }
    }

    private void falling(One one) {
        // The one that was held hangs lowest, so it is the last in the list and the first to land.
        FallingBlockEntity lead = one.falling.getLast();
        if (!lead.isRemoved()) one.at = lead.position();
        if (one.at.y < live.site.world(BlockPos.ZERO).getY() + live.site.volume.bounds()[1] - 2) {
            gone(one);
            return;
        }
        for (LivingEntity boss : live.level.getEntitiesOfClass(LivingEntity.class, new AABB(one.at, one.at.add(0, 1, 0)).inflate(BOSS_REACH + 0.5, 0, BOSS_REACH + 0.5), e -> e instanceof WeightTarget && e.isAlive())) {
            ((WeightTarget) boss).onWeight(one.at, one.by);
            land(one);
            return;
        }
        if (lead.isRemoved() || lead.onGround() || one.ticks > 200) land(one);
    }

    private void land(One one) {
        Vec3 at = one.at;
        live.level.sendParticles(sand(one.spec.pos()), at.x, at.y + 0.5, at.z, 70, 0.7, 0.4, 0.7, 0.15);
        live.level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.2, at.z, 16, 0.9, 0.1, 0.9, 0.05);
        live.level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.8f, 1.5f);
        live.level.playSound(null, at.x, at.y, at.z, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 2f, 0.5f);
        ServerPlayer by = one.by != null && !one.by.isRemoved() ? one.by : null;
        for (LivingEntity target : live.level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(RADIUS + 1.5, 2.5, RADIUS + 1.5))) {
            Vec3 to = target.position().subtract(at).multiply(1, 0, 1);
            double away = to.length() - target.getBbWidth() / 2;
            Vec3 out = to.lengthSqr() < 1e-4 ? Vec3.ZERO : to.normalize();
            if (target instanceof ServerPlayer player) {
                if (away > PLAYER_RADIUS || player.isSpectator()) continue;
                Combat.api().damage(DamageEvent.of(null, player, HIT, DamageEvent.Kind.AREA, PLAYER_DAMAGE).noCrit().knockback(out.scale(0.5).add(0, 0.25, 0)));
            } else if (away <= RADIUS && KitTargeting.isValidTarget(by, target)) {
                Combat.api().damage(DamageEvent.of(by, target, HIT, DamageEvent.Kind.AREA, DAMAGE).noCrit().proc(0, DamageEvent.MAX_PROC_DEPTH).knockback(out.scale(0.6).add(0, 0.4, 0)));
            }
        }
        gone(one);
        if (one.spec.landed() != null) one.spec.landed().accept(live, at.subtract(Vec3.atLowerCornerOf(live.site.origin)));
    }

    private void gone(One one) {
        one.falling.forEach(Entity::discard);
        one.falling.clear();
        one.phase = Phase.GONE;
        one.ticks = 0;
    }

    private void comeBack(One one) {
        Vec3 at = live.site.world(Vec3.atCenterOf(one.spec.pos()));
        int left = one.spec.back() - one.ticks;
        if (left < 20 && left % 3 == 0) live.level.sendParticles(sand(one.spec.pos()), at.x, at.y, at.z, 4, 0.4, 0.4, 0.4, 0.02);
        if (left > 0) return;
        for (BlockPos cell : one.cells()) if (!live.level.getEntitiesOfClass(ServerPlayer.class, new AABB(live.site.world(cell))).isEmpty()) return;
        for (BlockPos cell : one.cells()) live.set(cell, live.site.authored(cell));
        live.sound(one.spec.pos(), SoundEvents.SAND_PLACE, 1.2f, 0.7f);
        one.phase = Phase.HANGING;
        one.by = null;
    }

    private BlockParticleOption sand(BlockPos local) {
        return new BlockParticleOption(ParticleTypes.BLOCK, live.site.authored(local).is(HookParts.CRUMBLING_ANCHOR.get()) ? Blocks.CUT_RED_SANDSTONE.defaultBlockState() : live.site.authored(local));
    }
}
