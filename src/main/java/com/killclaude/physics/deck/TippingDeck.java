package com.killclaude.physics.deck;

import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.physics.GrabController;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.UUID;
import java.util.function.DoubleSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A deck that tips to the heavier side: one body of a level, long from west to east, that turns about its long axis. Not the
 * solver but this class decides how far, from who and what stands on which side, so it can be tuned and never swings about.
 * Everything on it slides down: feet by {@link Slope}, loose bodies by themselves or with a push from here. Server thread only.
 */
public final class TippingDeck implements KinematicMover.Path {
    /**
     * @param id    the deck's own, and that of the body it is in the level
     * @param from  the box its blocks are in, with whatever stands on it
     * @param floor feet height on it while it is level
     * @param most  degrees it tips at most
     */
    public record Shape(String id, BlockPos from, BlockPos to, int floor, double most) {
        Vec3 middle() {
            return new Vec3((from.getX() + to.getX() + 1) / 2.0, floor, (from.getZ() + to.getZ() + 1) / 2.0);
        }

        double halfLong() {
            return (to.getX() + 1 - from.getX()) / 2.0;
        }

        double halfWide() {
            return (to.getZ() + 1 - from.getZ()) / 2.0;
        }
    }

    private static final double MASS = 400;
    /** A whole party this far out, as a share of half the width, tips it all the way. */
    private static final double ALL_THE_WAY = 0.55;
    /** What an enemy and a block's mass weigh against the players there are, who weigh one together. */
    private static final double ENEMY = 0.12, LOOSE = 0.05;
    /** How hard it is drawn to where it wants to be: there in a second and a half, without swinging past. */
    private static final double DRAW = 3.4;
    /** Degrees a loose block holds on for: less than feet do, so it goes first and shows the way. */
    private static final double LOOSE_GRIPS = 2;
    /** Blocks a second a block slides on the steepest slope. */
    private static final double SLIDES = 5;

    private final LiveSite live;
    private final Shape shape;
    private double tilt, speed, wanted, before;
    private boolean still, creaked;
    private @Nullable DoubleSupplier swell;
    private @Nullable Vec3 own;
    private @Nullable UUID ownOf;

    private TippingDeck(LiveSite live, Shape shape) {
        this.live = live;
        this.shape = shape;
    }

    /** Has the deck ready in every run. Its blocks are the level's, floor of {@link DeckModule#PLANKS}. */
    public static void author(Site site, Shape shape) {
        site.body(new Site.Body(shape.id, shape.from, shape.to, MASS, KinematicMover.hold(), null, null));
        site.laterPaths.put(shape.id, swing(shape.most));
        site.onSetup.add(live -> {
            TippingDeck deck = new TippingDeck(live, shape);
            live.memory().put("deck_" + shape.id, deck);
            live.drive(shape.id, deck);
            deck.tick();
        });
    }

    public static TippingDeck of(LiveSite live, String id) {
        TippingDeck deck = (TippingDeck) live.memory().get("deck_" + id);
        if (deck == null) throw new IllegalArgumentException(live.site.id + " has no deck " + id);
        return deck;
    }

    /** All the way to one side and to the other, for the level checks. */
    private static KinematicMover.Path swing(double most) {
        return new KinematicMover.Path() {
            @Override
            public Vec3 offset(double seconds) {
                return Vec3.ZERO;
            }

            @Override
            public double topSpin() {
                return 1;
            }

            @Override
            public double pitch(double seconds) {
                return Math.toRadians(most) * Math.sin(seconds);
            }

            @Override
            public double topSpeed() {
                return 0;
            }
        };
    }

    // ---- For whoever plays on it ---------------------------------------------------------------------

    /** Degrees now: above 0 the south side is low, below 0 the north side. */
    public double tilt() {
        return tilt;
    }

    public double most() {
        return shape.most;
    }

    /** Degrees added to what the weights ask for, every tick: waves under it, a boss that stamps. Null ends it. */
    public void swell(@Nullable DoubleSupplier degrees) {
        swell = degrees;
    }

    /** The same, by a fixed amount. 0 ends it. */
    public void swell(double degrees) {
        swell = degrees == 0 ? null : () -> degrees;
    }

    /** Level, whoever stands where: a deck that has done its job. */
    public void still(boolean still) {
        this.still = still;
    }

    /** What a place on the level deck is in the world now. The place is in the level's coordinates. */
    public Vec3 onDeck(Vec3 place) {
        double a = Math.toRadians(tilt), sin = Math.sin(a), cos = Math.cos(a);
        Vec3 off = place.subtract(shape.middle());
        return live.site.world(shape.middle().add(off.x, off.y * cos - off.z * sin, off.y * sin + off.z * cos));
    }

    /** The other way round: where on the level deck a point of the world is, in the level's coordinates. */
    public Vec3 place(Vec3 world) {
        double a = -Math.toRadians(tilt), sin = Math.sin(a), cos = Math.cos(a);
        Vec3 off = world.subtract(live.site.world(shape.middle()));
        return shape.middle().add(off.x, off.y * cos - off.z * sin, off.y * sin + off.z * cos);
    }

