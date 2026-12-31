package com.killclaude.ranch.life;

import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.toys.SwingSeatEntity;
import com.killclaude.physics.toys.Toys;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The swing left of the way in: one of our real ones ({@code physics/toys/Swings}), so people sit on it, pump and let go. One of the pets has a
 * turn, another gives it a push. Its frame is only drawn, so nothing of it can stay in the world.
 */
public final class Swing {
    static final String PLACE = "swing";
    /** Its seat's middle, on the ground, in level coordinates. It swings along z, and it is two blocks to each side. */
    public static final Vec3 SPOT = HubRanch.MIDDLE.add(-15, 0, -9);
    private static final int ROPE = 3;
    /** The upper side of the seat over the ground, and how far beside the middle one sits. */
    private static final double SEAT = 1, SIDE = 0.55;

    private final Meadow meadow;
    private @Nullable UUID body;
    private final List<Prop> frame = new ArrayList<>();
    /** The middle block of the seat, in the body's own grid. */
    private @Nullable BlockPos seat;
    private int askAt;

    Swing(Meadow meadow) {
        this.meadow = meadow;
    }

    static List<AABB> room() {
        return List.of(new AABB(SPOT.x - 2.2, SPOT.y, SPOT.z - 2.6, SPOT.x + 2.2, SPOT.y + 5, SPOT.z + 2.6));
    }

    Vec3 at() {
        return meadow.world(SPOT);
    }

    /** For tests: the body that swings, or null. */
    public @Nullable UUID body() {
        return body;
    }

    void tick() {
        if (frame.isEmpty() || frame.getFirst().isRemoved()) frame();
        if (body == null || !SableBridge.exists(meadow.level, body)) hang();
        if (body == null || meadow.ticks() < askAt || !meadow.open(PLACE)) return;
        // Somebody sits there, and nobody pushes.
        askAt = meadow.ticks() + 40;
        if (people().length() < 2) meadow.start(Ride.IT, meadow.idle(pet -> true));
    }

