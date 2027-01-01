package com.killclaude.combat.melee.kit;

import com.killclaude.combat.melee.Hit;
import com.killclaude.combat.melee.kit.MeleeFxPayload.Shape;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.net.KcNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The effects of the melee weapons, sent from the server and drawn by {@code kit/client/MeleeFxClient}: hard pixels and blocky shapes in
 * three flat colours, fading in steps, about 16 pixels to a block (docs/MAGIC.md §4). They only show: whoever calls decides who is hurt.
 * {@code ticks} is how long one lasts. Never draw one on the floor in the shape of an enemy's warning (COMBAT §1): no plain filled circle
 * or outline that sits and fills up.
 */
public final class Fx {
    private Fx() {}

    /** How far off they are still seen. */
    private static final double SEEN = 96;

    /** Set while {@link RareFx} sends: the drawing is marked as its own. */
    static boolean rare;

    private static void send(ServerLevel level, MeleeFxPayload payload) {
        if (rare) payload = payload.rare();
        for (ServerPlayer viewer : level.players()) {
            // A test's player has nobody at the other end.
            if (viewer.position().distanceToSqr(payload.a()) < SEEN * SEEN && viewer.connection != null && viewer.connection.hasChannel(MeleeFxPayload.TYPE)) {
                KcNetwork.sendToPlayer(viewer, payload);
            }
        }
    }

    private static void send(ServerLevel level, Shape shape, Palette c, int owner, Vec3 a, Vec3 b, double size, int ticks, int variant, String art) {
        send(level, new MeleeFxPayload(shape, c, owner, a, b, (float) size, Math.max(1, ticks), variant, UncommonFx.tag(art)));
    }

    // --- swings ---------------------------------------------------------------------------------

    /** Which way a slash goes. ROUND is all the way round, RISE from below, DOWN from above. */
    public enum Way { FROM_RIGHT, FROM_LEFT, BOTH, DOWN, RISE, ROUND }

    public static Way way(Hit.Way way) {
        return switch (way) {
            case FROM_RIGHT -> Way.FROM_RIGHT;
            case FROM_LEFT -> Way.FROM_LEFT;
            case BOTH -> Way.BOTH;
            case DOWN -> Way.DOWN;
        };
    }

    /**
     * The blocky crescent of a swing, out to {@code reach} blocks round the player, along where they look.
     *
     * @param arc   degrees from one end to the other
     * @param heavy wider, with chips flung off its edge
     */
    public static void slash(ServerPlayer player, Palette c, double reach, double arc, Way way, boolean heavy) {
        double height = player.getBbHeight() * 0.55 - Mth.clamp(player.getXRot() / 90.0, -1.0, 1.0) * 0.8;
        slash(player.serverLevel(), c, player.getId(), player.position().add(0, height, 0), KitTargeting.horizontalLook(player), reach, arc, way, heavy, 8);
    }

    /** The same from anywhere, for a phantom blade or a second sweep of the same place. {@code owner} is an entity id or -1. */
    public static void slash(ServerLevel level, Palette c, int owner, Vec3 middle, Vec3 ahead, double reach, double arc, Way way, boolean heavy, int ticks) {
        send(level, Shape.SLASH, c, owner, middle, ahead, reach, ticks, way.ordinal() | (heavy ? 8 : 0) | (int) Math.round(arc) << 4, "");
    }

    // --- the plain swings of Common weapons ------------------------------------------------------

    /**
     * A Common weapon's swing, in the manner of the game's own sweep attack ({@link Swipe}). An arc goes out to {@code reach} round the
     * player, a thrust runs where they look.
     */
    public static void swipe(ServerPlayer player, Swipe swipe, double reach, Way way, boolean heavy) {
        if (swipe.thrust() && way != Way.RISE) {
            swipe(player.serverLevel(), swipe, player.getId(), player.getEyePosition().add(0, -0.45, 0), player.getLookAngle(), reach, way, heavy);
            return;
        }
        double height = player.getBbHeight() * 0.55 - Mth.clamp(player.getXRot() / 90.0, -1.0, 1.0) * 0.8;
        swipe(player.serverLevel(), swipe.thrust() ? Swipe.SWORD : swipe, player.getId(), player.position().add(0, height, 0),
                KitTargeting.horizontalLook(player), reach, way, heavy);
    }

    /** The same from anywhere. {@code owner} is an entity id it goes along with, or -1 to stay where it was made. */
    public static void swipe(ServerLevel level, Swipe swipe, int owner, Vec3 middle, Vec3 ahead, double reach, Way way, boolean heavy) {
        send(level, Shape.SWIPE, Palette.STEEL, owner, middle, ahead, reach, heavy ? 8 : 6, way.ordinal() | (heavy ? 8 : 0) | swipe.ordinal() << 4, "");
    }

