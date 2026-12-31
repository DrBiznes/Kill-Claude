package com.killclaude.stats;

import com.killclaude.combat.DamageEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import org.jetbrains.annotations.Nullable;

/**
 * What the rest of the game tells the stats, where neither a run nor NeoForge announces it. Each costs next to nothing when no run is on.
 * Server thread only.
 */
public final class Stats {
    private Stats() {}

    private static @Nullable Strike open;
    private static @Nullable String healing;

    /** One hit while it lands. Somebody may go down in the middle of it, or be hit again. */
    public static final class Strike {
        final DamageEvent hit;
        /** Of what the target has, so that overkill doesn't count. */
        final double takes;
        private final @Nullable Strike outer;

        private Strike(DamageEvent hit, double takes, @Nullable Strike outer) {
            this.hit = hit;
            this.takes = takes;
            this.outer = outer;
        }

        /** @param landed false if the target turned it away */
        public void done(boolean landed) {
            open = outer;
            if (landed) StatsRecorder.hit(this);
        }
    }

    /** Right before the target's health changes. Call {@link Strike#done} right after. */
    public static Strike strike(DamageEvent hit, double dealt) {
        LivingEntity target = hit.target;
        return open = new Strike(hit, Math.min(dealt, target.getHealth() + target.getAbsorptionAmount()), open);
    }

    /** The hit that is landing on this player right now, or null. */
    static @Nullable DamageEvent landingOn(ServerPlayer player) {
        return open != null && open.hit.target == player ? open.hit : null;
    }

    /**
     * Names what heals from now on.
     *
     * @return what it was before: set that again afterwards
     */
    public static @Nullable String healing(@Nullable String source) {
        String before = healing;
        healing = source;
        return before;
    }

    static @Nullable String healing() {
        return healing;
    }

    /** Tokens a run doesn't announce itself, such as coins off the ground. */
    public static void earned(ServerPlayer player, int tokens, String source) {
        StatsRecorder.earned(player, tokens, source);
    }

    /** Charges of the Hotfix that came back without a Patch. */
    public static void chargesFound(ServerPlayer player, int charges, String source) {
        StatsRecorder.supply(player, Measure.FOUND, Supplies.HEALING + "/" + source, charges);
    }

    public static void chargesUsed(ServerPlayer player, int charges) {
        StatsRecorder.supply(player, Measure.USED, Supplies.HEALING, charges);
    }

    /** One utility item did its job and is gone from the stack. */
    public static void utilityUsed(ServerPlayer player, String id) {
        StatsRecorder.supply(player, Measure.UTILITIES, id, 1);
    }

    /** For what is taken off the ground without going into the pack, which the game doesn't announce. */
    public static void pickedUp(ServerPlayer player, ItemEntity item, int count) {
        StatsRecorder.pickedUp(player, item, item.getItem(), count);
    }

    static void clear() {
        open = null;
        healing = null;
    }
}
