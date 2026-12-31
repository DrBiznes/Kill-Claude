package com.killclaude.combat.gun.own.uplink;

import static com.killclaude.combat.gun.own.uplink.UplinkTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.BigFx;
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
 * eye turns. It stands where its foot is. It goes when the rounds stop. The satellite it comes from is only drawn ({@code client/PillarRenderer}).
 */
public class PillarShot extends OwnShot {
    private static final GunSprite HIT = GunSprite.kit("impact", 5, 1).tint(Uplink.GUN.colour()).glowing(), MOTE = GunSprite.kit("spark", 16, 0.16f).tint(0x8AE0FF),
            DUST = GunSprite.kit("puff", 13, 0.8f).growing(1.7f).tint(0xC8D4DC);
    private static final Map<UUID, PillarShot> LIVE = new HashMap<>();
    /** How far over its foot it still hurts. */
    private static final double HIGH = 12;

    private int fed;
    private boolean down, full;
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
            GunFx.sound((ServerLevel) level(), aim, Uplink.CALLED, 1.2f, 1);
        }
        return first;
    }

    private void feed(ServerLevel level, ServerPlayer owner, ItemStack gun, double damage, Vec3 from, Vec3 way) {
        this.gun = gun;
        this.damage = damage;
        fed = tickCount;
        // It may fill up before the light is down: then it comes down like that.
        full |= Charge.add(owner, Uplink.GUN);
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
        for (LivingEntity e : inside) GunFx.show(level, HIT, e.getBoundingBox().getCenter());
        for (int i = 0; i < 3; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = UPLINK_RADIUS * Math.sqrt(random.nextDouble());
            GunFx.fly(level, MOTE, foot.add(Math.cos(a) * r, 0.2, Math.sin(a) * r), new Vec3(0, 0.25 + random.nextDouble() * 0.2, 0));
        }
        Push.blast(level, foot, UPLINK_RADIUS, LooseHits.BEAM, owner);
        BigFx.crumbs(level, foot, 6);
        if (full) open(level, owner, foot);
    }

    /** Full signal: for a moment the whole sky comes down. */
    private void open(ServerLevel level, ServerPlayer owner, Vec3 foot) {
        full = false;
        GunFx.tell(owner, Uplink.GUN, Uplink.FULL, foot, foot, (float) UPLINK_FULL_RADIUS, this);
        GunFx.sound(level, foot, Uplink.OPENED, 2, 1);
        GunFx.sound(level, foot, SoundEvents.GENERIC_EXPLODE, 1.2f, 0.6f);
        GunFx.shake(owner, Uplink.GUN.tier(), 1);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12;
            Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a));
            GunFx.fly(level, MOTE, foot.add(way.scale(UPLINK_FULL_RADIUS * (0.4 + 0.6 * random.nextDouble()))).add(0, 0.2, 0), new Vec3(0, 0.5 + random.nextDouble() * 0.5, 0));
            if (i % 2 == 0) {
                GunFx.fly(level, DUST, foot.add(way.scale(UPLINK_FULL_RADIUS * 0.7)).add(0, 0.3, 0), way.scale(0.3).add(0, 0.05, 0));
                BigFx.crumbs(level, foot.add(way.scale(UPLINK_FULL_RADIUS * 0.8)), 6);
            }
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(foot, foot).inflate(UPLINK_FULL_RADIUS + 1, 0, UPLINK_FULL_RADIUS + 1).expandTowards(0, HIGH, 0).expandTowards(0, -2, 0),
                e -> KitTargeting.isValidTarget(owner, e) && flat(e, foot) <= UPLINK_FULL_RADIUS + e.getBbWidth() / 2)) splash(owner, e, damage * UPLINK_FULL, new Vec3(0, 0.35, 0));
        Push.blast(level, foot, UPLINK_FULL_RADIUS, LooseHits.GRENADE, owner);
    }

    private static double flat(LivingEntity e, Vec3 foot) {
        return Math.hypot(e.getX() - foot.x, e.getZ() - foot.z);
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        // One round is enough to bring it down: it stays until it has.
        if (tickCount - fed > UPLINK_LINGER && tickCount > UPLINK_LOCK + 3) {
            GunFx.tell(owner, Uplink.GUN, Uplink.LEAVES, position(), position(), tickCount, this);
            GunFx.sound(level, position(), Uplink.LEFT, 0.9f, 1);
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
        if (!live()) return;
        if (!down) {
            down = true;
            strike(level, owner);
            GunFx.shake(owner, Uplink.GUN.tier(), 0.6f);
            GunFx.sound(level, foot, Uplink.CAME_DOWN, 1.6f, 1);
            GunFx.show(level, GunSprite.kit("ring", 8, 1.5f).growing((float) (UPLINK_RADIUS * 3 / 1.5)).tint(Uplink.GUN.colour()).onFloor(), foot);
        }
        if (tickCount % 10 == 0) GunFx.sound(level, foot, Uplink.HUMS, 1.5f, 1);
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        LIVE.values().remove(this);
    }
}
