package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Sheet;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The Parry (docs/SUBAGENTS.md §2): darts in front of its owner as a shield for three quarters of a second. A hit caught then does
 * nothing, gives back three quarters of the wait, and the owner's next hit sets off all their on-hit items: its chance to start them is so
 * high that every roll comes up ({@link DamageEvent#procCoefficient}). What a chain makes of it rolls as always.
 */
final class ParryGuard implements Ability {
    private static final int WAIT = 600, WINDOW = 15;
    private static final double SURE = 1000;

    /** Who has a window open, and whose next hit is charged. Memory only: both are gone in moments. */
    private static final Map<UUID, ParryGuard> WINDOWS = new HashMap<>();
    private static final Set<UUID> CHARGED = new HashSet<>();

    private int ticks, lasts;
    private Sheet has = Sheet.NONE;
    private @Nullable ServerPlayer owner;
    private boolean caught;
    private @Nullable SubagentEntity pet;
    private @Nullable PropEntity shield;

    static void init(IEventBus bus) {
        bus.addListener((ServerStoppedEvent event) -> clear());
        RunEvents.listen((run, event) -> {
            if (event instanceof RunEvent.Began || event instanceof RunEvent.Over) clear();
        });
        // What doesn't go through the pipeline, as a plain mob's blow.
        bus.addListener((LivingIncomingDamageEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && !event.getSource().is(KcIds.COMBAT_DAMAGE)
                    && event.getSource().getEntity() instanceof LivingEntity by && by != player && catches(player, by)) event.setCanceled(true);
        });
        Combat.api().registerTrigger(TriggerType.ON_DAMAGE_TAKEN, ctx -> {
            DamageEvent hit = ctx.damage();
            // A burn that ticks is not a hit to catch.
            if (hit == null || hit.cancelled || hit.kind == DamageEvent.Kind.STATUS || !(hit.amount > 0)) return;
            if (ctx.owner() instanceof ServerPlayer player && hit.attacker != player && catches(player, hit.attacker)) hit.cancelled = true;
        });
        Combat.api().registerTrigger(TriggerType.MODIFY_HIT, ctx -> {
            DamageEvent hit = ctx.damage();
            if (hit != null && charges(ctx.owner().getUUID(), hit)) hit.procCoefficient = SURE;
        });
        // Used up by the first that lands.
        Combat.api().registerTrigger(TriggerType.ON_HIT, ctx -> {
            if (ctx.damage() != null && ctx.damage().procCoefficient == SURE) CHARGED.remove(ctx.owner().getUUID());
        });
        bus.addListener((ServerTickEvent.Post event) -> {
            if (CHARGED.isEmpty() || event.getServer().getTickCount() % 4 != 0) return;
            for (UUID id : CHARGED) {
                ServerPlayer player = event.getServer().getPlayerList().getPlayer(id);
                if (player == null) continue;
                Vec3 look = player.getLookAngle();
                Vec3 hand = player.getEyePosition().add(look.x * 0.5 - look.z * 0.35, -0.45, look.z * 0.5 + look.x * 0.35);
                player.serverLevel().sendParticles(ParticleTypes.WAX_ON, hand.x, hand.y, hand.z, 1, 0.12, 0.12, 0.12, 0);
            }
        });
    }

    private static boolean charges(UUID id, DamageEvent hit) {
        return CHARGED.contains(id) && hit.procDepth == 0 && hit.kind != DamageEvent.Kind.STATUS && hit.procCoefficient > 0;
    }

    private static void clear() {
        WINDOWS.clear();
        CHARGED.clear();
    }

    @Override
    public int waitTicks() {
        return WAIT;
    }

    @Override
    public boolean start(SubagentEntity pet, ServerPlayer owner, Sheet has) {
        this.pet = pet;
        this.owner = owner;
        this.has = has;
        lasts = window(has);
        ticks = 0;
        caught = false;
        WINDOWS.put(owner.getUUID(), this);
        shield = PropEntity.spawn(SubagentProps.SHIELD.get(), owner, front(owner).add(0, -0.45 * has.times(Boost.SIZE), 0), lasts + 2, Shape.lookOf(pet));
        shield.big(has.times(Boost.SIZE));
        pet.errand(front(owner));
        pet.play("parry");
        KitFx.sound(pet, SoundEvents.ARMOR_EQUIP_IRON.value(), 0.8f, 1.5f);
        return true;
    }

    /** How long it stands: {@link Boost#LINGER} at half its percentage, or a parry would be no feat. */
    static int window(Sheet has) {
        return Math.round(WINDOW * (1 + has.percent(Boost.LINGER) / 200f));
    }

    /** The share of the wait a catch gives back. Even at the most there can be, some is left. */
    static float back(Sheet has) {
        return 0.75f * has.times(Boost.PUNCH);
    }

    /** How near a friend has to stand for a bigger pane to be before them too: 1.5 blocks for 15 percent. A plain one is its owner's alone. */
    static double cover(Sheet has) {
        return has.percent(Boost.SIZE) / 10.0;
    }

    /** The pane this player is behind: their own, or a friend's that is big enough. */
    private static @Nullable ParryGuard before(ServerPlayer player) {
        ParryGuard own = WINDOWS.get(player.getUUID());
        if (own != null) return own;
        for (ParryGuard guard : WINDOWS.values()) {
            if (guard.owner != null && guard.owner.isAlive() && guard.owner.level() == player.level() && guard.owner.distanceTo(player) <= cover(guard.has)) return guard;
        }
        return null;
    }

    private static Vec3 front(ServerPlayer owner) {
        return owner.getEyePosition().add(owner.getLookAngle().scale(1.3)).add(0, -0.35, 0);
    }

    /** Every hit while the window is open is stopped. The first is the catch. */
    private static boolean catches(ServerPlayer player, @Nullable LivingEntity by) {
        ParryGuard guard = before(player);
        if (guard == null || guard.owner == null || guard.pet == null || guard.pet.isRemoved()) return false;
        if (!guard.caught) guard.catchIt(guard.owner, by);
        return true;
    }

    private void catchIt(ServerPlayer owner, @Nullable LivingEntity by) {
        caught = true;
        ServerLevel level = owner.serverLevel();
        Subagents.Pet mine = Subagents.of(owner);
        if (mine != null && mine.wait > 0) {
            mine.wait = Math.max(1, mine.wait - Math.round(mine.waitOf * back(has)));
            if (pet != null) pet.showWait(mine.wait, mine.waitOf);
        }
        CHARGED.add(owner.getUUID());
        if (pet != null) pet.play("parry_catch");
        // Two ticks of stillness.
        if (by != null) Combat.api().hitStop(by, 2);
        Vec3 at = front(owner);
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 12, 0.3, 0.3, 0.3, 0.2);
        KitFx.sound(level, at, SoundEvents.ANVIL_PLACE, 0.5f, 2.0f);
        KitFx.sound(level, at, SoundEvents.NOTE_BLOCK_BELL.value(), 1.0f, 1.8f);
    }

    @Override
    public boolean tick(SubagentEntity pet, ServerPlayer owner) {
        pet.errand(front(owner));
        pet.face(owner.position().add(owner.getLookAngle().scale(8)));
        if (shield != null) shield.setPos(front(owner).add(0, -0.45 * has.times(Boost.SIZE), 0));
        if (++ticks < lasts) return true;
        if (!caught) pet.play("parry_miss");
        WINDOWS.remove(owner.getUUID(), this);
        shield = null;
        pet.errand(null);
        return false;
    }

    @Override
    public void drop() {
        WINDOWS.values().remove(this);
        if (shield != null) shield.discard();
        shield = null;
    }
}
