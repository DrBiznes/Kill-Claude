package com.killclaude.combat.thrown;

import static com.killclaude.combat.thrown.ThrownTuning.*;

import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.shot.OwnShot;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.physics.SableBridge;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One of the Cherry Picks. It stays in the wall or the enemy it hits until it is called, and then flies back to the hand through everybody
 * in between. Which way it points is its movement, also while it is stuck.
 */
public class PickShot extends OwnShot {
    private enum State { OUT, FALLS, STUCK, BACK }

    private State state = State.OUT;
    /** Whom it is stuck in, and where from their feet. */
    private @Nullable LivingEntity in;
    private Vec3 offset = Vec3.ZERO;
    private final Set<Integer> torn = new HashSet<>();

    public PickShot(EntityType<? extends PickShot> type, Level level) {
        super(type, level);
    }

    /** All of somebody's that aren't on their way back already. */
    static List<PickShot> out(ServerPlayer owner) {
        return owner.serverLevel().getEntitiesOfClass(PickShot.class, owner.getBoundingBox().inflate(96), p -> p.shooterId() == owner.getId() && p.state != State.BACK && p.isAlive());
    }

    void call() {
        state = State.BACK;
        in = null;
    }

    @Override
    protected double speed() {
        return PICK_SPEED;
    }

    @Override
    protected void fly(ServerLevel level, ServerPlayer owner) {
        if (tickCount > PICK_LIFE && state != State.BACK) {
            discard();
            return;
        }
        switch (state) {
            case OUT, FALLS -> fly(level, owner, getDeltaMovement());
            case STUCK -> {
                if (in == null) return;
                if (in.isAlive()) {
                    setPos(in.position().add(offset));
                } else {
                    in = null;
                    fall();
                }
            }
            case BACK -> back(level, owner);
        }
    }

    private void fly(ServerLevel level, ServerPlayer owner, Vec3 way) {
        Vec3 from = position(), to = from.add(way);
        BlockHitResult wall = wall(from, to);
        Vec3 end = wall == null ? to : world(wall);
        LivingEntity target = state == State.FALLS ? null : struck(owner, from, end, PICK_WIDE);
        if (target != null) {
            Vec3 at = target.getBoundingBox().inflate(PICK_WIDE).clip(from, end).orElse(from);
            hit(owner, target, damage, way.multiply(1, 0, 1).normalize().scale(0.12), 1);
            KitFx.sound(level, at, SoundEvents.ARROW_HIT, 0.6f, 1.6f);
            setPos(at);
            if (target.isAlive()) {
                in = target;
                // Its middle a little way in, so that it looks stuck.
                offset = at.add(way.normalize().scale(0.15)).subtract(target.position());
                state = State.STUCK;
            } else {
                fall();
            }
            return;
        }
        if (wall == null) {
            setPos(to);
            setDeltaMovement(way.add(0, state == State.FALLS ? -0.06 : -PICK_GRAVITY, 0));
            return;
        }
        setPos(end.subtract(way.normalize().scale(0.1)));
        LooseHits.shot(level, wall, way, LooseHits.byDamage(damage), owner);
        // Something loose may be gone from there in a moment.
        if (state == State.OUT && SableBridge.bodyAt(level, wall.getBlockPos()) != null) {
            fall();
            return;
        }
        KitFx.sound(level, end, SoundEvents.CHAIN_HIT, 0.5f, 1.7f);
        state = State.STUCK;
    }

    private void fall() {
        state = State.FALLS;
        setDeltaMovement(0, -0.05, 0);
    }

    private void back(ServerLevel level, ServerPlayer owner) {
        Vec3 from = position(), home = owner.getEyePosition().add(0, -0.4, 0), way = home.subtract(from);
        boolean there = way.length() <= PICK_BACK_SPEED;
        Vec3 step = there ? way : way.normalize().scale(PICK_BACK_SPEED), to = from.add(step);
        for (LivingEntity target : crossed(owner, from, to, PICK_BACK_WIDE)) {
            if (torn.add(target.getId())) {
                splash(owner, target, PICK_BACK_DAMAGE, step.multiply(1, 0, 1).normalize().scale(0.15));
                KitFx.particles(level, KitFx.TEAL, target.getBoundingBox().getCenter(), 3, 0.2, 0.05);
            }
        }
        KitFx.particles(level, KitFx.TEAL_SMALL, from, 1, 0, 0);
        if (there) {
            KitFx.sound(level, home, SoundEvents.ITEM_PICKUP, 0.25f, 1.6f + 0.4f * random.nextFloat());
            discard();
            return;
        }
        setPos(to);
        setDeltaMovement(step);
    }
}
