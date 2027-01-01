package com.killclaude.combat.spell;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What one kind of flying bolt does ({@link SpellBoltEntity}). A spell declares its own as constants and lists them in
 * {@link Spell#bolts}; the client draws it by the same id. By default a bolt flies straight and stops on the first enemy or block.
 */
public abstract class BoltType {
    /** Unique among all spells. */
    public final String id;

    protected BoltType(String id) {
        this.id = id;
    }

    /** What it does to whom it hits, for what it does to loose things and furniture. */
    public double damage(SpellBoltEntity bolt) {
        return 0;
    }

    public void hit(ServerPlayer owner, SpellBoltEntity bolt, LivingEntity target) {}

    public void hitBlock(ServerPlayer owner, SpellBoltEntity bolt, Vec3 at) {}

    /** Half its width if it goes through everyone once and only a wall stops it, else 0. */
    public double through() {
        return 0;
    }

    /** Its velocity for this tick. May {@code discard} the bolt. */
    public Vec3 steer(ServerPlayer owner, SpellBoltEntity bolt, Vec3 velocity) {
        return velocity;
    }

    /** Blocks a tick it rises while it waits to fly. */
    public double rise() {
        return 0;
    }

    /** It flies on through everybody and does its work on the way: {@link #passing}, and {@link #burst} at a wall or at its end. */
    public boolean passes() {
        return false;
    }

    public void passing(ServerPlayer owner, Vec3 at, int age) {}

    public void burst(ServerPlayer owner, Vec3 at) {}

    /** Its life ran out in the air. */
    public void expired(ServerPlayer owner, SpellBoltEntity bolt) {
        if (passes()) burst(owner, bolt.position());
    }

    /** A wall turns it back instead of ending it, and on the way back nothing does ({@link SpellBoltEntity#turnBack}). */
    public boolean ring() {
        return false;
    }

    /** Off a block it met. @return false if it ends there instead */
    public boolean bounce(ServerPlayer owner, SpellBoltEntity bolt, BlockHitResult block, Vec3 end, Vec3 velocity) {
        return false;
    }

    /** The push a hit gives, unless the bolt has its own. */
    protected static Vec3 push(SpellBoltEntity bolt) {
        return bolt.getDeltaMovement().normalize().scale(0.15).add(0, 0.05, 0);
    }
}
