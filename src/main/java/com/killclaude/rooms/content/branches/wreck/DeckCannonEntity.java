package com.killclaude.rooms.content.branches.wreck;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitTargeting;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A ship's gun that has come loose. When the ship rolls it comes off the old floor, waits for a moment at the foot of the wall while its lane
 * is drawn on the new one, and runs all the way across. It stays in the same lane for ever, so a lane can be learned and used.
 */
public class DeckCannonEntity extends Entity implements GeoEntity {
    static final ResourceLocation HIT = KcIds.id("deck_cannon");
    static final double HALF = 1.1;
    /** Ticks after a roll before it runs: everybody is on their feet again by then and has seen the lane. */
    private static final int WAITS = 30;
    private static final double RUNS = 0.95, FALLS = 0.07, ENEMY_DAMAGE = 24;
    private static final float PLAYER_DAMAGE = 4;
    private static final EntityDataAccessor<Boolean> DATA_ROLLS = SynchedEntityData.defineId(DeckCannonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final DustParticleOptions LANE = new DustParticleOptions(new Vector3f(1f, 1f, 1f), 1.3f);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final Set<UUID> struck = new HashSet<>();
    private double floor, to, speed;
    private int since = -1;

    public DeckCannonEntity(EntityType<? extends DeckCannonEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** @param at in the world, and so are the others */
    void send(Vec3 at, double floor, double to) {
        moveTo(at.x, Math.max(at.y, floor), at.z, to > at.x ? -90 : 90, 0);
        this.floor = floor;
        this.to = to;
        speed = 0;
        since = 0;
        struck.clear();
        entityData.set(DATA_ROLLS, false);
    }

    boolean still() {
        return since < 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server) || since < 0) return;
        since++;
        if (getY() > floor) {
            speed += FALLS;
            setPos(getX(), Math.max(floor, getY() - speed), getZ());
            if (getY() <= floor) playSound(SoundEvents.ANVIL_LAND, 0.7f, 0.6f);
        }
        if (since < WAITS || getY() > floor) {
            if (since % 3 == 1) lane(server);
            return;
        }
        if (since == WAITS || !entityData.get(DATA_ROLLS)) {
            entityData.set(DATA_ROLLS, true);
            playSound(SoundEvents.MINECART_RIDING, 1.2f, 0.6f);
        }
        double left = to - getX(), step = Math.copySign(Math.min(RUNS, Math.abs(left)), left);
        setPos(getX() + step, floor, getZ());
        strike(server, Math.signum(left));
        if (Math.abs(left) > RUNS) return;
        since = -1;
        entityData.set(DATA_ROLLS, false);
        playSound(SoundEvents.IRON_GOLEM_DAMAGE, 1.4f, 0.5f);
        server.sendParticles(ParticleTypes.POOF, getX(), floor + 0.3, getZ(), 10, 0.3, 0.2, 0.6, 0.03);
    }

    private void lane(ServerLevel level) {
        double from = Math.min(getX(), to), end = Math.max(getX(), to);
        for (double x = from; x <= end; x += 0.6) for (int side = -1; side <= 1; side += 2) level.sendParticles(LANE, x, floor + 0.12, getZ() + side * HALF, 1, 0, 0, 0, 0);
    }

    private void strike(ServerLevel level, double way) {
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.35, 0.2, 0.25))) {
            if (struck.contains(target.getUUID())) continue;
            Vec3 aside = new Vec3(way * 0.7, 0.35, Math.signum(target.getZ() - getZ()) * 0.5);
            if (target instanceof ServerPlayer player) {
                if (player.isSpectator()) continue;
                struck.add(target.getUUID());
                Combat.api().damage(DamageEvent.of(null, player, HIT, DamageEvent.Kind.AREA, PLAYER_DAMAGE).noCrit().knockback(aside));
            } else if (KitTargeting.isValidTarget(null, target)) {
                struck.add(target.getUUID());
                Combat.api().damage(DamageEvent.of(null, target, HIT, DamageEvent.Kind.AREA, ENEMY_DAMAGE).noCrit().proc(0, DamageEvent.MAX_PROC_DEPTH).knockback(aside));
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_ROLLS, false);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, state -> state.setAndContinue(RawAnimation.begin().thenLoop(entityData.get(DATA_ROLLS) ? "roll" : "idle"))));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
