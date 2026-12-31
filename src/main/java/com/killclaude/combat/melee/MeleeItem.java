package com.killclaude.combat.melee;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.Stat;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.combat.weapon.KitTuning;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import com.killclaude.motion.Motions;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** A melee weapon that goes through a {@link Chain} on LMB and has a {@link Special} on RMB. All of it runs on the server. */
public class MeleeItem extends ActionItem {
    /** A press this long before the weapon is ready still counts, so that one can tap along. */
    private static final int EARLY = 8;

    private static final class State {
        /** The hit that comes next. */
        int step;
        int swings;
        /** Fractions carry, so that attack speed scales smoothly. */
        double readyAt;
        double chainEndsAt;
        int wantedUntil = -1;
        /** The hit that has begun and hasn't landed. */
        @Nullable Hit coming;
        int landsAt;
        Special.@Nullable Use use;
        /** The weapon the use is of. */
        @Nullable MeleeItem used;
    }

    /** One for each player, whichever weapon it is: changing weapons must not skip a recovery. */
    private static final Map<UUID, State> STATES = new HashMap<>();

    public final Chain chain;
    private final Special special;

    /** How many hits of the chain this player has begun, for tests. */
    public static int swings(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        return s == null ? 0 : s.swings;
    }

    public MeleeItem(Properties properties, Chain chain, Special special) {
        super(properties);
        this.chain = chain;
        this.special = special;
    }

    @Override
    public boolean hasSecondary() {
        return true;
    }

    @Override
    public void press(ServerPlayer player, ItemStack stack, boolean secondary) {
        State s = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        if (secondary) {
            special(player, s);
        } else if (s.use == null || !special.pressed(player, s.use)) {
            s.wantedUntil = now(player) + EARLY;
            act(player, s, true);
        }
    }

    @Override
    public void heldTick(ServerPlayer player, ItemStack stack, int primaryTicks, int secondaryTicks) {
        State s = STATES.get(player.getUUID());
        if (s == null) return;
        if (s.use != null) {
            s.use.age++;
            s.use.primary = primaryTicks > 0;
            if (!special.tick(player, this, s.use, secondaryTicks > 0)) finish(player, s);
            return;
        }
        if (secondaryTicks > 0) special(player, s);
        if (s.use == null) act(player, s, primaryTicks > 0);
    }

    @Override
    public void deselected(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        if (s == null) return;
        if (s.use != null || s.coming != null) Motions.stop(player);
        if (s.use != null) finish(player, s);
        s.coming = null;
        s.step = 0;
        s.wantedUntil = -1;
    }

    static void forget(ServerPlayer player) {
        // Before the hands-off of the input path, which no longer finds the use after this: whatever it did to the player goes here.
        State s = STATES.remove(player.getUUID());
        if (s != null && s.use != null && s.used != null) s.used.special.end(player);
        for (var weapon : MeleeModule.ALL) weapon.get().special.forget(player);
    }

    static void clear() {
        STATES.clear();
        for (var weapon : MeleeModule.ALL) weapon.get().special.clear();
    }

    // --- the chain ------------------------------------------------------------------------------