    private void hang() {
        BlockPos at = BlockPos.containing(at());
        if (!meadow.level.isLoaded(at) || !meadow.level.isLoaded(at.offset(2, 0, 2))) return;
        // The seat stands in the grass for a moment, and the grass comes back.
        List<BlockPos> under = List.of(at.west(), at, at.east());
        List<BlockState> grass = under.stream().map(meadow.level::getBlockState).toList();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-1, 1, 0), at.offset(1, ROPE, 0))) if (!meadow.level.isEmptyBlock(pos)) return;
        body = Toys.swing(meadow.level, at, Direction.Axis.Z, ROPE, Loose.SWING);
        for (int i = 0; i < 3; i++) meadow.level.setBlock(under.get(i), grass.get(i), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (body == null) return;
        SableBridge.harmless(body, true);
        AABB own = SableBridge.blocks(meadow.level, body);
        seat = own == null ? null : BlockPos.containing(own.minX + 1, own.minY, own.minZ);
    }

    private void frame() {
        remove(frame);
        BlockState post = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        double top = ROPE + 1.17;
        for (int side : new int[] {-1, 1}) {
            // Two legs that lean on each other, in two pieces each, so that the wood is not drawn out so much.
            for (int leg : new int[] {-1, 1}) for (int half = 0; half < 2; half++) {
                double up = top * (0.25 + half * 0.5);
                piece(at().add(side * 2, up, leg * (1 - up / top) * 1.1), post, 0.28, top / 2 + 0.08, 0.28).turn(0, leg * Math.toDegrees(Math.atan2(1.1, top)), 0);
            }
            piece(at().add(side * 2, 1.2, 0), post.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z), 0.2, 0.2, 1.7);
        }
        for (int half : new int[] {-1, 1}) piece(at().add(half * 1.2, top, 0), post.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), 2.4, 0.34, 0.34);
        for (int side : new int[] {-1, 1}) piece(at().add(side * 2.42, top, 0), Blocks.ORANGE_WOOL.defaultBlockState(), 0.1, 0.42, 0.42);
    }

    private Prop piece(Vec3 middle, BlockState block, double x, double y, double z) {
        Prop prop = Prop.make(meadow, middle).block(block).size(x, y, z);
        frame.add(prop);
        meadow.level.addFreshEntity(prop);
        return prop;
    }

    private static void remove(List<Prop> props) {
        props.forEach(Prop::discard);
        props.clear();
    }

    void remove() {
        remove(frame);
        Loose.remove(meadow.level, body);
        body = null;
        seat = null;
    }

    /** That side of the seat in the world: 0 is the left one (low x). */
    private @Nullable Vec3 seat(int i) {
        return body == null || seat == null ? null : SableBridge.onBody(meadow.level, body, Vec3.atBottomCenterOf(seat).add(i == 0 ? -SIDE : SIDE, 1, 0), 1);
    }

    /** The sides where a player sits: "", "0", "1" or "01". */
    String people() {
        StringBuilder out = new StringBuilder();
        if (seat != null) for (ServerPlayer player : meadow.level.players()) {
            if (player.getVehicle() instanceof SwingSeatEntity on && on.position().closerThan(Vec3.atCenterOf(seat), 4)) out.append(on.getX() < seat.getX() + 0.5 ? 0 : 1);
        }
        return out.toString();
    }

    /** One swings, one pushes, and then they change. */
    static final class Ride implements Idea {
        static final Ride IT = new Ride();
        private static final int TURN = 230, TURNS = 3;

        private Ride() {}

        @Override
        public String id() {
            return "swing";
        }

        @Override
        public int rest() {
            return 500;
        }

        @Override
        public View view() {
            return new View(SPOT.add(-3.9, 2.3, 4.2), SPOT.add(0.3, 1.5, 0));
        }

        @Override
        public @Nullable Activity begin(Meadow meadow, List<HomePet> free) {
            if (free.size() < 2 || meadow.swing.body == null || !meadow.open(PLACE)) return null;
            return new Running(meadow, free.get(0), free.get(1));
        }
    }

    private static final class Running extends Activity {
        private final Swing swing;
        private @Nullable HomePet rider, pusher;
        private @Nullable Toy on;
        private int turn, turns, pushedAt, side;
        private double was;
        private boolean off;

        Running(Meadow meadow, HomePet a, HomePet b) {
            super(meadow);
            hold(PLACE);
            join(a);
            join(b);
            swing = meadow.swing;
            rider = a;
            pusher = b;
        }

        /** Behind it, out of the way of the seat. */
        private Vec3 behind() {
            return swing.at().add(side == 0 ? -SIDE : SIDE, 0, -2.5);
        }

        @Override
        protected boolean tick() {
            if (swing.body == null || age > 1800) return false;
            String people = swing.people();
            Vec3 at = swing.seat(side), fast = at == null ? null : SableBridge.velocityAt(meadow.level, swing.body, at);
            if (at == null || fast == null) return false;
            if (rider != null && !off) ride(people, at, fast);
            if (pusher != null && pusher.gone(behind(), HomePet.RUN)) {
                pusher.turn(swing.at(), 30);
                boolean sits = on != null || !people.isEmpty();
                push(sits, at, fast);
            }
            was = fast.z;
            // It only pushed people, and they have gone or had enough.
            if (rider == null && turn > (people.isEmpty() ? 60 : Ride.TURN * 2)) return false;
            turn++;
            return turns < Ride.TURNS;
        }

        private void ride(String people, Vec3 at, Vec3 fast) {
            if (on == null) {
                if (people.length() == 2) {
                    // No room. It looks on.
                    rider.say("life.swing.full");
                    HomePet one = rider;
                    rider = null;
                    leave(one);
                    return;
                }
                if (people.contains("" + side)) side = 1 - side;
                if (rider.leaping()) return;
                if (!rider.gone(swing.at().add(side == 0 ? -SIDE : SIDE, 0, 1.6), HomePet.RUN)) return;
                rider.leap(at, 0.6, 9, one -> {
                    on = Toy.make(meadow.level, Toy.Kind.SEAT, at);
                    on.on(swing.seat, side == 0 ? -SIDE : SIDE);
                    one.sit(on, 0);
                    one.facing(0);
                    one.loop("sit");
                    turn = 0;
                });
                return;
            }
            rider.facing(0);
            // A person got on just there.
            if (people.contains("" + side)) {
                if (people.length() == 2) turn = Ride.TURN + 40;
                else {
                    side = 1 - side;
                    on.on(swing.seat, side == 0 ? -SIDE : SIDE);
                }
            }
            if (turn == Ride.TURN / 2) {
                rider.loop("cheer");
                rider.say("life.swing.high");
            }
            // It lets go at the front, where it is highest, or as soon as it can if it has to.
            boolean front = was > 0.2 && fast.z < 1.2 && at.z > swing.at().z + 0.6;
            if (turn < Ride.TURN || !front && turn < Ride.TURN + 60) return;
            off = true;
            on.discard();
            on = null;
            rider.loop("roll");
            rider.leap(swing.at().add(side == 0 ? -SIDE : SIDE, 0, 4.4), 1.8, 24, one -> {
                one.loop("");
                one.puff(5);
                one.act(random.nextInt(3) == 0 ? "trip" : "bow");
                HomePet next = pusher;
                pusher = rider;
                rider = next;
                off = false;
                turn = 0;
                turns++;
                if (turns < Ride.TURNS && rider != null) rider.say("life.swing.turn");
            });
        }

        /** Each time it comes back to whoever stands behind it. */
        private void push(boolean sits, Vec3 at, Vec3 fast) {
            boolean back = was < 0 && fast.z >= 0 || Math.abs(fast.z) < 0.15 && Math.abs(at.z - swing.at().z) < 0.3;
            if (!sits || off || !back || age - pushedAt < 20 || SableBridge.tilt(meadow.level, swing.body) > 0.72) return;
            pushedAt = age;
            pusher.act("heave");
            Push.at(meadow.level, swing.body, at, new Vec3(0, 0, Toys.SWING_MASS * 1.5), null);
            meadow.level.playSound(null, at.x, at.y, at.z, SoundEvents.CHAIN_STEP, SoundSource.NEUTRAL, 0.5f, 0.7f);
        }

        @Override
        protected void end() {
            if (on != null) on.discard();
        }

        @Override
        protected boolean without(HomePet gone) {
            return false;
        }
    }
}