    /** Chevrons that shoot along a line, for a thrust or a charge. */
    public static void thrust(ServerLevel level, Palette c, Vec3 from, Vec3 to, int ticks) {
        send(level, Shape.THRUST, c, -1, from, to, from.distanceTo(to), ticks, 0, "");
    }

    /** A thrust where the player looks, from a little under the eye. */
    public static void thrust(ServerPlayer player, Palette c, double reach) {
        Vec3 from = player.getEyePosition().add(0, -0.45, 0), look = player.getLookAngle();
        thrust(player.serverLevel(), c, from.add(look.scale(0.9)), from.add(look.scale(reach)), 6);
    }

    // --- shapes -----------------------------------------------------------------------------------

    /** A ring of square blocks that runs out along the floor to {@code radius}. */
    public static void ring(ServerLevel level, Palette c, Vec3 middle, double radius, int ticks) {
        send(level, Shape.RING, c, -1, middle, Vec3.ZERO, radius, ticks, 0, "");
    }

    /** {@code count} little cubes that fly apart from a point and fall. {@code size} is how far they get. */
    public static void burst(ServerLevel level, Palette c, Vec3 at, int count, double size, int ticks) {
        send(level, Shape.BURST, c, -1, at, Vec3.ZERO, size, ticks, count, "");
    }

    /** A column of stacked blocks that shoots up from {@code at}. */
    public static void pillar(ServerLevel level, Palette c, Vec3 at, double halfWidth, double height, int ticks) {
        send(level, Shape.PILLAR, c, -1, at, new Vec3(0, height, 0), halfWidth, ticks, 0, "");
    }

    /** {@code count} stepped spikes that break out of the floor one after the other from {@code from} to {@code to}. */
    public static void spikes(ServerLevel level, Palette c, Vec3 from, Vec3 to, double height, int count, int ticks) {
        send(level, Shape.SPIKES, c, -1, from, to, height, ticks, count, "");
    }

    /** A jagged line of pixels along the floor. */
    public static void crack(ServerLevel level, Palette c, Vec3 from, Vec3 to, int ticks) {
        send(level, Shape.CRACK, c, -1, from, to, 1, ticks, 0, "");
    }

    /** Lightning in whole pixels, as the wands draw it. */
    public static void bolt(ServerLevel level, Palette c, Vec3 from, Vec3 to, double width, int ticks) {
        send(level, Shape.BOLT, c, -1, from, to, width, ticks, 0, "");
    }

    /** A straight beam in three flat bands. */
    public static void beam(ServerLevel level, Palette c, Vec3 from, Vec3 to, double halfWidth, int ticks) {
        send(level, Shape.BEAM, c, -1, from, to, halfWidth, ticks, 0, "");
    }

    /** A chain of square links from one point to another. */
    public static void links(ServerLevel level, Palette c, Vec3 from, Vec3 to, int ticks) {
        send(level, Shape.LINKS, c, -1, from, to, 0.14, ticks, 0, "");
    }

    /** {@code count} cubes that circle somebody at {@code height} above their feet, and go where they go. */
    public static void orbit(Entity round, Palette c, double radius, double height, int count, int ticks) {
        send((ServerLevel) round.level(), Shape.ORBIT, c, round.getId(), round.position(), new Vec3(0, height, 0), radius, ticks, count, "");
    }

    /** The same with a drawing in the place of each cube. */
    public static void orbit(Entity round, Palette c, String art, double radius, double height, int count, int ticks) {
        send((ServerLevel) round.level(), Shape.ORBIT, c, round.getId(), round.position(), new Vec3(0, height, 0), radius, ticks, count, art);
    }

    /** A cube (or a drawing, by name) that flies from one point to another and is there when {@code ticks} are up. */
    public static void fly(ServerLevel level, Palette c, Vec3 from, Vec3 to, double half, int ticks, String art) {
        send(level, Shape.FLY, c, -1, from, to, half, ticks, 0, art);
    }

    /** A drawing that flies as {@link #fly} does, with no tail of cubes behind it: for many small things at once. */
    public static void toss(ServerLevel level, Palette c, Vec3 from, Vec3 to, double half, int ticks, String art) {
        send(level, Shape.FLY, c, -1, from, to, half, ticks, 1, art);
    }

    // --- drawings --------------------------------------------------------------------------------

