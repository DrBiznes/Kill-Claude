package com.killclaude.combat;

import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * How hard each weapon and spell pushes loose things (docs/COMBAT_AND_ITEMS.md §2.7b); the pushing itself is {@link Push}.
 * A strength is mass times blocks per second. A crate weighs half, a barrel one and a half, a standing stone sixteen.
 */
public final class LooseHits {
    private LooseHits() {}

    /** A bullet or a bolt pushes by the damage it does, so a stronger gun pushes harder without a number of its own. */
    public static final double PER_DAMAGE = 0.2, SHOT_LEAST = 0.8, SHOT_MOST = 5;
    public static final double BLADE = 4, BLADE_SPIN = 7, RISING = 5;
    /** The weapons with a chain ({@code combat/melee}): a thrust and a charge of the spear, a cut of the two swords, a swing and the landing of the slab. */
    public static final double THRUST = 4, SKEWER = 8, CUT = 2.5, SLAB = 9, PLUNGE = 14;
    /** A sweep of the halberd, a blow of the hammer and the one that sends them off, and the cut out of the sheath. */
    public static final double POLE = 6, HAMMER = 10, BAN = 20, DRAW = 6;
    /** A javelin aimed to the end. */
    public static final double JAVELIN = 9;
    public static final double EMBER = 3, FULL_STOP = 8, BACKPROP = 8, PULSE = 8, BREAKER = 8, CASCADE = 6, SLAM = 10, STRIKE = 10, GRENADE = 12, METEOR = 18;
    /** The burst of a rubber duck, and a stack of windows that closes. */
    public static final double DUCK = 6, WINDOWS = 6;
    /** Per row of crystals. */
    public static final double ICE_WAVE = 2;
    /** Per tick; enough to lift a crate or a barrel, not a stone. */
    public static final double BLACK_HOLE = 1.6;
    public static final double BLACK_HOLE_BURST = 12;
    /** Per hit of the beam. */
    public static final double BEAM = 2;

    /** Half the angle of a swing, at most: past this a push along the look would send things sideways. */
    private static final double WIDEST = 70;

    /** What a blow in front of somebody moves. */
    public static int swing(ServerPlayer player, double reach, double arcDegrees, double strength) {
        StruckBlocks.swing(player, reach, Math.min(WIDEST, arcDegrees / 2));
        return Push.cone(player.serverLevel(), player.getEyePosition(), player.getLookAngle(), reach, Math.min(WIDEST, arcDegrees / 2), strength, player);
    }

    /** A bullet or a bolt that hit a block, if the block belongs to something loose. */
    public static boolean shot(ServerLevel level, HitResult hit, Vec3 way, double strength, @Nullable LivingEntity by) {
        if (!(hit instanceof BlockHitResult block) || hit.getType() == HitResult.Type.MISS) return false;
        if (by instanceof ServerPlayer player) StruckBlocks.shot(level, block.getBlockPos(), player);
        var body = SableBridge.bodyAt(level, block.getBlockPos());
        return body != null && Push.at(level, body, SableBridge.toWorld(level, hit.getLocation()), way.normalize().scale(strength),
                by instanceof ServerPlayer player ? player : null);
    }

    public static double byDamage(double damage) {
        return Math.clamp(damage * PER_DAMAGE, SHOT_LEAST, SHOT_MOST);
    }

    /** Drags everything loose in reach towards a point. */
    public static void pull(ServerLevel level, Vec3 to, double radius, double strength, ServerPlayer by) {
        for (SableBridge.Body body : SableBridge.bodies(level)) {
            Vec3 in = to.subtract(body.position());
            if (in.length() < radius && in.length() > 0.4) Push.at(level, body.id(), body.position(), in.normalize().scale(strength), by);
        }
    }
}
