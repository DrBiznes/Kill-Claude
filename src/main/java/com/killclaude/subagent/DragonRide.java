package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.physics.Push;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Sheet;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The Dragon (docs/SUBAGENTS.md §2): swallows its owner, who steers a fireball that bowls over what it rolls through and bursts at the
 * end. Their own movement does the steering, so it stays on the ground, falls where they would and stops at a shut door. Nothing hurts
 * them inside. It bursts early if it is stopped dead, as at a locked door.
 */
final class DragonRide implements Ability {
    private static final ResourceLocation SOURCE = KcIds.id("subagent_dragon");
    private static final int WAIT = 800, WIND_UP = 8, TICKS = 80, STUCK = 15;
    private static final double ROLL = 15, BURST = 35, BURST_RADIUS = 4, FASTER = 0.8, BOWL = 6;

    private int ticks, still, lasts;
    private Sheet has = Sheet.NONE;
    private Vec3 last = Vec3.ZERO;
    private @Nullable FireballEntity ball;
    private final Set<Integer> rolled = new HashSet<>();

    static void init(IEventBus bus) {
        bus.addListener((LivingIncomingDamageEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && FireballEntity.RIDING.contains(player.getUUID())
                    && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) event.setCanceled(true);
        });
        bus.addListener((ServerStoppedEvent event) -> FireballEntity.RIDING.clear());
        Combat.api().registerTrigger(TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            if (ctx.damage() != null && FireballEntity.RIDING.contains(ctx.owner().getUUID())) ctx.damage().cancelled = true;
        });
    }

    @Override
    public int waitTicks() {
        return WAIT;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner, Sheet has) {
        if (owner.isPassenger() || owner.isFallFlying()) return false;
        this.has = has;
        lasts = Math.round(TICKS * has.times(Boost.LINGER));
        ticks = -WIND_UP;
        still = 0;
        ball = null;
        rolled.clear();
        pet.play("dragon");
        KitFx.sound(pet, SoundEvents.GENERIC_EAT, 1.0f, 0.6f);
        return true;
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        pet.errand(owner.position().add(0, 0.9, 0));
        if (ticks < 0) {
            ticks++;
            return true;
        }
        if (ticks == 0) {
            pet.setInvisible(true);
            ball = PropEntity.spawn(SubagentProps.FIREBALL.get(), owner, owner.position(), lasts + 20, Shape.lookOf(pet));
            ball.carry(owner, pet, FASTER);
            last = owner.position();
            KitFx.sound(level, last, SoundEvents.ENDER_DRAGON_GROWL, 0.6f, 1.5f);
        }
        // Taken out from under it: they went down or away.
        if (ball == null || ball.isRemoved()) {
            end(pet);
            return false;
        }
        Vec3 at = owner.position(), moved = at.subtract(last);
        last = at;
        // Put back after a fall.
        boolean away = moved.length() > 4;
        still = ticks > 4 && moved.horizontalDistance() < 0.05 ? still + 1 : 0;
        roll(pet, owner, moved);
        level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.5, at.z, 3, 0.25, 0.25, 0.25, 0.01);
        level.sendParticles(ParticleTypes.WAX_ON, at.x, at.y + 0.6, at.z, 2, 0.4, 0.3, 0.4, 0);
        if (++ticks >= lasts || still >= STUCK || away) {
            burst(pet, owner);
            end(pet);
            return false;
        }
        return true;
    }

    private void roll(SubagentEntity pet, ServerPlayer owner, Vec3 moved) {
        for (LivingEntity enemy : Targets.near(owner, owner.position().add(0, 0.6, 0), 1.2)) {
            if (!rolled.add(enemy.getId())) continue;
            Vec3 push = moved.multiply(1, 0, 1).normalize().scale(0.8).add(0, 0.4, 0);
            Targets.hit(pet, owner, enemy, SOURCE, DamageEvent.Kind.MELEE, ROLL * has.times(Boost.PUNCH), 1, push);
            KitFx.sound(owner.serverLevel(), enemy.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 0.9f, 0.8f);
        }
        if (ticks % 4 == 0) Push.blast(owner.serverLevel(), owner.position().add(0, 0.3, 0), 1.8, BOWL, owner);
    }

    private void burst(SubagentEntity pet, ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        Vec3 at = owner.position().add(0, 0.7, 0);
        double radius = BURST_RADIUS * has.times(Boost.SIZE);
        for (LivingEntity enemy : Targets.near(owner, at, radius)) {
            Vec3 push = enemy.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.7).add(0, 0.35, 0);
            Targets.hit(pet, owner, enemy, SOURCE, DamageEvent.Kind.AREA, BURST * has.times(Boost.PUNCH), 1, push);
        }
        Push.blast(level, at, radius, BOWL * 1.5, owner);
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI / 16;
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y - 0.4, at.z, 0, Math.cos(a), 0, Math.sin(a), 0.35 * has.times(Boost.SIZE));
        }
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, 0.8, 0.4, 0.8, 0);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 1.2f);
        KitFx.sound(level, at, SoundEvents.PLAYER_BURP, 0.9f, 1.3f);
    }

    private void end(SubagentEntity pet) {
        drop();
        pet.setInvisible(false);
        pet.errand(null);
    }

    @Override
    public void drop() {
        if (ball != null) ball.discard();
        ball = null;
    }
}
