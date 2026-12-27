package com.killclaude.enemy;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * An enemy going along the floor in a straight line and bowling over others of its kind, on any floor (Drift, Cold Start).
 * Asked once a tick from {@code tickState}. An enemy that does this says so with {@link KcEnemy#slidesByItself}, so that
 * the ice of a level leaves it alone.
 */
final class Slide {
    enum Step { GOES, BOUNCED, BUMPED, DONE }

    static final float FRIEND_DAMAGE = 8f;

    /** Somebody sent it off, and it bowls over its friends. Going by itself it hurts none of them. */
    final boolean sent;
    /** Who gets the kills. */
    private final @Nullable Player by;
    private final Set<UUID> struck = new HashSet<>();
    private final double speed;
    private Vec3 dir, last;
    private double left;
    private int bounces;
    private boolean moving;

    Slide(KcEnemyEntity who, Vec3 dir, double speed, double length, int bounces, boolean sent, @Nullable Player by) {
        this.sent = sent;
        this.dir = dir.multiply(1, 0, 1).normalize();
        this.speed = speed;
        this.left = length;
        this.bounces = bounces;
        this.by = by;
        this.last = who.position();
    }

    Vec3 dir() {
        return this.dir;
    }

    boolean strikes(UUID who) {
        return this.struck.add(who);
    }

    Step step(KcEnemyEntity who, ResourceLocation source) {
        Step out = Step.GOES;
        if (this.moving) {
            Vec3 gone = who.position().subtract(this.last);
            this.left -= this.speed;
            if (who.horizontalCollision) {
                if (this.bounces-- <= 0) return Step.BUMPED;
                boolean x = Math.abs(gone.x) < Math.abs(this.dir.x) * this.speed * 0.6, z = Math.abs(gone.z) < Math.abs(this.dir.z) * this.speed * 0.6;
                this.dir = new Vec3(x ? -this.dir.x : this.dir.x, 0, z ? -this.dir.z : this.dir.z);
                // It may hit somebody again on the way back.
                this.struck.clear();
                out = Step.BOUNCED;
            }
            if (this.left <= 0) return Step.DONE;
        }
        this.last = who.position();
        this.moving = true;
        if (this.sent) bowl(who, source);
        who.setDeltaMovement(this.dir.x * this.speed, who.getDeltaMovement().y, this.dir.z * this.speed);
        return out;
    }

    private void bowl(KcEnemyEntity who, ResourceLocation source) {
        for (KcEnemyEntity near : who.level().getEntitiesOfClass(KcEnemyEntity.class, who.getBoundingBox().expandTowards(this.dir.scale(this.speed)).inflate(0.2), e -> e != who && e.isAlive())) {
            if (!strikes(near.getUUID())) continue;
            Vec3 off = near.isLaunchable() ? this.dir.scale(0.6).add(0, 0.4, 0) : this.dir.scale(0.3);
            Combat.api().damage(DamageEvent.of(this.by, near, source, DamageEvent.Kind.PHYSICS, FRIEND_DAMAGE).noCrit().knockback(off));
        }
    }
}
