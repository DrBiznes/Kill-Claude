package com.killclaude.combat.gun.own.flamewar;

import static com.killclaude.combat.gun.own.ShotMath.multiply;

import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.gun.shot.ShotKind;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.gun.ShotProfile;
import java.util.function.Predicate;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * What an Iron's Arms bullet is seen as: a picture or a model that flies beside it, on its way and at its speed. It hurts nobody. The bullet does all of that,
 * with every modifier it is built with, and only flies slower so that there is something to see ({@link #slow}).
 */
public class BulletCostume extends OwnShot {
    /** Seen by the client: the big one of a payoff. */
    private static final EntityDataAccessor<Boolean> BIG = SynchedEntityData.defineId(BulletCostume.class, EntityDataSerializers.BOOLEAN);
    private static final int LIFE = 60;
    /** Of Iron's Arms' 12 blocks a tick. A bullet does its whole damage from 2 up: a gun using this has no speed modifier of its own. */
    private static final double SPEED = 0.2;
    /** Ticks it stays where it arrived, so that one sees what it was. */
    private static final int STAYS = 2;

    private double gravity;
    private int arrived;

    public BulletCostume(EntityType<? extends BulletCostume> type, Level level) {
        super(type, level);
    }

    /** For {@code shape}: a bullet slow enough to be seen, that neither slows down on its way nor drops much more for being slow. */
    public static void slow(ShotComponentMap shot) {
        multiply(shot, ShotComponents.BULLET_SPEED, SPEED);
        multiply(shot, ShotComponents.BULLET_DRAG, 1 / 0.98);
        multiply(shot, ShotComponents.GRAVITY, 0.2);
    }

    /** Every bullet of this gun gets one of these. {@code big} says from the shot's profile whether it is the payoff. */
    public static <T extends BulletCostume> void follow(IEventBus gameBus, OwnGun gun, ShotKind<T> kind, Predicate<ShotProfile> big) {
        gameBus.addListener((EntityJoinLevelEvent event) -> {
            if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Bullet bullet) || !(bullet.getOwner() instanceof ServerPlayer shooter)) return;
            ShotProfile profile = bullet.getProfile();
            if (profile == null || !gun.id().equals(GunBuilds.buildId(profile.itemStack()))) return;
            // Frozen shrapnel is a bullet of the gun too, one that brakes hard. It has its own look.
            if (profile.value(ShotComponents.BULLET_DRAG) < 0.9) return;
            Vec3 way = bullet.getDeltaMovement();
            T seen = kind.shoot(shooter, profile.itemStack(), 0, bullet.position(), way, way.length());
            if (seen == null) return;
            BulletCostume costume = seen;
            costume.gravity = profile.value(ShotComponents.GRAVITY);
            if (big.test(profile)) costume.getEntityData().set(BIG, true);
        });
    }

    public final boolean big() {
        return entityData.get(BIG);
    }

    @Override
    protected double speed() {
        return 1;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        if (arrived > 0) {
            if (++arrived > STAYS) discard();
            return;
        }
        Vec3 from = position(), way = getDeltaMovement(), to = from.add(way);
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        LivingEntity met = struck(owner, from, end, 0.25);
        if (met != null || wall != null) {
            arrived = 1;
            setPos(met == null ? end : met.getBoundingBox().inflate(0.25).clip(from, end).orElse(from));
            return;
        }
        if (tickCount > LIFE) {
            discard();
            return;
        }
        setPos(to);
        setDeltaMovement(way.add(0, -gravity, 0));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BIG, false);
    }
}
