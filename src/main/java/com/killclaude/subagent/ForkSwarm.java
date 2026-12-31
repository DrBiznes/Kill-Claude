package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Sheet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Fork's ability: it splits into four small clays ({@link ForkEntity}) that swarm the wave and shoot, at the enemy its owner's crosshair is
 * on first, and then pile back into one.
 */
final class ForkSwarm implements Ability {
    static final int WAIT = 600, CLAYS = 4;
    /** All of it, when it comes apart, and how long before the end they come back together. {@link Boost#LINGER} makes it longer, with a few more shots. */
    static final int TICKS = 160, SPLIT = 8, GATHER = 16;
    /** Each clay fires this many, one every so many ticks: 80 in all. */
    static final int SHOTS = 16, GAP = 8;
    static final double DAMAGE = 80.0 / (CLAYS * SHOTS), RANGE = 24, PROC = 0.25;
    private static final ResourceLocation SOURCE = KcIds.id("subagent_fork");
    private static final DustParticleOptions LIME = new DustParticleOptions(new Vector3f(0.55f, 0.95f, 0.15f), 0.7f),
            LIME_BIG = new DustParticleOptions(new Vector3f(0.55f, 0.95f, 0.15f), 1.4f);

    private final List<ForkEntity> clays = new ArrayList<>();
    private final int[] shots = new int[CLAYS];
    private int ticks, lasts, most;
    private double damage, range;
    private @Nullable SubagentEntity body;

    /** A quarter of what it lasts longer goes into more shots: with Punch on top, all of it would pass the third of docs/RANCH.md §6. */
    static int shots(float linger) {
        return Math.round(SHOTS * (3 + linger) / 4);
    }

    @Override
    public int waitTicks() {
        return WAIT;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner, Sheet has) {
        range = RANGE * has.times(Boost.SIZE);
        if (Targets.near(owner, owner.position(), range).isEmpty()) return false;
        damage = DAMAGE * has.times(Boost.PUNCH);
        lasts = Math.round(TICKS * has.times(Boost.LINGER));
        most = shots(has.times(Boost.LINGER));
        body = pet;
        ticks = 0;
        Arrays.fill(shots, 0);
        pet.play("fork");
        pet.chirp(1.9f);
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        ticks++;
        if (ticks < SPLIT) return true;
        if (ticks == SPLIT) split(pet, owner);
        // One voice after the other says it is on it.
        if (ticks < SPLIT + CLAYS * 3 && (ticks - SPLIT) % 3 == 0) KitFx.sound(pet, SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, 0.5f, 1.5f + 0.17f * ((ticks - SPLIT) / 3));
        boolean gather = ticks >= lasts - GATHER;
        List<LivingEntity> wave = gather ? List.of() : wave(owner);
        boolean aimed = Targets.aimed(owner, range) != null;
        for (int i = 0; i < clays.size(); i++) {
            ForkEntity clay = clays.get(i);
            if (clay.isRemoved()) continue;
            LivingEntity target = wave.isEmpty() ? null : wave.get(aimed ? 0 : i % wave.size());
            clay.glide(gather ? pet.position() : post(owner, target, i));
            if (target == null) {
                clay.setYRot(owner.getYRot());
                clay.yBodyRot = clay.yHeadRot = owner.getYRot();
                continue;
            }
            clay.face(target.position());
            if (ticks >= SPLIT + 6 && shots[i] < most && (ticks - i * 2) % GAP == 0 && shoot(level, owner, clay, target)) shots[i]++;
        }
        if (ticks < lasts) return true;
        end();
        return false;
    }

    private void split(SubagentEntity pet, ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        Vec3 at = pet.position();
        for (int i = 0; i < CLAYS; i++) {
            ForkEntity clay = new ForkEntity(SubagentModule.FORK.get(), level);
            clay.moveTo(at.x, at.y, at.z, owner.getYRot(), 0);
            clay.of(pet, lasts);
            level.addFreshEntity(clay);
            clays.add(clay);
        }
        pet.setInvisible(true);
        blink(level, at);
    }

    /** Whom they go for: the crosshair's enemy first, then the others by how near they are to their owner. */
    private List<LivingEntity> wave(ServerPlayer owner) {
        List<LivingEntity> wave = new ArrayList<>(Targets.near(owner, owner.position(), range));
        wave.sort(Comparator.comparingDouble(owner::distanceToSqr));
        LivingEntity aimed = Targets.aimed(owner, range);
        if (aimed != null) {
            wave.remove(aimed);
            wave.addFirst(aimed);
        }
        return wave;
    }

    /** Each keeps its own quarter of a circle round its enemy, which slowly turns, and in from any wall. Without an enemy they wait round their owner. */
    private Vec3 post(ServerPlayer owner, @Nullable LivingEntity target, int i) {
        double turn = ticks * 0.05 + i * Math.PI / 2, out = target == null ? 1.8 : 2.6;
        Vec3 middle = target == null ? owner.getEyePosition() : target.getBoundingBox().getCenter();
        Vec3 want = middle.add(Math.cos(turn) * out, target == null ? 0.4 : 1.0 + 0.3 * Math.sin(turn * 3), Math.sin(turn) * out);
        BlockHitResult wall = owner.level().clip(new ClipContext(middle, want, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        if (wall.getType() != HitResult.Type.MISS) want = wall.getLocation().lerp(middle, 0.2);
        return want.add(0, -0.2, 0);
    }

    private boolean shoot(ServerLevel level, ServerPlayer owner, ForkEntity clay, LivingEntity target) {
        Vec3 aim = KitTargeting.aimPoint(owner, target), from = clay.position().add(0, 0.3, 0);
        if (from.distanceToSqr(aim) > 1 && level.clip(new ClipContext(from, aim, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, clay)).getType() != HitResult.Type.MISS) return false;
        Vec3 way = aim.subtract(from).normalize();
        double length = aim.distanceTo(from);
        for (double d = 0.3; d < length; d += 0.7) KitFx.particles(level, LIME, from.add(way.scale(d)), 1, 0, 0);
        KitFx.sound(level, from, SoundEvents.DISPENSER_LAUNCH, 0.25f, 1.9f + clay.getRandom().nextFloat() * 0.1f);
        Targets.hit(clay, owner, target, SOURCE, DamageEvent.Kind.RANGED, damage, PROC, way.multiply(0.03, 0, 0.03));
        return true;
    }

    private static void blink(ServerLevel level, Vec3 at) {
        KitFx.particles(level, LIME_BIG, at.add(0, 0.35, 0), 24, 0.35, 0.05);
        KitFx.sound(level, at, SoundEvents.SLIME_SQUISH_SMALL, 0.8f, 1.5f);
    }

    /** They are one again. */
    private void end() {
        for (ForkEntity clay : clays) clay.discard();
        clays.clear();
        if (body == null) return;
        if (body.isInvisible() && body.level() instanceof ServerLevel level) blink(level, body.position());
        body.setInvisible(false);
        body = null;
    }

    @Override
    public void drop() {
        end();
    }
}