    /** Whether something is on the deck, or in a jump over it. */
    public boolean holds(Vec3 world) {
        Vec3 off = place(world).subtract(shape.middle());
        return Math.abs(off.x) < shape.halfLong() + 0.3 && Math.abs(off.z) < shape.halfWide() + 0.3 && off.y > -1 && off.y < 5;
    }

    /** Whether its body is there: only while somebody is near. */
    public boolean there() {
        return live.bodyId(shape.id) != null;
    }

    // ---- Once a tick -----------------------------------------------------------------------------------

    private void tick() {
        live.after(1, this::tick);
        if (live.playersHere().isEmpty() || !there()) return;
        wanted = still ? 0 : Mth.clamp(weigh() / ALL_THE_WAY, -1, 1) * shape.most;
        if (swell != null) wanted = Mth.clamp(wanted + swell.getAsDouble(), -shape.most, shape.most);
        if (Math.abs(speed) > 0.35 * shape.most && !creaked) {
            Vec3 at = live.site.world(shape.middle());
            live.level.playSound(null, at.x, at.y, at.z, SoundEvents.BAMBOO_WOOD_DOOR_OPEN, net.minecraft.sounds.SoundSource.BLOCKS, 1.4f, 0.5f);
            creaked = true;
        } else if (Math.abs(speed) < 1) {
            creaked = false;
        }
    }

    /** How far out the weight is, as a share of half the width: south is above 0. Also gives the slide to what is no player. */
    private double weigh() {
        double sum = 0;
        int party = 0;
        for (ServerPlayer player : live.playersHere()) {
            if (player.isSpectator() || !player.isAlive() || !holds(player.position())) continue;
            party++;
            sum += side(player.position());
        }
        if (party > 0) sum /= party;
        AABB around = new AABB(shape.from.getX(), shape.floor - 4, shape.from.getZ(), shape.to.getX() + 1, shape.floor + 5, shape.to.getZ() + 1);
        for (Mob mob : live.level.getEntitiesOfClass(Mob.class, live.site.world(around), m -> m.isAlive() && m instanceof KcEnemy && !(m instanceof BossEntity))) {
            lift(mob);
            if (!mob.onGround() || !holds(mob.position())) continue;
            sum += side(mob.position()) * ENEMY;
            Slope.slide(mob);
        }
        UUID self = live.bodyId(shape.id);
        double slope = Mth.clamp((Math.abs(tilt) - LOOSE_GRIPS) / (Slope.STEEP - LOOSE_GRIPS), 0, 1) * Math.signum(tilt);
        for (SableBridge.Body body : SableBridge.bodies(live.level)) {
            if (body.id().equals(self) || body.pinned() || !holds(body.position())) continue;
            sum += side(body.position()) * body.mass() * LOOSE;
            double lacks = slope * SLIDES - body.velocity().z;
            // Only ever helped along downhill: what somebody shoves uphill stays theirs.
            if (slope != 0 && lacks * slope > 0 && !GrabController.isHeld(body.id())) {
                SableBridge.addVelocity(live.level, body.id(), new Vec3(0, 0, Mth.clamp(lacks * 0.25, -0.8, 0.8)));
            }
        }
        return sum;
    }

    /** Whoever appears on a deck that isn't level at that moment would be stuck in it. */
    private void lift(Mob mob) {
        if (mob.tickCount > 5) return;
        Vec3 at = place(mob.position()), off = at.subtract(shape.middle());
        if (off.y > -0.05 || off.y < -4 || Math.abs(off.x) > shape.halfLong() || Math.abs(off.z) > shape.halfWide()) return;
        mob.setPos(onDeck(new Vec3(at.x, shape.floor + 0.05, at.z)));
    }

    private double side(Vec3 world) {
        return Mth.clamp((place(world).z - shape.middle().z) / shape.halfWide(), -1, 1);
    }

    // ---- KinematicMover.Path: called before every physics substep -----------------------------------------

    @Override
    public Vec3 offset(double seconds) {
        double dt = Mth.clamp(seconds - before, 0, 0.1);
        before = seconds;
        // Critically damped.
        speed += (DRAW * DRAW * (wanted - tilt) - 2 * DRAW * speed) * dt;
        tilt += speed * dt;
        return Vec3.ZERO;
    }

    @Override
    public double pitch(double seconds) {
        return -Math.toRadians(tilt);
    }

    /** It turns about the middle of its floor, whatever stands on it and however heavy a mast is. */
    @Override
    public @Nullable Vec3 own() {
        UUID id = live.bodyId(shape.id);
        if (id != null && !id.equals(ownOf)) {
            // Just built, so still level: the world's points are the body's.
            own = SableBridge.toBody(live.level, id, live.site.world(shape.middle()));
            ownOf = id;
        }
        return own;
    }

    @Override
    public double topSpeed() {
        return 0.5;
    }

    @Override
    public double topSpin() {
        return 0.8;
    }
}