    /** The name of a drawing of a weapon's {@link MeleeWeapon#art()}, as the effects want it. */
    public static String art(MeleeWeapon weapon, String name) {
        if (!weapon.art().containsKey(name)) throw new IllegalArgumentException(weapon.id() + " has no drawing " + name);
        return weapon.id() + ":" + name;
    }

    /** A drawing lying on the floor, {@code half} from its middle to its side. {@code turn} is in degrees a tick. */
    public static void floorArt(ServerLevel level, Palette c, String art, Vec3 at, double half, int turn, int ticks) {
        send(level, Shape.FLOOR_ART, c, -1, at, Vec3.ZERO, half, ticks, turn, art);
    }

    /** A drawing that faces whoever looks, and drifts up by {@code rise} blocks over its life. */
    public static void sprite(ServerLevel level, Palette c, String art, Vec3 at, double half, double rise, int ticks) {
        send(level, Shape.SPRITE, c, -1, at, new Vec3(0, rise, 0), half, ticks, 0, art);
    }

    /** How a standing drawing comes: there at once, falling from the sky onto its foot, rising out of the floor, or sweeping over. */
    public enum Motion { STAND, FALL, RISE, TOPPLE }

    /**
     * A drawing with thickness that stands upright, its foot at {@code foot}, {@code height} blocks tall, its flat side towards
     * {@code facing}: a phantom sword, a great hand, a banner. TOPPLE falls forward along {@code facing} like a blow from above.
     */
    public static void plane(ServerLevel level, Palette c, String art, Vec3 foot, Vec3 facing, double height, Motion motion, int ticks) {
        send(level, Shape.PLANE, c, -1, foot, facing, height, ticks, motion.ordinal(), art);
    }

    // --- phantom hands -----------------------------------------------------------------------------

    /** Which way the fingers of a phantom hand point: up out of the floor, down onto it, or ahead like a punch. */
    public enum Reach { UP, DOWN, FORWARD }

    /**
     * A great hand of flat blocks ({@code kit/client/PhantomHand}), its wrist going from {@code from} to {@code to} over its life and its
     * fingers from {@code curlFrom} to {@code curlTo} (0 open, 3 a fist).
     *
     * @param facing where the palm faces; for {@link Reach#FORWARD} where the fingers point
     * @param left   a left hand, not a right one
     * @param clip   whatever is below the higher of the two points is not there yet: it rises out of the floor, or sinks into it
     * @param ghost  see-through, for one that crosses the middle of the view
     * @param fade   whether it goes out at its end; leave it false when another takes over where it stops
     */
    public static void hand(ServerLevel level, Palette c, Vec3 from, Vec3 to, double height, Vec3 facing, Reach reach, boolean left,
                            int curlFrom, int curlTo, boolean clip, boolean ghost, boolean fade, int ticks) {
        int yaw = (int) Math.round(Math.toDegrees(Math.atan2(facing.z, facing.x))) % 360;
        if (yaw < 0) yaw += 360;
        int variant = yaw | reach.ordinal() << 9 | (left ? 1 : 0) << 11 | curlFrom << 12 | curlTo << 14 | (clip ? 1 : 0) << 16 | (ghost ? 1 : 0) << 17 | (fade ? 1 : 0) << 18;
        send(level, Shape.HAND, c, -1, from, to, height, ticks, variant, "");
    }

    // --- the whole arena ---------------------------------------------------------------------------

    /** Streaks of pixels that rain from the sky all over a circle. For a Legendary. */
    public static void storm(ServerLevel level, Palette c, Vec3 middle, double radius, int ticks) {
        send(level, Shape.STORM, c, -1, middle, Vec3.ZERO, radius, ticks, 0, "");
    }

    /** The edges of the screen of everybody within {@code radius} take the palette's dark colour, in flat bands. The world changes. */
    public static void gloom(ServerLevel level, Palette c, Vec3 middle, double radius, int ticks) {
        send(level, Shape.GLOOM, c, -1, middle, Vec3.ZERO, radius, ticks, 0, "");
    }

    // --- turning drawings --------------------------------------------------------------------------

    /**
     * A drawing that tumbles round and round on its way from one point to another, leaning back towards where it came from so that
     * the thrower sees its face: a thrown blade. {@code half} is from its middle to its end. It turns by the world's clock, so a flight
     * sent in short pieces does not jerk. It arrives a tick
     * before {@code ticks} are up and stays there: to take a tick on the way, give 2.
     */
    public static void spin(ServerLevel level, Palette c, String art, Vec3 from, Vec3 to, double half, int ticks) {
        send(level, Shape.SPIN, c, -1, from, to, half, ticks, 0, art);
    }

