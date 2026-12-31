package com.killclaude.ranch.life;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A chute of boards goes up from the barn floor to the hayloft, and three of them take turns on it: up to the loft, onto the sack, down into the
 * hay. A person climbs the loft's ladder and clicks the sack at the top to go down it too.
 */
final class HaySlide implements Idea {
    static final HaySlide IT = new HaySlide();
    static final String PLACE = "hay_slide";
    /** The lower end, seen from the middle of the meadow: just inside the barn's door, where the belt of the railway isn't. */
    private static final Vec3 STAGE = new Vec3(20.2, 0, 0);
    /** The upper end from there, just over the loft's rail, and the height of the lower one. */
    private static final double LONG = 6.4, HIGH = 7.55, LOW = 0.45;
    /** Ticks of one way down. */
    private static final int TICKS = 26;
    private static final int SLIDERS = 3, ROUNDS = 2;

    private HaySlide() {}

    @Override
    public String id() {
        return "hay_slide";
    }

    @Override
    public int weight(Meadow meadow) {
        return 5;
    }

    @Override
    public int rest() {
        return 2000;
    }

    @Override
    public View view() {
        return Stunt.look(STAGE.add(0.4, 3.6, -6.2), STAGE.add(3.1, 3.4, 0));
    }

    @Override
    public @Nullable Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.size() < SLIDERS || !meadow.open(PLACE)) return null;
        Running made = new Running(meadow, free.subList(0, SLIDERS));
        return made.hold(PLACE) ? made : null;
    }

    private static final class Running extends Stunt {
        /** A person on their way down. */
        private static final class Ride {
            final ServerPlayer who;
            final Toy seat;
            int since;

            Ride(ServerPlayer who, Toy seat) {
                this.who = who;
                this.seat = seat;
            }
        }

        private final HomePet[] pets = new HomePet[SLIDERS];
        private final List<Ride> rides = new ArrayList<>();
        /** Whose turn it is, how many ways down are done, and ticks of this turn. */
        private int turn, done, since;

        Running(Meadow meadow, List<HomePet> with) {
            super(meadow, STAGE);
            for (int i = 0; i < SLIDERS; i++) {
                pets[i] = with.get(i);
                join(pets[i]);
            }
        }

        /** Where one sits this far down: 0 at the top, 1 in the hay. Slow at first, and ever faster. */
        private Vec3 way(double ticks) {
            double u = Math.clamp(ticks / TICKS, 0, 1), k = 0.3 * u + 0.7 * u * u;
            return at(LONG * (1 - k), HIGH + (LOW - HIGH) * k, 0);
        }

        /** On the loft, behind the rail. */
        private Vec3 waits(int place) {
            return at(8.1 + place * 1.15, 6, 0);
        }

        private Vec3 foot(int i) {
            return at(1.2 + i * 1.1, 0, 1.9);
        }

        private Vec3 door() {
            return at(-8, 0, 0);
        }

        @Override
        protected boolean play() {
            ride();
            switch (scene) {
                case 0 -> {
                    boolean all = true;
                    for (int i = 0; i < SLIDERS; i++) all &= place(pets[i], foot(i), door());
                    if (all || t > 360) {
                        build();
                        pets[0].say("life.hay_slide.built");
                        next();
                    }
                }
                case 1 -> {
                    // Up they go, one after the other.
                    for (int i = 0; i < SLIDERS; i++) {
                        if (t == 14 + i * 9) pets[i].leap(waits(i), 1.6, 20, null);
                        if (t > 36 + i * 9) stand(pets[i], waits(i), door());
                        else if (t < 14 + i * 9) stand(pets[i], foot(i), door());
                    }
                    if (t >= 62) next();
                }
                case 2 -> slide();
                default -> {
                    for (int i = 0; i < SLIDERS; i++) if (!pets[i].leaping()) stand(pets[i], foot(i), door());
                    if (t == 20) pets[0].say("life.hay_slide.done");
                    if (t == 30) for (HomePet pet : pets) pet.act("clap");
                    // Nobody is left in the air.
                    return t < 90 || !rides.isEmpty();
                }
            }
            return true;
        }

        /** The boards, their sides, a trestle, the hay at the foot and the sack at the top. */
        private void build() {
            Vec3 up = at(LONG, HIGH, 0), low = at(0, LOW, 0), along = low.subtract(up);
            double length = along.length(), angle = Math.toDegrees(Math.atan2(HIGH - LOW, LONG));
            int boards = 5;
            for (int i = 0; i < boards; i++) {
                Vec3 middle = up.add(along.scale((i + 0.5) / boards)).add(0, -0.1, 0);
                prop(middle).block(i % 2 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.OAK_PLANKS).size(1, 0.12, length / boards + 0.04).turn(90, angle, 0);
            }
            for (int side : new int[] {-1, 1}) prop(up.add(along.scale(0.5)).add(0, 0.06, side * 0.56)).block(Blocks.STRIPPED_DARK_OAK_LOG).size(0.13, 0.26, length).turn(90, angle, 0);
            for (double share : new double[] {0.3, 0.62}) {
                Vec3 on = up.add(along.scale(share));
                double high = on.y - 0.18 - stage.y;
                prop(new Vec3(on.x, stage.y + high / 2, on.z)).block(Blocks.STRIPPED_SPRUCE_LOG).size(0.22, high, 0.22);
            }
            prop(at(-0.55, 0.15, 0)).block(Blocks.HAY_BLOCK).size(1.3, 0.3, 1.5);
            prop(up.add(along.scale(0.04)).add(0, 0.03, 0)).block(Blocks.BROWN_WOOL).size(0.85, 0.14, 0.75).turn(90, angle, 0).onTouch(this::board);
            puff(ParticleTypes.POOF, low, 14, 0.5, 0.02);
            puff(ParticleTypes.POOF, up.add(along.scale(0.5)), 14, 0.8, 0.02);
            sound(SoundEvents.LADDER_PLACE, low, 1, 0.8f);
        }

        private void slide() {
            HomePet now = pets[turn % SLIDERS];
            since++;
            // The others wait, and move up.
            for (int i = 1; i < SLIDERS; i++) {
                HomePet other = pets[(turn + i) % SLIDERS];
                if (!other.leaping()) stand(other, waits(i - 1), door());
            }
            int start = 16;
            if (since == 1) now.leap(way(0), 0.8, 12, null);
            if (since >= 13 && since < start) {
                now.hold(way(0), 90);
                now.loop("sit");
                if (since == 14 && done == 0) now.say("life.hay_slide.first");
            }
            if (since >= start && since <= start + TICKS) {
                now.hold(way(since - start), 90);
                if (since % 5 == 0) sound(SoundEvents.WOOD_STEP, now.position(), 0.5f, 1 + (since - start) * 0.02f);
            }
            if (since == start + TICKS) {
                now.loop("");
                now.act(done % 3 == 2 ? "knocked" : done % 3 == 1 ? "flip" : "up");
                hay(way(TICKS));
            }
            if (since > start + TICKS && since < start + TICKS + 14) stand(now, at(-0.45, 0.3, 0), door());
            if (since == start + TICKS + 14) {
                if (done == 2) now.say("life.hay_slide.hay");
                done++;
                // Up again to the back of the line, or out of the way at the end.
                if (done <= SLIDERS * (ROUNDS - 1)) now.leap(waits(SLIDERS - 1), 2, 22, null);
                else now.leap(foot(turn % SLIDERS), 0.5, 12, null);
                turn++;
                since = 0;
                if (done >= SLIDERS * ROUNDS) next();
            }
        }

        private void hay(Vec3 where) {
            puff(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HAY_BLOCK.defaultBlockState()), where, 18, 0.35, 0.1);
            sound(SoundEvents.GRASS_BREAK, where, 0.9f, 0.9f);
        }

        /** A click on the sack. */
        private void board(ServerPlayer player) {
            // One at a time on the sack.
            if (player.isPassenger() || rides.stream().anyMatch(ride -> ride.who == player || ride.since < 8)) return;
            Toy seat = Toy.make(meadow.level, Toy.Kind.RIDE, seat(0));
            if (!player.startRiding(seat, true)) {
                seat.discard();
                return;
            }
            rides.add(new Ride(player, seat));
            sound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), seat.position(), 0.8f, 1.2f);
        }

        /** A rider sits this much over the seat. */
        private Vec3 seat(double ticks) {
            return way(ticks).add(0, -0.1, 0);
        }

        private void ride() {
            for (int i = rides.size() - 1; i >= 0; i--) {
                Ride ride = rides.get(i);
                ride.since++;
                // Whoever gets off on the way is put down in the hay as well: the floor is far.
                boolean off = ride.who.getVehicle() != ride.seat;
                ride.seat.setPos(seat(ride.since));
                ride.who.resetFallDistance();
                if (off || ride.since >= TICKS) {
                    put(ride);
                    rides.remove(i);
                } else if (ride.since % 5 == 0) sound(SoundEvents.WOOD_STEP, ride.seat.position(), 0.5f, 1 + ride.since * 0.02f);
            }
        }

        private void put(Ride ride) {
            ServerPlayer player = ride.who;
            if (player.getVehicle() == ride.seat) player.stopRiding();
            ride.seat.discard();
            if (player.isRemoved() || player.level() != meadow.level) return;
            Vec3 to = at(-0.5, 0.32, 0);
            player.teleportTo(to.x, to.y, to.z);
            player.resetFallDistance();
            player.connection.resetPosition();
            hay(to);
        }

        @Override
        protected void end() {
            rides.forEach(this::put);
            rides.clear();
        }
    }
}