    private void act(ServerPlayer player, State s, boolean held) {
        int now = now(player);
        if (s.coming != null) {
            int waited = now - s.landsAt;
            if (waited < 0 || held && waited < s.coming.hold) return;
            Hit hit = s.coming;
            s.coming = null;
            s.readyAt += waited;
            s.chainEndsAt += waited;
            if (hit.landing != null) show(player, hit.landing, speed(player), Vec3.ZERO, 0);
            land(player, hit, hit.damage(waited), waited >= hit.hold && hit.hold > 0);
            return;
        }
        if (now < s.readyAt || !held && now > s.wantedUntil) return;
        if (now > s.chainEndsAt) s.step = 0;
        s.wantedUntil = -1;
        Hit hit = chain.hits().get(s.step);
        s.step = (s.step + 1) % chain.hits().size();
        s.swings++;

        double speed = speed(player), from = s.readyAt > now - 1 ? s.readyAt : now;
        s.readyAt = from + KitTuning.scaled(hit.ticks, speed);
        s.chainEndsAt = s.readyAt + Chain.PATIENCE;
        s.landsAt = now + (int) Math.round(hit.lands / speed);

        player.swing(InteractionHand.MAIN_HAND, true);
        show(player, hit.move, speed, KitTargeting.horizontalLook(player).scale(hit.step), 0);
        Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_SWING, player, null, null, 1.0, 0));
        if (s.landsAt > now) s.coming = hit;
        else land(player, hit, hit.damage, false);
    }

    private void land(ServerPlayer player, Hit hit, double damage, boolean full) {
        boolean thrust = hit.shape == Hit.Shape.THRUST;
        List<LivingEntity> targets = thrust ? KitTargeting.lane(player, hit.reach, hit.width) : KitTargeting.cone(player, hit.reach, hit.width);
        LooseHits.swing(player, hit.reach, thrust ? 24 : hit.width, chain.loose());
        MeleeFx.hit(player, this, hit, chain.pitch(), full);
        for (LivingEntity target : targets) strike(player, target, DamageEvent.Kind.MELEE, damage * special.bladeShare(), hit.push, hit.lift, hit.hitStop);
        special.landed(player, this, hit, targets);
        if (!targets.isEmpty()) KitFx.sound(player, hit.hitStop > 3 ? SoundEvents.PLAYER_ATTACK_KNOCKBACK : SoundEvents.PLAYER_ATTACK_STRONG, 0.8f, chain.pitch());
    }

    /** One blow of this weapon, away from the player. A boss is not moved by it: the pipeline's push knows nothing of weight. */
    public void strike(ServerPlayer player, LivingEntity target, DamageEvent.Kind kind, double damage, double push, double lift, int hitStop) {
        if (Stasis.onlySlows(target)) {
            push = 0;
            lift = 0;
        }
        Combat.api().damage(DamageEvent.of(player, target, id(), kind, damage).hitStop(hitStop).knockback(KitTargeting.away(player, target).scale(push).add(0, lift, 0)));
        boolean plain = ItemTiers.byRarity(new ItemStack(this).getRarity()) == Tier.COMMON;
        KitFx.particles(player.serverLevel(), plain ? ParticleTypes.CRIT : ParticleTypes.ENCHANTED_HIT, target.getBoundingBox().getCenter(), 3 + hitStop, 0.15, 0.3);
    }

    // --- the special ----------------------------------------------------------------------------

    private void special(ServerPlayer player, State s) {
        // A blow that has begun is finished first.
        if (s.use != null || s.coming != null || !ready(player)) return;
        s.use = new Special.Use();
        s.used = this;
        s.use.way = KitTargeting.horizontalLook(player);
        s.step = 0;
        s.wantedUntil = -1;
        player.swing(InteractionHand.MAIN_HAND, true);
        Combat.api().fireTrigger(new TriggerContext(TriggerType.ON_SWING, player, null, null, 1.0, 0));
        if (!special.tick(player, this, s.use, true)) finish(player, s);
    }

    private void finish(ServerPlayer player, State s) {
        int recharge = special.recharge(s.use);
        s.use = null;
        special.end(player);
        rechargeCooldown(player, recharge);
        s.readyAt = Math.max(s.readyAt, now(player) + 4);
    }

    // --- helpers --------------------------------------------------------------------------------

    /** Tells the player's own client what the hands do and where it carries them, and everybody what the body does. */
    public static void show(ServerPlayer player, Move move, double speed, Vec3 push, int glide) {
        if (move.motion() != null) Motions.play(player, move.motion(), move.ticks(speed));
        // A test's player has nobody at the other end.
        if (player.connection != null && player.connection.hasChannel(MeleePayload.TYPE)) PacketDistributor.sendToPlayer(player, new MeleePayload(move, (float) speed, push, glide));
    }

    private static double speed(ServerPlayer player) {
        return Math.max(0.1, Combat.api().stats(player).get(Stat.ATTACK_SPEED));
    }

    private static int now(ServerPlayer player) {
        return player.server.getTickCount();
    }

    /** Its hits go by its own name, so that the shrine, the statistics and the director know them. */
    public ResourceLocation id() {
        return BuiltInRegistries.ITEM.getKey(this);
    }
}
