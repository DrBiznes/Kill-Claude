package com.killclaude.items.fx;

import com.killclaude.combat.CombatZones;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.items.Passive;
import com.killclaude.items.fx.ItemFxPayload.Kind;
import com.killclaude.net.KcNetwork;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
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
            if (status == Status.SHOCK || status == Status.COLD || status == Status.BLEED) AuraWatch.watch(target);
            if (status == Status.BLEED) at(Kind.WOUND, target, 0);
        });
        Statuses.onBleedBeat((target, wounds) -> at(Kind.BLEED_BEAT, target, wounds));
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
        send(level, null, Kind.FIRE_RING, at, at, radius, 1, -1, -1, -1);
    }

    /** Ice out of the ground round whoever stands at {@code feet}. */
    public static void frost(ServerLevel level, Vec3 feet, double radius) {
        send(level, null, Kind.FROST, feet, feet, radius, 1, -1, -1, -1);
    }

    /** The same as the Cold Boot Band's going off, on its own rung. */
    public static void bandFrost(ServerLevel level, Vec3 feet, double radius) {
        send(level, null, Kind.FROST, feet, feet, radius, 2, -1, -1, -1);
    }

    /** A blast that reached {@code radius}. */
    public static void shockwave(ServerLevel level, Vec3 at, double radius, double strength) {
        send(level, null, Kind.SHOCKWAVE, at, at, radius, strength, -1, -1, -1);
    }

    /** Lightning that joins two, and stays on them while it lasts. */
    public static void bolt(ServerLevel level, LivingEntity from, LivingEntity to) {
        send(level, null, Kind.BOLT, centre(from), centre(to), 0, 0, from.getId(), to.getId(), -1);
    }

    /** Lightning between two points. */
    public static void bolt(ServerLevel level, Vec3 from, Vec3 to) {
        send(level, null, Kind.BOLT, from, to, 0, 0, -1, -1, -1);
    }

    /** A Legendary's lightning: thicker, forked further, with a flash where it strikes. */
    public static void heavyBolt(ServerLevel level, Vec3 from, LivingEntity to) {
        send(level, null, Kind.BOLT, from, centre(to), 0, 1, -1, to.getId(), -1);
    }

    /** Lightning that leaves {@code owner} from the worn model of {@code item}. */
    public static void boltFrom(ServerPlayer owner, Passive item, LivingEntity to, boolean heavy) {
        send(owner.serverLevel(), null, Kind.BOLT, centre(owner), centre(to), 0, heavy ? 1 : 0, owner.getId(), to.getId(), item.ordinal());
    }

    private static Vec3 centre(LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    /** A number for a new missile. */
    public static int newMissile() {
        return ++missiles;
    }

    /** One tick of a missile's flight. */
    public static void missile(ServerLevel level, int id, Vec3 from, Vec3 to) {
        send(level, null, Kind.MISSILE, from, to, 0, 0, id, -1, -1);
    }

    /**
     * The same for an item's missile.
     *
     * @param heavy a Legendary's: bigger, with a thicker trail
     * @param owner who carries {@code item}: a missile that starts near them leaves from its worn model
     */
    public static void missile(ServerLevel level, int id, Vec3 from, Vec3 to, boolean heavy, ServerPlayer owner, Passive item) {
        send(level, null, Kind.MISSILE, from, to, 0, heavy ? 1 : 0, id, owner.getId(), item.ordinal());
    }

    public static void missileHit(ServerLevel level, int id, Vec3 at) {
        missileHit(level, id, at, false);
    }

    public static void missileHit(ServerLevel level, int id, Vec3 at, boolean heavy) {
        send(level, null, Kind.MISSILE_END, at, at, 0, heavy ? 1 : 0, id, -1, -1);
    }

    // ---- On the worn model -------------------------------------------------------------------

    /** A flash at the model of {@code item} on {@code wearer}. */
    public static void spot(ServerPlayer wearer, Passive item) {
        spot(wearer, item, false);
    }

    public static void spot(ServerPlayer wearer, Passive item, boolean heavy) {
        send(wearer.serverLevel(), null, Kind.SPOT, wearer.position(), wearer.position(), 0, heavy ? 1 : 0, wearer.getId(), -1, item.ordinal());
    }

    // ---- The older items' signs ----------------------------------------------------------------

    /**
     * The sign of {@code item} for everyone near (client/Signs reads the numbers).
     *
     * @param id    the entity it is on, -1 for none
     * @param other the sign's own number; for one that starts at a worn model, whose
     */
    public static void sign(ServerLevel level, Passive item, Vec3 a, Vec3 b, double size, double strength, int id, int other) {
        send(level, null, Kind.SIGN, a, b, size, strength, id, other, item.ordinal());
    }

    /** The same for its owner alone: what only says that an item of theirs worked. */
    public static void ownSign(ServerPlayer owner, Passive item, Vec3 a, Vec3 b, double strength, int id, int other) {
        KcNetwork.sendToPlayer(owner, new ItemFxPayload(Kind.SIGN, a, b, 0, (float) Math.clamp(strength, 0, 1), id, other, item.ordinal()));
    }

    /** For its owner alone: {@code item} is why something happened to {@code on}. */
    public static void mark(ServerPlayer owner, Passive item, LivingEntity on) {
        ownSign(owner, item, centre(on), owner.position(), 1, on.getId(), owner.getId());
    }

    /** Over or on somebody. */
    public static void sign(Passive item, LivingEntity on) {
        if (on.level() instanceof ServerLevel level) sign(level, item, centre(on), centre(on), 0, 1, on.getId(), 0);
    }

    /** From the worn model of {@code item} on {@code wearer} to {@code to}. */
    public static void signFrom(ServerPlayer wearer, Passive item, LivingEntity to, double strength) {
        sign(wearer.serverLevel(), item, centre(to), centre(wearer), 0, strength, to.getId(), wearer.getId());
    }

    /** The Attention Head's beam, which stays on while this is said again in time. */
    public static void gaze(ServerPlayer owner, LivingEntity on, double focus) {
        send(owner.serverLevel(), null, Kind.GAZE, owner.position(), centre(on), GAZE_HOLD, focus, owner.getId(), on.getId(), -1);
    }

    /** How often the beam is said again, and how long a client keeps it without. */
    public static final int GAZE_AGAIN = 3;
    private static final int GAZE_HOLD = GAZE_AGAIN + 3;

    /** A figure that only this player's client knows runs between the two points, carrying what has a flash. */
    public static void standIn(ServerPlayer viewer, Vec3 from, Vec3 to) {
        KcNetwork.sendToPlayer(viewer, new ItemFxPayload(Kind.STAND_IN, from, to, 0, 0, -1, -1, -1));
    }

    /** Load Balancer's lightning: the {@code jump}th, from 0, thicker than the one before. */
    public static void balancedBolt(ServerLevel level, LivingEntity from, LivingEntity to, int jump) {
        send(level, null, Kind.BOLT, centre(from), centre(to), jump + 1, 0, from.getId(), to.getId(), Passive.LOAD_BALANCER.ordinal());
    }

    /** Where a storm over {@code at} hangs: a little above, but under whatever roof there is. */
    public static Vec3 cloudOver(ServerLevel level, Vec3 at) {
        BlockHitResult roof = level.clip(new ClipContext(at, at.add(0, 2.7, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        double top = roof.getType() == HitResult.Type.MISS ? at.y + 2.2 : Math.max(at.y, roof.getLocation().y - 0.5);
        return new Vec3(at.x, top, at.z);
    }

    // ---- The upper rungs -----------------------------------------------------------------------

    public static void cascade(ServerLevel level, Vec3 at, double radius, double strength) {
        send(level, null, Kind.CASCADE, at, at, radius, strength, -1, -1, -1);
    }

    public static void blast(ServerLevel level, Vec3 at, double radius, double strength) {
        send(level, null, Kind.BLAST, at, at, radius, strength, -1, -1, -1);
    }

    public static void orphans(ServerLevel level, Vec3 at) {
        send(level, null, Kind.ORPHANS, at, at, 0, 1, -1, -1, -1);
    }

    public static void crit(ServerLevel level, LivingEntity target) {
        at(Kind.CRIT, target, 0);
    }

    public static void cherry(ServerPlayer owner) {
        at(Kind.CHERRY, owner, 0);
    }

    public static void shatter(ServerLevel level, Vec3 at, double radius) {
        send(level, null, Kind.SHATTER, at, at, radius, 1, -1, -1, -1);
    }

    /** @param cloud where its cloud hangs ({@link #cloudOver}) */
    public static void surge(ServerLevel level, Vec3 at, Vec3 cloud, double range, int ticks) {
        send(level, null, Kind.SURGE, at, cloud, range, 1, -1, ticks, -1);
    }

    public static void crater(ServerLevel level, Vec3 feet, double radius) {
        send(level, null, Kind.CRATER, feet, feet, radius, 1, -1, -1, -1);
    }

    public static void column(ServerLevel level, Vec3 feet) {
        send(level, null, Kind.COLUMN, feet, feet, 0, 1, -1, -1, -1);
    }

    /** @param legendary Double Dispatch's; else Recursion's */
    public static void ghost(LivingEntity target, int delay, boolean legendary) {
        send((ServerLevel) target.level(), null, Kind.GHOST, centre(target), centre(target), 0, legendary ? 1 : 0, target.getId(), delay, -1);
    }

    public static void lance(ServerPlayer shooter, LivingEntity target) {
        Vec3 from = shooter.getEyePosition().add(0, -0.25, 0);
        send(shooter.serverLevel(), null, Kind.LANCE, from, centre(target), 0, 1, shooter.getId(), target.getId(), -1);
    }

    public static void flush(ServerLevel level, Vec3 at, double radius) {
        send(level, null, Kind.FLUSH, at, at, radius, 1, -1, -1, -1);
    }

    public static void crescent(ServerLevel level, Vec3 from, Vec3 to, double wide) {
        send(level, null, Kind.CRESCENT, from, to, wide, 1, -1, -1, -1);
    }

    public static void throttle(LivingEntity softened) {
        at(Kind.THROTTLE, softened, 0);
    }

    public static void root(LivingEntity boss) {
        at(Kind.ROOT, boss, 0);
    }

    public static void load(ServerPlayer owner, int enemies) {
        at(Kind.LOAD, owner, enemies);
    }

    public static void parcel(ServerPlayer owner) {
        at(Kind.PARCEL, owner, 0);
    }

    public static void bloodBurst(ServerLevel level, Vec3 at, double radius) {
        send(level, null, Kind.BLOOD_BURST, at, at, radius, 1, -1, -1, -1);
    }

    public static void bloodLink(ServerLevel level, Vec3 from, LivingEntity to) {
        send(level, null, Kind.BLOOD_LINK, from, centre(to), 0, 1, to.getId(), -1, -1);
    }

    /** Something that happens on an entity: its middle, its id and a number. */
    private static void at(Kind kind, LivingEntity on, int number) {
        if (on.level() instanceof ServerLevel level) send(level, null, kind, centre(on), centre(on), on.getBbWidth() / 2, 1, on.getId(), number, -1);
    }

    /**
     * The cloud of a double jump.
     *
     * @param jumper drew their own already, or null
     */
    public static void puff(ServerLevel level, @Nullable ServerPlayer jumper, Vec3 feet) {
        send(level, jumper, Kind.PUFF, feet, feet, 0, 1, -1, -1, -1);
    }

    public static void dust(ServerLevel level, Vec3 feet, double radius, double strength) {
        send(level, null, Kind.DUST, feet, feet, radius, strength, -1, -1, -1);
    }

    /** What a hit with these tags looks like. Real hits don't need it: the client reads their feedback. */
    public static void impact(ServerLevel level, Vec3 at, int tags) {
        send(level, null, Kind.IMPACT, at, at, 0, 1, tags, -1, -1);
    }

    /** A shocked enemy's passed-on lightning: thinner, whiter and quicker than {@link #bolt}. */
    public static void zap(ServerLevel level, LivingEntity from, LivingEntity to) {
        send(level, null, Kind.ZAP, from.getBoundingBox().getCenter(), to.getBoundingBox().getCenter(), 0, 1, from.getId(), to.getId(), -1);
    }

    /** Somebody runs low or is in the air with an item that cares. Said every tick; nothing is sent until it changes. */
    public static void aura(LivingEntity who, boolean low, boolean hanging) {
        AuraWatch.own(who, low, hanging);
    }

    static void state(ServerLevel level, LivingEntity target, int flags, int ticks) {
        send(level, null, Kind.STATE, target.position(), target.position(), ticks, 0, target.getId(), flags, -1);
    }

    /** The double jump pushes off: out to {@code radius} and downward. */
    public static void jumpRing(ServerLevel level, Vec3 feet, double radius) {
        send(level, null, Kind.JUMP_RING, feet, feet, radius, 1, -1, -1, -1);
    }

    /** A bolt that felled its enemy turns here. */
    public static void turn(ServerLevel level, Vec3 at, Vec3 way) {
        send(level, null, Kind.TURN, at, at.add(way), 0, 1, -1, -1, -1);
    }

    public static void ignite(ServerLevel level, LivingEntity target) {
        send(level, null, Kind.IGNITE, target.position(), target.position(), target.getBbWidth() / 2, target.getBbHeight() / 3, -1, -1, -1);
    }

    /** The owner's own sign of a heal, from where it came. */
    public static void heal(ServerPlayer owner, Vec3 from, double strength) {
        own(owner, Kind.HEAL, from, strength);
    }

    /** A piece of golden heart arrives: for its owner alone. */
    public static void gold(ServerPlayer owner, Vec3 from) {
        own(owner, Kind.GOLD, from, 1);
    }

    /** On top of the shockwave of an explosion that Payload made bigger. */
    public static void payload(ServerLevel level, Vec3 at, double radius) {
        send(level, null, Kind.PAYLOAD, at, at, radius, 1, -1, -1, -1);
    }

    private static void own(ServerPlayer owner, ItemFxPayload.Kind kind, Vec3 from, double strength) {
        KcNetwork.sendToPlayer(owner, new ItemFxPayload(kind, from, from, 0, (float) Math.clamp(strength, 0, 1), owner.getId(), -1, -1));
    }

    private static void send(ServerLevel level, @Nullable ServerPlayer except, ItemFxPayload.Kind kind, Vec3 a, Vec3 b, double size, double strength, int id, int other, int item) {
        ItemFxPayload payload = new ItemFxPayload(kind, a, b, (float) size, (float) Math.clamp(strength, 0, 1), id, other, item);
        for (ServerPlayer viewer : level.players()) {
            if (viewer != except && viewer.position().distanceToSqr(a) <= SEEN * SEEN) KcNetwork.sendToPlayer(viewer, payload);
        }
    }
}
