package com.killclaude.combat.spell;

import com.killclaude.combat.arsenal.DelayedHits;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** A staff in the hand: repeated casts, a chain that ends in a finisher, or a charge held and let go. */
public class StaffItem extends SpellItem {
    private final StaffSpell staff;
    /** Each caster's last step in the chain, and the game time the next cast was allowed. */
    private final Map<ServerPlayer, long[]> steps = new WeakHashMap<>();

    public StaffItem(Properties properties, StaffSpell spell) {
        super(properties, spell);
        this.staff = spell;
    }

    /**
     * The step a cast is.
     *
     * @param last       the step before it, or -1
     * @param sinceReady ticks since it was allowed
     */
    public static int nextStep(int last, long sinceReady, int gap, int chain) {
        return last < 0 || sinceReady > gap ? 0 : (last + 1) % chain;
    }

    @Override
    protected void primary(ServerPlayer player, ItemStack stack) {
        // A charge goes off on letting go, not on the press.
        if (staff.charges() || !ready(player)) return;
        if (staff.chain() <= 1) {
            basic(player, stack);
            return;
        }
        long now = player.level().getGameTime();
        long[] last = steps.get(player);
        int step = last == null ? 0 : nextStep((int) last[0], now - last[1], staff.chainGap(), staff.chain());
        boolean finisher = step == staff.chain() - 1;
        if (finisher) {
            ServerLevel level = player.serverLevel();
            DelayedHits.later(StaffSpell.FINISHER_LANDS, () -> {
                if (!Magic.gone(player, level)) staff.step(player, stack, step);
            });
        } else {
            staff.step(player, stack, step);
        }
        int ticks = Magic.interval(player, staff.stepCooldown(step));
        player.getCooldowns().addCooldown(this, ticks);
        steps.put(player, new long[] {step, now + ticks});
        pose(player, finisher ? Pose.FINISHER : Pose.BASIC);
        Magic.cast(player);
    }

    @Override
    public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {
        if (staff.charges()) {
            if (primaryTicks > 0 && ready(player)) {
                staff.charging(player, primaryTicks);
                pose(player, Pose.CHARGE);
            } else if (!busy(player)) {
                letGo(player);
            }
        } else if (primaryTicks > 1) {
            primary(player, stack);
        }
    }

    @Override
    public void release(ServerPlayer player, ItemStack stack, boolean secondary, int heldTicks) {
        if (!staff.charges() || secondary || heldTicks <= 0) return;
        if (!ready(player)) {
            letGo(player);
            return;
        }
        staff.loose(player, stack, heldTicks);
        attackCooldown(player, staff.cooldown());
        pose(player, Pose.RELEASE);
        Magic.cast(player);
    }

    @Override
    protected String move() {
        return staff.move();
    }
}
