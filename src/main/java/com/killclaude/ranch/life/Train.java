package com.killclaude.ranch.life;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.ranch.play.Rail;
import com.killclaude.ranch.play.RailLine;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * A round on the little railway: they wait on the platform, hop on, wave at whoever they pass and hop off again. From level 3 on, one falls off
 * at a tunnel and has to get back on.
 */
final class Train implements Idea {
    private static final int MOST = 5;
    /** Nobody thinks of it who would stand about longer than this, and whoever waits longer jumps on as it comes past. */
    private static final int PATIENCE = 300;
    /** A pet that moves is seen this many ticks behind where the server has it. The cars are drawn from the time itself. */
    private static final int LEAD = 3;
    /** How many blocks of line further on the one who fell off gets back on. */
    private static final double AHEAD = 68;
    /** How long it takes to get on. */
    private static final int HOP = 12;

    @Override
    public String id() {
        return "train";
    }

    @Override
    public int weight(Meadow meadow) {
        RailLine line = RailLine.of(meadow.stands(Building.RAILWAY));
        if (line == null) return 0;
        long time = meadow.level.getGameTime();
        for (int wait = 0; wait <= PATIENCE; wait += 10) if (line.stands(time + wait)) return 5;
        return 0;
    }

    @Override
    public int rest() {
        return 1800;
    }

    @Override
    public Map<Building, Integer> needs() {
        return Map.of(Building.RAILWAY, 1);
    }

    @Override
    public View view() {
        return new View(HubRanch.MIDDLE.add(-2.2, 2.6, 17.6), HubRanch.MIDDLE.add(-2.2, 0.8, 20.6));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        int level = meadow.stands(Building.RAILWAY);
        List<Integer> seats = IntStream.range(0, PlaySpots.seats(level)).filter(seat -> !Rail.taken(meadow.level, seat)).boxed().toList();
        int many = Math.min(Math.min(free.size(), MOST), seats.size());
        if (many < 2 || !meadow.open("train")) return null;
        return new Running(meadow, level, free.subList(0, many), seats);
    }

    private enum Now { COMING, PLATFORM, GETTING_ON, ABOARD, GETTING_OFF, FALLING, RUNNING, DONE }

    private static final class Rider {
        final HomePet pet;
        /** Its place in the row, and its seat, which it may have to change. */
        final int place;
        int seat;
        Now now = Now.COMING;
        int since;

        Rider(HomePet pet, int place, int seat) {
            this.pet = pet;
            this.place = place;
            this.seat = seat;
        }

        void to(Now next) {
            now = next;
            since = 0;
        }
    }

    private static final class Running extends Activity {
        private final int level;
        private final RailLine line;
        private final List<Rider> riders = new ArrayList<>();
        /** Since when everybody is on the platform, when they got on, and when the round was over. */
        private int waiting, left, over;
        private boolean departed, fallen;
        /** Where on the line whoever fell off gets back on. */
        private Vec3 pass;
        /** A wave that goes from the front of the train to its end. */
        private int waved = -100;
        private Vec3 waveAt;

        Running(Meadow meadow, int level, List<HomePet> with, List<Integer> seats) {
            super(meadow);
            this.level = level;
            line = RailLine.of(level);
            hold("train");
            for (HomePet pet : with) {
                join(pet);
                riders.add(new Rider(pet, riders.size(), seats.get(riders.size())));
            }
        }

        private long time() {
            return meadow.level.getGameTime() + LEAD;
        }

        private Vec3 platform(int i) {
            return meadow.world(PlaySpots.of(Building.RAILWAY, level, PlaySpots.Place.PLATFORM).get(i).feet());
        }

        private Vec3 seat(Rider one, int ahead) {
            return meadow.world(PlaySpots.seat(level, one.seat, time() + ahead).feet());
        }

        private float carYaw(Rider one) {
            return PlaySpots.seat(level, one.seat, time()).yaw();
        }

        @Override
        protected boolean tick() {
            boolean all = riders.stream().allMatch(one -> one.now != Now.COMING);
            if (all && waiting == 0) {
                waiting = age;
                riders.getFirst().pet.say("life.platform");
            }
            if (left == 0 && waiting > 0 && board()) left = age;
            if (left > 0 && !line.stands(time())) departed = true;
            // A round, or most of one for whoever jumped on as it was under way.
            if (departed && over == 0 && line.stands(time()) && age - left > line.round() / 2) {
                over = age;
                riders.getFirst().pet.say("life.arrive");
            }
            if (departed && over == 0) {
                waves();
                if (level >= 3) tumble();
            }
            boolean done = true;
            for (Rider one : riders) {
                ride(one);
                done &= one.now == Now.DONE;
            }
            return !done && age < 2200;
        }

