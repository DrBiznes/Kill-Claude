package com.killclaude.ranch.life;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.world.phys.Vec3;

/**
 * Three go up the diving tower, two look on. The first dives neatly, the second is a cannonball that wets everybody, and the third goes all the
 * way up and thinks about it.
 */
final class Cannonball implements Idea {
    @Override
    public String id() {
        return "cannonball";
    }

    @Override
    public int weight(Meadow meadow) {
        return 5;
    }

    @Override
    public int rest() {
        return 1400;
    }

    @Override
    public Map<Building, Integer> needs() {
        return Map.of(Building.SWIMMING_POOL, 3);
    }

    @Override
    public View view() {
        return new View(HubRanch.MIDDLE.add(-7, 4.4, 2.8), HubRanch.MIDDLE.add(-9.2, 3.6, 8.6));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.size() < 5 || PoolSide.level(meadow) < 3 || !meadow.open("pool.boards")) return null;
        // Not while a person stands up there and thinks about it.
        for (PlaySpots.Spot edge : PoolSide.spots(meadow, PlaySpots.Place.EDGE)) if (YardSpots.people(meadow, meadow.world(edge.feet()), 3, 4)) return null;
        return new Running(meadow, free.subList(0, 5));
    }

    /** What a jumper is at. */
    private enum Now { WAITING, COMING, CLIMBING, ALONG, EDGE, FALLING, SWIMMING, OUT, DRYING, BACK, DOWN, DONE }

    private static final class Jumper {
        final HomePet pet;
        final int turn;
        Now now = Now.WAITING;
        int since;

        Jumper(HomePet pet, int turn) {
            this.pet = pet;
            this.turn = turn;
        }

        void to(Now next) {
            now = next;
            since = 0;
        }
    }

    private static final class Running extends Activity {
        private static final double UP = 0.2;
        /** Where each of the three comes into the water. */
        private static final double[][] LANDS = {{-9.5, 7.8}, {-9.3, 7.2}, {-8, 7.4}};

        private final List<Jumper> jumpers = new ArrayList<>();
        private final List<HomePet> watchers = new ArrayList<>();
        private final PoolSide.Drops drops = new PoolSide.Drops(this::prop);
        /** Whether the third one slips, instead of going back. */
        private final boolean slips;
        private final Vec3 foot, low, high;
        private int wave = -1;

        Running(Meadow meadow, List<HomePet> with) {
            super(meadow);
            hold("pool.boards");
            with.forEach(this::join);
            for (int i = 0; i < 3; i++) jumpers.add(new Jumper(with.get(i), i));
            watchers.add(with.get(3));
            watchers.add(with.get(4));
            slips = random.nextBoolean();
            List<PlaySpots.Spot> climb = PoolSide.spots(meadow, PlaySpots.Place.CLIMB), edge = PoolSide.spots(meadow, PlaySpots.Place.EDGE);
            foot = meadow.world(climb.get(2).feet());
            low = meadow.world(edge.get(0).feet());
            high = meadow.world(edge.get(1).feet());
        }

        @Override
        protected boolean tick() {
            boolean done = true;
            for (Jumper one : jumpers) {
                jump(one);
                done &= one.now == Now.DONE;
            }
            watch();
            drops.tick();
            return !done && age < 1300;
        }

        private Vec3 edge(Jumper one) {
            return one.turn == 2 ? high : low;
        }

        /** The top of the ladder at the height of that one's board. */
        private Vec3 top(Jumper one) {
            return new Vec3(foot.x, edge(one).y, foot.z);
        }

        private Vec3 ground(Jumper one) {
            return meadow.floor(foot.add((one.turn - 1) * 0.9, 0, 1.3));
        }

        private void jump(Jumper one) {
            HomePet pet = one.pet;
            one.since++;
            switch (one.now) {
                case WAITING -> {
                    // All walk over at once, and the ladder is one behind the other.
                    boolean next = one.turn == 0 || jumpers.stream().anyMatch(other -> other.turn == one.turn - 1 && other.now.ordinal() >= Now.ALONG.ordinal());
                    if (pet.gone(ground(one), HomePet.RUN)) {
                        pet.turn(foot, 30);
                        if (next) one.to(Now.COMING);
                    }
                }
                case COMING -> {
                    if (pet.gone(meadow.floor(foot), HomePet.RUN)) one.to(Now.CLIMBING);
                }
                case CLIMBING -> {
                    pet.loop("climb");
                    double y = foot.y + one.since * UP;
                    pet.hold(new Vec3(foot.x, Math.min(y, edge(one).y), foot.z), 90);
                    if (y >= edge(one).y) one.to(Now.ALONG);
                }
                case ALONG -> {
                    pet.loop("");
                    if (hops(pet, top(one), edge(one), one.since, 24)) one.to(Now.EDGE);
                }
                case EDGE -> stand(one);
                case FALLING -> {
                    if (!pet.leaping()) pet.hold(pet.position(), 180);
                }
                case SWIMMING -> {
                    pet.loop("swim");
                    Vec3 in = water(one);
                    pet.hold(in.add(0, 0.16 + Math.sin(one.since * 0.3) * 0.06, 0), 180);
                    if (one.since == 12 && one.turn == 0) pet.say("life.dive");
                    if (one.since > 36) {
                        one.to(Now.OUT);
                        pet.loop("");
                        pet.leap(meadow.floor(PoolSide.bank(meadow, in)), 1.3, 16, out -> {
                            one.to(Now.DRYING);
                            out.act("shake");
                        });
                    }
                }
                case DRYING -> {
                    if (one.since % 6 == 1) PoolSide.drip(meadow, pet);
                    if (one.since > 24) one.to(Now.DONE);
                }
                case BACK -> {
                    if (hops(pet, edge(one), top(one), one.since, 30)) one.to(Now.DOWN);
                }
                case DOWN -> {
                    pet.loop("climb");
                    double y = top(one).y - one.since * UP;
                    pet.hold(new Vec3(foot.x, Math.max(y, foot.y), foot.z), 90);
                    if (y <= foot.y) {
                        pet.down();
                        pet.loop("");
                        pet.facing(180);
                        pet.act("shrug");
                        one.to(Now.DONE);
                    }
                }
                case OUT, DONE -> {}
            }
        }

        /** In little hops from one end of a board to the other. @return true when there */
        private static boolean hops(HomePet pet, Vec3 from, Vec3 to, int since, int ticks) {
            double t = Math.min(1, since / (double) ticks);
            pet.hold(from.lerp(to, t).add(0, Math.abs(Math.sin(t * Math.PI * 4)) * 0.2, 0), (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z)));
            return t >= 1;
        }

        private Vec3 water(Jumper one) {
            Vec3 at = PoolSide.at(meadow, LANDS[one.turn][0], 0, LANDS[one.turn][1]);
            return new Vec3(at.x, PoolSide.surface(meadow) - 0.45, at.z);
        }

        private void stand(Jumper one) {
            HomePet pet = one.pet;
            // The last one leans out to look down, and back again.
            double peek = one.turn == 2 && one.since > 10 && one.since < 80 ? Math.max(0, Math.sin((one.since - 10) * 0.18)) * 0.35 : 0;
            pet.hold(edge(one).add(0, 0, -peek), 180);
            switch (one.turn) {
                case 0 -> {
                    if (one.since == 16) off(one, "flip", "", 1.2, 24);
                }
                case 1 -> {
                    if (one.since == 6) pet.say("life.cannon");
                    if (one.since == 24) off(one, "", "roll", 1.8, 28);
                }
                default -> {
                    if (one.since == 20) pet.say("life.high");
                    if (one.since < 100) return;
                    if (slips) {
                        pet.say("life.slip");
                        off(one, "trip", "flail", 0.4, 34);
                    } else {
                        pet.say("life.climbdown");
                        one.to(Now.BACK);
                    }
                }
            }
        }

        private void off(Jumper one, String once, String loop, double high, int ticks) {
            HomePet pet = one.pet;
            one.to(Now.FALLING);
            if (!once.isEmpty()) pet.act(once);
            pet.loop(loop);
            YardSpots.pushed(meadow, edge(one), 0.8);
            Vec3 in = water(one);
            pet.leap(in, high, ticks, down -> {
                one.to(Now.SWIMMING);
                down.hold(in, 180);
                boolean big = one.turn > 0;
                PoolSide.splash(meadow, in, big ? 5 : 2);
                drops.burst(new Vec3(in.x, PoolSide.surface(meadow), in.z), big ? 14 : 6, big ? 0.22 : 0.08, big ? 0.75 : 0.3, PoolSide.surface(meadow), big ? 0.35 : 0.18);
                if (big) wave = age;
            });
        }

        private void watch() {
            List<PlaySpots.Spot> spots = PoolSide.spots(meadow, PlaySpots.Place.WATCH);
            for (int i = 0; i < watchers.size(); i++) {
                HomePet pet = watchers.get(i);
                Vec3 spot = meadow.floor(meadow.world(spots.get(1 + i * 2).feet())), back = meadow.floor(spot.add(0, 0, -1.1));
                int since = wave < 0 ? -1 : age - wave;
                if (since < 0 || since >= 60) {
                    if (!pet.leaping() && pet.gone(spot, HomePet.RUN)) pet.turn(low, 30);
                } else if (since == 6) {
                    pet.leap(back, 0.8, 10, landed -> landed.act("shake"));
                    meadow.level.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, spot.x, spot.y + 1, spot.z, 60, 0.6, 0.3, 0.4, 0.2);
                } else if (since > 16 && since < 40) {
                    if (since % 6 == 0) PoolSide.drip(meadow, pet);
                } else if (since == 44) pet.act("laugh");
            }
            // The neat one is clapped for.
            Jumper first = jumpers.isEmpty() ? null : jumpers.getFirst();
            if (first != null && first.turn == 0 && first.now == Now.SWIMMING && first.since == 8) watchers.forEach(pet -> pet.act("clap"));
        }

        @Override
        protected boolean without(HomePet gone) {
            watchers.remove(gone);
            for (int i = 0; i < jumpers.size(); i++) {
                if (jumpers.get(i).pet != gone) continue;
                // Whoever waited for this one goes now.
                int turn = jumpers.get(i).turn;
                jumpers.remove(i);
                jumpers.stream().filter(other -> other.turn == turn + 1 && other.now == Now.WAITING).forEach(other -> other.to(Now.COMING));
                break;
            }
            return !jumpers.isEmpty();
        }

        @Override
        protected void end() {
            jumpers.forEach(one -> PoolSide.dry(meadow, one.pet));
            watchers.forEach(pet -> PoolSide.dry(meadow, pet));
        }
    }
}
