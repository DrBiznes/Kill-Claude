package com.killclaude.items.fx;

import com.killclaude.combat.CombatZones;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.net.KcNetwork;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The server's side of the item effects: what to send to whoever is near. Looks only, nothing here changes a hit.
 * How each is drawn is {@code items/fx/client}.
 */
public final class ItemFx {
    private ItemFx() {}

    /** Nobody further off is told. */
    private static final double SEEN = 64;
    /** A fall from this high raises dust. */
    private static final float HARD_FALL = 4;

    /** Set by the client. */
    public static volatile Consumer<ItemFxPayload> onReceive = payload -> {};

    private static int missiles;

    public static void init(IEventBus modBus) {
        FxParticles.PARTICLES.register(modBus);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(ItemFxPayload.TYPE, ItemFxPayload.CODEC, (payload, context) -> onReceive.accept(payload)));
        Statuses.listen((by, target, status) -> {
            if (status == Status.SHOCK || status == Status.COLD) AuraWatch.watch(target);
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> AuraWatch.tick());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> AuraWatch.clear());
        NeoForge.EVENT_BUS.addListener((LivingFallEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && event.getDistance() >= HARD_FALL && CombatZones.isCombatZone(player)) {
                float strength = Math.min(1, event.getDistance() / 14);
                dust(player.serverLevel(), player.position(), 1.2 + 1.2 * strength, strength);
            }
        });
    }

    /** A ring of fire that races out to {@code radius}. */
    public static void fireRing(ServerLevel level, Vec3 at, double radius) {
        send(level, null, ItemFxPayload.Kind.FIRE_RING, at, at, radius, 1, -1, -1);
    }

    /** Ice out of the ground round whoever stands at {@code feet}. */
    public static void frost(ServerLevel level, Vec3 feet, double radius) {
        send(level, null, ItemFxPayload.Kind.FROST, feet, feet, radius, 1, -1, -1);
    }

    /** A blast that reached {@code radius}. */
    public static void shockwave(ServerLevel level, Vec3 at, double radius, double strength) {
        send(level, null, ItemFxPayload.Kind.SHOCKWAVE, at, at, radius, strength, -1, -1);
    }

    /** Lightning that joins two, and stays on them while it lasts. */
    public static void bolt(ServerLevel level, LivingEntity from, LivingEntity to) {
        send(level, null, ItemFxPayload.Kind.BOLT, from.getBoundingBox().getCenter(), to.getBoundingBox().getCenter(), 0, 1, from.getId(), to.getId());
    }

    /** Lightning between two points. */
    public static void bolt(ServerLevel level, Vec3 from, Vec3 to) {
        send(level, null, ItemFxPayload.Kind.BOLT, from, to, 0, 1, -1, -1);
    }

    /** A number for a new missile. */
    public static int newMissile() {
        return ++missiles;
    }

    /** One tick of a missile's flight. */
    public static void missile(ServerLevel level, int id, Vec3 from, Vec3 to) {
        send(level, null, ItemFxPayload.Kind.MISSILE, from, to, 0, 1, id, -1);
    }

    public static void missileHit(ServerLevel level, int id, Vec3 at) {
        send(level, null, ItemFxPayload.Kind.MISSILE_END, at, at, 0, 1, id, -1);
    }

    /**
     * The cloud of a double jump.
     *
     * @param jumper drew their own already, or null
     */
    public static void puff(ServerLevel level, @Nullable ServerPlayer jumper, Vec3 feet) {
        send(level, jumper, ItemFxPayload.Kind.PUFF, feet, feet, 0, 1, -1, -1);
    }

    public static void dust(ServerLevel level, Vec3 feet, double radius, double strength) {
        send(level, null, ItemFxPayload.Kind.DUST, feet, feet, radius, strength, -1, -1);
    }

    /** What a hit with these tags looks like. Real hits don't need it: the client reads their feedback. */
    public static void impact(ServerLevel level, Vec3 at, int tags) {
        send(level, null, ItemFxPayload.Kind.IMPACT, at, at, 0, 1, tags, -1);
    }

    /** A shocked enemy's passed-on lightning: thinner, whiter and quicker than {@link #bolt}. */
    public static void zap(ServerLevel level, LivingEntity from, LivingEntity to) {
        send(level, null, ItemFxPayload.Kind.ZAP, from.getBoundingBox().getCenter(), to.getBoundingBox().getCenter(), 0, 1, from.getId(), to.getId());
    }

    /** Somebody runs low or is in the air with an item that cares. Said every tick; nothing is sent until it changes. */
    public static void aura(LivingEntity who, boolean low, boolean hanging) {
        AuraWatch.own(who, low, hanging);
    }

    static void state(ServerLevel level, LivingEntity target, int flags, int ticks) {
        send(level, null, ItemFxPayload.Kind.STATE, target.position(), target.position(), ticks, 0, target.getId(), flags);
    }

    /** The double jump pushes off: out to {@code radius} and downward. */
    public static void jumpRing(ServerLevel level, Vec3 feet, double radius) {
        send(level, null, ItemFxPayload.Kind.JUMP_RING, feet, feet, radius, 1, -1, -1);
    }

    /** A bolt that felled its enemy turns here. */
    public static void turn(ServerLevel level, Vec3 at, Vec3 way) {
        send(level, null, ItemFxPayload.Kind.TURN, at, at.add(way), 0, 1, -1, -1);
    }

    public static void ignite(ServerLevel level, LivingEntity target) {
        send(level, null, ItemFxPayload.Kind.IGNITE, target.position(), target.position(), target.getBbWidth() / 2, target.getBbHeight() / 3, -1, -1);
    }

    /** The owner's own sign of a heal, from where it came. */
    public static void heal(ServerPlayer owner, Vec3 from, double strength) {
        own(owner, ItemFxPayload.Kind.HEAL, from, strength);
    }

    /** A piece of golden heart arrives: for its owner alone. */
    public static void gold(ServerPlayer owner, Vec3 from) {
        own(owner, ItemFxPayload.Kind.GOLD, from, 1);
    }

    /** On top of the shockwave of an explosion that Payload made bigger. */
    public static void payload(ServerLevel level, Vec3 at, double radius) {
        send(level, null, ItemFxPayload.Kind.PAYLOAD, at, at, radius, 1, -1, -1);
    }

    private static void own(ServerPlayer owner, ItemFxPayload.Kind kind, Vec3 from, double strength) {
        KcNetwork.sendToPlayer(owner, new ItemFxPayload(kind, from, from, 0, (float) Math.clamp(strength, 0, 1), owner.getId(), -1));
    }

    private static void send(ServerLevel level, @Nullable ServerPlayer except, ItemFxPayload.Kind kind, Vec3 a, Vec3 b, double size, double strength, int id, int other) {
        ItemFxPayload payload = new ItemFxPayload(kind, a, b, (float) size, (float) Math.clamp(strength, 0, 1), id, other);
        for (ServerPlayer viewer : level.players()) {
            if (viewer != except && viewer.position().distanceToSqr(a) <= SEEN * SEEN) KcNetwork.sendToPlayer(viewer, payload);
        }
    }
}