    /**
     * {@code count} upright drawings, {@code tall} blocks each, that circle somebody at {@code radius}, their middles {@code height} above
     * the feet. Their places go by the world's clock: send it again every few ticks and it goes on, stop and it is gone.
     */
    public static void circle(Entity round, Palette c, String art, double radius, double height, double tall, int count, int ticks) {
        send((ServerLevel) round.level(), Shape.CIRCLE, c, round.getId(), round.position(), new Vec3(0, height, 0), radius, ticks,
                count | (int) Math.round(tall * 16) << 8, art);
    }

    // --- whips --------------------------------------------------------------------------------------

    /** What a whip is made of: a jacketed cable with a plug, a cord with a hook, a chain with a lantern, or a chain of daisies with a blade. */
    public enum Lash { CABLE, CORD, LANTERN, DAISY }

    /** How it goes: across from the right or from the left, over the head and down, or straight out. */
    public enum Stroke { FROM_RIGHT, FROM_LEFT, OVERHEAD, STRAIGHT }

    /**
     * A whip of blocks that snaps out of the player's hand, {@code reach} long, and cracks at its tip. {@code toward} is where they look,
     * along the floor, or for STRAIGHT the direction it flies in. {@code arc} is degrees, for the two sweeps.
     */
    public static void lash(ServerPlayer player, Palette c, Lash lash, Stroke stroke, Vec3 toward, double reach, double arc, boolean big, int ticks) {
        double height = player.getBbHeight() * 0.6 - Mth.clamp(player.getXRot() / 90.0, -1.0, 1.0) * 0.8;
        send(player.serverLevel(), Shape.LASH, c, player.getId(), player.position().add(0, height, 0), toward, reach, ticks,
                lash.ordinal() | stroke.ordinal() << 2 | (big ? 16 : 0) | (int) Math.round(arc) << 5, "");
    }

    /**
     * A drawing that faces whoever looks and stays as it is, to be sent again and again for as long as it should be seen.
     * With {@code owner}, an entity, it goes where they go.
     */
    public static void hover(ServerLevel level, Palette c, String art, Vec3 at, double half, int ticks, int owner) {
        send(level, Shape.HOVER, c, owner, at, Vec3.ZERO, half, ticks, 0, art);
    }

    // --- rubble -------------------------------------------------------------------------------------

    /**
     * Chunks of a real block that are flung from {@code from}, tumble, land within {@code reach} and crumble away. No magic: they look
     * like the floor they came out of ({@link #floor}).
     *
     * @param ahead along the floor, the middle of the cone
     * @param arc   degrees of the cone; 360 is all round
     */
    public static void rubble(ServerLevel level, Vec3 from, Vec3 ahead, double reach, double arc, int count, BlockState of, int ticks) {
        send(level, Shape.RUBBLE, Palette.STEEL, -1, from, new Vec3(ahead.x, arc, ahead.z), reach, ticks, Block.getId(of) | count << 20, "");
    }

    /** What the floor under a point is made of; stone where there is none. */
    public static BlockState floor(ServerLevel level, Vec3 at) {
        BlockState state = level.getBlockState(BlockPos.containing(at.x, at.y - 0.3, at.z));
        return state.getRenderShape() == RenderShape.MODEL ? state : Blocks.STONE.defaultBlockState();
    }

    // --- living wood --------------------------------------------------------------------------------

    /**
     * A great tree of blocks ({@code kit/client/TreeFx}), {@code height} blocks tall with boughs out to {@code spread}. It grows by
     * {@code age} and goes as {@code age} nears {@code total}. Send it again every few ticks for as long as it stands, so that it is
     * gone as soon as it is no longer sent.
     */
    public static void tree(ServerLevel level, Palette c, Vec3 foot, double height, double spread, int age, int total, int ticks) {
        send(level, Shape.TREE, c, -1, foot, new Vec3(spread, 0, 0), height, ticks, age | total << 12, "");
    }

    /**
     * A root that crawls along the floor from {@code from} to {@code to} in {@code grow} ticks and breaks out there as sharpened wood,
     * {@code tall} blocks high.
     */
    public static void root(ServerLevel level, Palette c, Vec3 from, Vec3 to, double tall, int grow, int ticks) {
        send(level, Shape.ROOT, c, -1, from, to, tall, ticks, grow, "");
    }

    /** {@code count} leaves that drift down from {@code height} over a circle. It goes by the world's clock: send it again to go on. */
    public static void leaves(ServerLevel level, Palette c, Vec3 middle, double radius, double height, int count, int ticks) {
        send(level, Shape.LEAVES, c, -1, middle, new Vec3(0, height, 0), radius, ticks, count, "");
    }
}
