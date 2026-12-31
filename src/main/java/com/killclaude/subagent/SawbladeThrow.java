package com.killclaude.subagent;

import com.killclaude.combat.weapon.KitFx;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Sheet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Sawblade's ability: it curls into a saw, hops into its owner's hand and is flung where they look. The saw cuts through the wave and comes
 * back ({@link SawbladeEntity}), and it is itself again.
 */
final class SawbladeThrow implements Ability {
    static final int WAIT = 600;
    /** Curling up and hopping into the hand. */
    static final int WINDUP = 8;
    static final double RANGE = 16, SPEED = 1.1, DAMAGE = 30, PROC = 0.5;
    /** How far to each side of its middle it cuts. */
    static final double WIDE = 0.7;

    private int ticks;
    private double range;
    private Sheet has = Sheet.NONE;
    private @Nullable SawbladeEntity saw;
    private @Nullable SubagentEntity body;

    @Override
    public int waitTicks() {
        return WAIT;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner, Sheet has) {
        this.has = has;
        range = RANGE * has.times(Boost.LINGER);
        if (Targets.near(owner, owner.position(), range + 4).isEmpty()) return false;
        body = pet;
        ticks = 0;
        saw = null;
        pet.play("sawblade");
        pet.chirp(1.6f);
        return true;
    }

    /** Beside what its owner sees, at the right hand. */
    private static Vec3 hand(ServerPlayer owner) {
        Vec3 look = owner.getLookAngle(), right = look.cross(new Vec3(0, 1, 0)).normalize();
        return owner.getEyePosition().add(look.scale(0.9)).add(right.scale(0.5)).add(0, -0.4, 0);
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        ticks++;
        pet.errand(hand(owner));
        if (ticks < WINDUP) return true;
        if (ticks == WINDUP) {
            Vec3 from = owner.getEyePosition().add(0, -0.25, 0);
            Vec3 way = Targets.lookEnd(owner, range).subtract(from);
            saw = SawbladeEntity.launch(owner, from, way.lengthSqr() < 0.25 ? owner.getLookAngle() : way.normalize(), Shape.lookOf(pet), has);
            pet.setInvisible(true);
            KitFx.sound(pet, SoundEvents.TRIDENT_THROW.value(), 0.9f, 1.4f);
            return true;
        }
        if (saw != null && !saw.isRemoved()) return true;
        end(owner);
        return false;
    }

    private void end(@Nullable ServerPlayer owner) {
        if (body != null) {
            body.errand(null);
            if (body.isInvisible() && owner != null) {
                body.setPos(hand(owner).add(0, -body.getBbHeight() / 2, 0));
                body.puff(4);
                KitFx.sound(body, SoundEvents.ARMOR_EQUIP_IRON.value(), 0.8f, 1.5f);
            }
            body.setInvisible(false);
        }
        if (saw != null) saw.discard();
        saw = null;
        body = null;
    }

    @Override
    public void drop() {
        end(null);
    }
}
