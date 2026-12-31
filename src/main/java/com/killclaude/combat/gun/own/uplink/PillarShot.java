package com.killclaude.combat.gun.own.uplink;

import static com.killclaude.combat.gun.own.uplink.UplinkTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.physics.Push;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Uplink: the gun only points. The first round marks the spot one looks at, and a moment later a pillar of light comes down on it, which is a
 * pulse to everybody in it. Every round after that is another, and tells the pillar where its shooter looks now: it walks there, slower than an
 * eye turns. It stands where its foot is. It goes when the rounds stop.
 */
public class PillarShot extends OwnShot {
    private static final Map<UUID, PillarShot> LIVE = new HashMap<>();
    /** How far over its foot it still hurts. */
    private static final double HIGH = 12;

    private int fed;
    private boolean down;
    private Vec3 aim = Vec3.ZERO;

    public PillarShot(EntityType<? extends PillarShot> type, Level level) {
        super(type, level);
    }

    @Override
    protected double speed() {
        return 1;
    }

    /** Whether it has come down yet; both sides. */
    public boolean live() {
        return tickCount >= UPLINK_LOCK;
    }

    @Override
    protected boolean joins(ServerPlayer owner) {
        Vec3 from = position(), way = getDeltaMovement().normalize();
        PillarShot live = LIVE.get(owner.getUUID());
        boolean first = live == null || live.isRemoved() || live.level() != owner.level();
        if (first) {
            live = this;
            LIVE.put(owner.getUUID(), this);
            setDeltaMovement(Vec3.ZERO);
        }
        live.feed((ServerLevel) owner.level(), owner, gun, damage, from, way);
        if (first) {
            setPos(aim);
            KitFx.sound((ServerLevel) level(), aim, SoundEvents.BEACON_ACTIVATE, 1.2f, 1.6f);
        }
        return first;
    }

    private void feed(ServerLevel level, ServerPlayer owner, ItemStack gun, double damage, Vec3 from, Vec3 way) {
        this.gun = gun;
        this.damage = damage;
        fed = tickCount;
        Vec3 to = from.add(way.scale(UPLINK_RANGE));
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        LivingEntity target = struck(owner, from, end, 0.2);
        aim = BigFx.floor(level, (target == null ? end : target.position()).add(0, 0.3, 0), 24, this);
        if (down) strike(level, owner);
    }

    private void strike(ServerLevel level, ServerPlayer owner) {
        Vec3 foot = position();
        List<LivingEntity> inside = level.getEntitiesOfClass(LivingEntity.class, new AABB(foot.x - UPLINK_RADIUS, foot.y - 2, foot.z - UPLINK_RADIUS, foot.x + UPLINK_RADIUS, foot.y + HIGH, foot.z + UPLINK_RADIUS).inflate(1, 0, 1),
                e -> KitTargeting.isValidTarget(owner, e) && flat(e, foot) <= UPLINK_RADIUS + e.getBbWidth() / 2);
        inside.sort(Comparator.comparingDouble(e -> flat(e, foot)));
        // Whoever stands nearest its middle is the one it was aimed at; the rest are caught in it.
        for (int i = 0; i < inside.size(); i++) {
            if (i == 0) hit(owner, inside.get(i), damage, Vec3.ZERO, 0);
            else splash(owner, inside.get(i), damage, Vec3.ZERO);
        }
        Push.blast(level, foot, UPLINK_RADIUS, LooseHits.BEAM, owner);
        BigFx.crumbs(level, foot, 6);
    }

    private static double flat(LivingEntity e, Vec3 foot) {
        return Math.hypot(e.getX() - foot.x, e.getZ() - foot.z);
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        // One round is enough to bring it down: it stays until it has.
        if (tickCount - fed > UPLINK_LINGER && tickCount > UPLINK_LOCK + 3) {
            discard();
            return;
        }
        Vec3 here = position(), step = aim.subtract(here).multiply(1, 0, 1);
        double far = step.length();
        if (far > 1e-3) {
            Vec3 next = far <= UPLINK_SPEED ? aim : here.add(step.scale(UPLINK_SPEED / far));
            setPos(BigFx.floor(level, new Vec3(next.x, Math.max(here.y, aim.y) + 2.5, next.z), 24, this));
        }
        Vec3 foot = position().add(0, 0.12, 0);
        if (!live()) {
            if (tickCount % 2 == 0) BigFx.ring(level, foot, UPLINK_RADIUS * (1.6 - 0.6 * tickCount / UPLINK_LOCK), KitFx.TEAL_SMALL);
            return;
        }
        if (!down) {
            down = true;
            strike(level, owner);
            KitFx.sound(level, foot, SoundEvents.TRIDENT_THUNDER.value(), 1.6f, 1.5f);
            KitFx.sound(level, foot, SoundEvents.BEACON_POWER_SELECT, 1.4f, 0.6f);
            BigFx.shockwave(level, foot, 0.5, UPLINK_RADIUS + 1.5, 4, BigFx.TEAL_HUGE);
        }
        if (tickCount % 2 == 0) BigFx.ring(level, foot, UPLINK_RADIUS, KitFx.TEAL_BIG, tickCount * 0.2);
        if (tickCount % 10 == 0) KitFx.sound(level, foot, SoundEvents.BEACON_AMBIENT, 1.5f, 1.8f);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        LIVE.values().remove(this);
    }
}