        /** Whether they get on now: while it stands and there is time for all of them, or, when they have waited too long, as it comes. */
        private boolean board() {
            boolean stands = line.stands(time()) && line.stands(time() + HOP + riders.size() * 4);
            boolean daring = age - waiting > PATIENCE;
            if (!stands && !daring) return false;
            if (daring) riders.getFirst().pet.say("life.daring");
            for (Rider one : riders) one.to(Now.GETTING_ON);
            return true;
        }

        private void ride(Rider one) {
            HomePet pet = one.pet;
            one.since++;
            if ((one.now == Now.ABOARD || one.now == Now.PLATFORM) && (age + one.place) % 5 == 0 && Rail.taken(meadow.level, one.seat)) makeRoom(one);
            switch (one.now) {
                case COMING -> {
                    Vec3 spot = platform(one.place), ground = meadow.floor(new Vec3(spot.x, meadow.world(HubRanch.MIDDLE).y, spot.z - 0.9));
                    if (pet.leaping()) return;
                    if (pet.propped()) one.to(Now.PLATFORM);
                    else if (pet.gone(ground, HomePet.RUN)) pet.leap(spot, 0.6, 8, up -> {
                        up.hold(spot, 0);
                        one.to(Now.PLATFORM);
                    });
                }
                case PLATFORM -> {
                    // Looking down the line for it.
                    pet.loop("");
                    double hop = random.nextInt(40) == 0 ? 0.15 : 0;
                    pet.hold(platform(one.place).add(0, hop, 0), one.since / 40 % 2 == 0 ? 0 : -70);
                }
                case GETTING_ON -> {
                    if (one.since == 1 + one.place * 4) {
                        pet.leap(seat(one, HOP), 1.1, HOP, on -> {
                            one.to(Now.ABOARD);
                            on.hold(seat(one, 0), carYaw(one));
                            meadow.level.playSound(null, on.getX(), on.getY(), on.getZ(), SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 0.4f, 1.4f);
                        });
                    }
                }
                case ABOARD -> {
                    pet.loop(one.seat == 0 ? "steer" : "sit");
                    float yaw = carYaw(one);
                    int turn = age - waved - one.place * 6;
                    if (waveAt != null && turn >= 0 && turn < 24) {
                        if (turn == 0) pet.act("wave");
                        // As far round to them as one can in a seat.
                        float to = (float) Math.toDegrees(Math.atan2(-(waveAt.x - pet.getX()), waveAt.z - pet.getZ()));
                        yaw += Math.clamp(net.minecraft.util.Mth.wrapDegrees(to - yaw), -80, 80);
                    }
                    pet.hold(seat(one, 0), yaw);
                    if (over > 0 && age > over + 6 + one.place * 5) {
                        getOff(one, meadow.floor(new Vec3(platform(one.place).x, meadow.world(HubRanch.MIDDLE).y, platform(one.place).z - 0.9)), "clap");
                    }
                }
                case FALLING -> {
                    if (pet.leaping()) return;
                    if (one.since == 4) pet.say("life.fell");
                    if (one.since > 30) one.to(Now.RUNNING);
                }
                case RUNNING -> {
                    // The others are back already: it was a good walk.
                    if (over > 0) {
                        pet.stop();
                        pet.act("shrug");
                        one.to(Now.DONE);
                    } else catchUp(one);
                }
                case GETTING_OFF, DONE -> {}
            }
        }

        private void getOff(Rider one, Vec3 to, String then) {
            one.to(Now.GETTING_OFF);
            one.pet.loop("");
            one.pet.leap(to, 1.2, 14, off -> {
                one.to(Now.DONE);
                off.facing(0);
                off.act(then);
            });
        }

