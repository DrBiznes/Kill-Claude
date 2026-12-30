package com.killclaude.combat.keg;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.physics.Push;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/** Keg wiring, and the burst itself, which anything else that blows up like a keg may use too. */
public final class Kegs {
    private Kegs() {}

    /** What a burst is called in the damage it does. */
    public static final ResourceLocation BURST = KcIds.id("keg");

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    /** Not saved: whoever put it there puts it back. */
    public static final DeferredHolder<EntityType<?>, EntityType<KegEntity>> KEG = ENTITIES.register("keg",
            () -> EntityType.Builder.<KegEntity>of(KegEntity::new, MobCategory.MISC)
                    .sized(0.9f, 1.0f).clientTrackingRange(8).updateInterval(2).noSave().fireImmune().build("keg"));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(KEG.get(), LivingEntity.createLivingAttributes().build()));
    }

    /**
     * Hurts, pushes and lights everything in reach that no wall covers.
     *
     * @param at the middle of the burst
     * @param by who gets the kills, or null
     */
    public static void burst(ServerLevel level, Vec3 at, @Nullable ServerPlayer by) {
        double r = KegTuning.RADIUS;
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 4, 0.8, 0.5, 0.8, 0);
        level.sendParticles(ParticleTypes.FIREWORK, at.x, at.y + 0.3, at.z, 45, 0.3, 0.3, 0.3, 0.22);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 14, 1.2, 0.5, 1.2, 0.02);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.3f, 1.15f);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.BLOCKS, 1.6f, 1f);
        Push.blast(level, at, r, KegTuning.PUSH, by);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r + 2))) {
            Vec3 middle = target.getBoundingBox().getCenter();
            Vec3 near = nearest(target.getBoundingBox(), at);
            double away = near.distanceTo(at);
            if (away > r || !open(level, target, at, middle)) continue;
            Vec3 out = middle.subtract(at).multiply(1, 0, 1);
            out = out.lengthSqr() < 1e-4 ? Vec3.ZERO : out.normalize();
            if (target instanceof KegEntity keg) {
                keg.chain(by);
            } else if (target instanceof Player player) {
                if (player.isSpectator()) continue;
                Combat.api().damage(DamageEvent.of(null, player, BURST, DamageEvent.Kind.AREA, KegTuning.PLAYER_DAMAGE).noCrit().knockback(out.scale(0.5).add(0, 0.35, 0)));
            } else if (KitTargeting.isValidTarget(by, target)) {
                if (target instanceof KegTarget special) special.onKeg(at, by);
                double falloff = 1 - (1 - KegTuning.EDGE) * away / r;
                Combat.api().damage(DamageEvent.of(by, target, BURST, DamageEvent.Kind.AREA, KegTuning.DAMAGE * falloff).tag(com.killclaude.combat.HitTag.EXPLOSION).noCrit().proc(0, DamageEvent.MAX_PROC_DEPTH)
                        .knockback(out.scale(0.7).add(0, 0.45, 0)));
            }
        }
    }

    private static Vec3 nearest(AABB box, Vec3 to) {
        return new Vec3(Math.clamp(to.x, box.minX, box.maxX), Math.clamp(to.y, box.minY, box.maxY), Math.clamp(to.z, box.minZ, box.maxZ));
    }

    private static boolean open(ServerLevel level, LivingEntity target, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target)).getType() == HitResult.Type.MISS;
    }
}
