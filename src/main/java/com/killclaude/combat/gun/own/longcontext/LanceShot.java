package com.killclaude.combat.gun.own.longcontext;

import static com.killclaude.combat.gun.own.longcontext.LongContextTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.shot.OwnShot;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A pen on a pole of rolled paper. It goes through everybody, and with each it has a link more and hits harder. A wall stops it: there it sticks. */
public class LanceShot extends OwnShot {
    /** How many it has gone through. */
    private static final EntityDataAccessor<Integer> READ = SynchedEntityData.defineId(LanceShot.class, EntityDataSerializers.INT);

    private final Set<Integer> struck = new HashSet<>();
    private Vec3 start = Vec3.ZERO;

    public LanceShot(EntityType<? extends LanceShot> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(READ, 0);
    }

    /** Both sides. */
    public int read() {
        return entityData.get(READ);
    }

    @Override
    protected double speed() {
        return LANCE_SPEED;
    }

    @Override
    protected boolean joins(ServerPlayer owner) {
        start = GunFx.muzzle(owner);
        if (Charge.add(owner, LongContext.GUN)) LongContext.unroll(owner, gun, damage, position(), getDeltaMovement().normalize());
        return true;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        Vec3 from = position(), way = getDeltaMovement(), to = from.add(way), ahead = way.normalize();
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        List<LivingEntity> met = crossed(owner, from, end, LANCE_HALF);
        met.sort(Comparator.comparingDouble(e -> e.distanceToSqr(from)));
        for (LivingEntity target : met) if (struck.add(target.getId())) through(level, owner, target, ahead);
        setPos(end);
        if (wall != null) {
            LooseHits.shot(level, wall, way, LooseHits.byDamage(damage), owner);
            GunFx.show(level, GunSprite.of(LongContext.GUN, "scraps", 10, 1.8f), end.subtract(ahead.scale(0.3)));
            leave(owner, end, true);
        } else if (tickCount > LANCE_LIFE) leave(owner, end, false);
    }

    private void through(ServerLevel level, ServerPlayer owner, LivingEntity target, Vec3 ahead) {
        int read = read();
        Vec3 at = target.getBoundingBox().getCenter();
        entityData.set(READ, read + 1);
        hit(owner, target, damage * (1 + Math.min(LINE_MAX, LINE_PER_ENEMY * read)), ahead.scale(0.35), 2);
        if (target.isAlive()) target.addEffect(new MobEffectInstance(MobEffects.GLOWING, SEEN, 0, false, false));
        GunFx.tell(owner, LongContext.GUN, LongContext.HALO, at, at.add(ahead), 1.5f + 0.3f * Math.min(6, read), target);
        GunFx.show(level, GunSprite.of(LongContext.GUN, "scraps", 10, 1.5f), at.add(ahead.scale(0.6)));
        GunFx.sound(level, at, LongContext.READ, 1.1f, (float) Math.min(2, Math.pow(2, (read * 2 - 5) / 12.0)));
    }

    /** What hangs in the air after it. */
    private void leave(ServerPlayer owner, Vec3 end, boolean stuck) {
        GunFx.tell(owner, LongContext.GUN, stuck ? LongContext.STUCK : LongContext.STRIP, start, end, read(), null);
        discard();
    }
}