        /** A person sits there now. It takes another seat, and if there is none it gets off. */
        private void makeRoom(Rider one) {
            for (int seat = PlaySpots.seats(level) - 1; seat >= 0; seat--) {
                int free = seat;
                if (riders.stream().anyMatch(other -> other.seat == free && other.now != Now.DONE && other.now != Now.GETTING_OFF) || Rail.taken(meadow.level, free)) continue;
                one.seat = free;
                return;
            }
            Vec3 here = one.pet.position();
            getOff(one, meadow.floor(one.now == Now.PLATFORM ? new Vec3(here.x, meadow.world(HubRanch.MIDDLE).y, here.z - 0.9) : inward(here, 2.2)), "shrug");
        }

        /** Out of the tunnel without the train. */
        private void tumble() {
            if (fallen) return;
            Rider last = riders.getLast();
            if (last.now != Now.ABOARD || last.seat == 0) return;
            List<PlaySpots.Spot> tunnels = PlaySpots.of(Building.RAILWAY, level, PlaySpots.Place.TUNNEL);
            Vec3 at = seat(last, 0), mouth = null;
            // Every second one is a way out.
            for (int i = 1; i < tunnels.size(); i += 2) {
                Vec3 out = meadow.world(tunnels.get(i).feet());
                if (Math.hypot(at.x - out.x, at.z - out.z) < 0.8) mouth = out;
            }
            if (mouth == null) return;
            pass = passing(mouth);
            fallen = true;
            last.to(Now.FALLING);
            Vec3 beside = meadow.floor(inward(mouth, 2.2));
            last.pet.loop("roll");
            last.pet.leap(beside, 1.4, 16, down -> {
                down.loop("");
                down.act("trip");
                meadow.level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, down.getX(), down.getY() + 0.2, down.getZ(), 10, 0.3, 0.1, 0.3, 0.03);
            });
        }

        /** So far from that point of the line towards the middle of the meadow, on the ground. */
        private Vec3 inward(Vec3 from, double far) {
            Vec3 middle = meadow.world(HubRanch.MIDDLE), way = middle.subtract(from).multiply(1, 0, 1).normalize();
            return new Vec3(from.x + way.x * far, middle.y, from.z + way.z * far);
        }

        /** Across the meadow to the far side, and back on as the train comes by there. */
        private void catchUp(Rider one) {
            HomePet pet = one.pet;
            Vec3 wait = meadow.floor(inward(pass, 1.8));
            if (!pet.gone(wait, HomePet.RUN)) return;
            pet.turn(pass, 30);
            if (random.nextInt(12) == 0) pet.hop(0.3);
            Vec3 then = seat(one, HOP);
            if (Math.hypot(then.x - pass.x, then.z - pass.z) > 1) return;
            one.to(Now.GETTING_ON);
            one.since = one.place * 4 + 1;
            pet.leap(then, 1.6, HOP, on -> {
                one.to(Now.ABOARD);
                on.hold(seat(one, 0), carYaw(one));
                on.say("life.back");
            });
        }

        /** The point of the line so far on from there that there is time to run to it. */
        private Vec3 passing(Vec3 mouth) {
            double from = 0;
            for (double s = 0; s < line.length(); s += 0.5) if (meadow.world(line.at(s)).distanceToSqr(mouth) < meadow.world(line.at(from)).distanceToSqr(mouth)) from = s;
            return meadow.world(line.at(Math.min(from + AHEAD, line.length() - 8)));
        }

        private void waves() {
            if (age - waved < 80 || age % 5 != 0) return;
            Vec3 front = seat(riders.getFirst(), 0), seen = null;
            for (ServerPlayer player : meadow.level.players()) if (!player.isSpectator() && player.position().closerThan(front, 10)) seen = player.position();
            if (seen == null) for (HomePet pet : meadow.pets()) if (pet.doing != this && !pet.nap && pet.position().closerThan(front, 7)) {
                seen = pet.position();
                pet.turn(front, 180);
                pet.act("wave");
                break;
            }
            // Nobody there: at the meadow, on principle.
            if (seen == null && age - waved < 160) return;
            waveAt = seen != null ? seen : meadow.world(HubRanch.MIDDLE);
            waved = age;
        }

        @Override
        protected boolean without(HomePet gone) {
            riders.removeIf(one -> one.pet == gone);
            return !riders.isEmpty();
        }

        @Override
        protected void end() {
            for (Rider one : riders) if (one.pet.propped() || one.pet.leaping()) one.pet.pop(meadow.floor(meadow.spot(null)));
        }
    }
}
