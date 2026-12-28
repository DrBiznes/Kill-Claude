package com.killclaude.physics.deck;

import com.killclaude.physics.SableBridge;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * What a slope of {@link DeckModule#PLANKS} does to feet. A player's own client works it out for them, because it decides where
 * they walk; the server does it for everything else.
 */
public final class Slope {
    private Slope() {}

    /** Degrees: below the first nothing slides, at the second it slides as fast as it gets. */
    static final double GRIPS = 5, STEEP = 12;
    /** Blocks a tick gained each tick. Against a walk's 0.1 it is under half, so anybody can still walk up. */
    private static final double PULL = 0.042;

    /** One tick of sliding. Holding on, which is sneaking, stops a player. */
    public static void slide(LivingEntity who) {
        if (!who.onGround() || who.noPhysics || who.isPassenger() || who.isShiftKeyDown()) return;
        Vec3 down = downhill(who);
        if (down != null) who.setDeltaMovement(who.getDeltaMovement().add(down.scale(PULL)));
    }

    /** Which way it slides from here: level, 1 long on the steepest slope. Null where it holds. */
    static @org.jetbrains.annotations.Nullable Vec3 downhill(Entity who) {
        Vec3 up = SableBridge.floorUp(who, DeckModule.PLANKS.get());
        if (up == null) return null;
        // The way up leans over to the low side.
        double lean = Math.sqrt(up.x * up.x + up.z * up.z), degrees = Math.toDegrees(Math.asin(Math.min(1, lean)));
        double much = Mth.clamp((degrees - GRIPS) / (STEEP - GRIPS), 0, 1);
        return much <= 0 ? null : new Vec3(up.x / lean * much, 0, up.z / lean * much);
    }
}
