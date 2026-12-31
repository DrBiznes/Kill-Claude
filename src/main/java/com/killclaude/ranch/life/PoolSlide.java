package com.killclaude.ranch.life;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.ranch.play.PoolSlideEntity;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** A queue for the slide. Five wait, hop, move up, go down with their arms in the air and join the end again. One tries to push in. */
final class PoolSlide implements Idea {
    @Override
    public String id() {
        return "pool_slide";
    }

    @Override
    public int weight(Meadow meadow) {
        return 5;
    }

    @Override
    public int rest() {
        return 1500;
    }

    @Override
    public Map<Building, Integer> needs() {
        return Map.of(Building.SWIMMING_POOL, 2);
    }

    @Override
    public View view() {
        return new View(HubRanch.MIDDLE.add(-8.6, 3.2, 16), HubRanch.MIDDLE.add(-11.8, 1.9, 11.4));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.size() < 5 || PoolSide.level(meadow) < 2 || !meadow.open("pool.slide")) return null;
        return new Running(meadow, free.subList(0, 5));
    }

    private enum Now { QUEUE, CLIMBING, SEATING, SITTING, SLIDING, FLYING, SWIMMING, LEAVING, DONE }

    private static final class Slider {
        final HomePet pet;
        Now now = Now.QUEUE;
        int since, goes;

        Slider(HomePet pet) {
            this.pet = pet;
        }

        void to(Now next) {
            now = next;
            since = 0;
        }
    }

    private static final class Running extends Activity {
        private static final int GOES = 2, SLIDES = 22, PUSH = 60;

        private final List<Slider> all = new ArrayList<>();
        /** Who waits, the next one first. */
        private final List<Slider> queue = new ArrayList<>();
        private final PoolSide.Drops drops = new PoolSide.Drops(this::prop);
        private final Vec3 foot, top, seat;
        private Slider pusher;
        private int pushed;
        private boolean hasPushed, told;
        private int slid;

        Running(Meadow meadow, List<HomePet> with) {
            super(meadow);
            hold("pool.slide");
            for (HomePet pet : with) {
                join(pet);
                Slider one = new Slider(pet);
                all.add(one);
                queue.add(one);
            }
            List<PlaySpots.Spot> climb = PoolSide.spots(meadow, PlaySpots.Place.CLIMB);
            foot = meadow.world(climb.get(0).feet());
            top = meadow.world(climb.get(1).feet());
            seat = meadow.world(PoolSide.spots(meadow, PlaySpots.Place.SLIDE_TOP).getFirst().feet());
        }

        /** The row of the play spots, and as far again as it needs to be. */
        private Vec3 place(int i) {
            List<PlaySpots.Spot> row = PoolSide.spots(meadow, PlaySpots.Place.QUEUE);
            Vec3 first = row.get(0).feet(), step = row.get(1).feet().subtract(first);
            return meadow.floor(meadow.world(first.add(step.scale(i))));
        }

        @Override
        protected boolean tick() {
            if (!hasPushed && slid >= 2 && queue.size() >= 3 && queue.getLast().pet.there(place(queue.size() - 1), 0.6) && queue.getFirst().pet.there(place(0), 0.6)) {
                hasPushed = true;
                pusher = queue.getLast();
                pushed = age;
            }
            if (pusher != null) push();
            line();
            boolean done = true;
            for (Slider one : all) {
                slide(one);
                done &= one.now == Now.DONE;
            }
            drops.tick();
            return !done && age < 1500;
        }

        private void line() {
            for (int i = 0; i < queue.size(); i++) {
                Slider one = queue.get(i);
                one.since++;
                HomePet pet = one.pet;
                if (one == pusher && age - pushed < PUSH) continue;
                Vec3 spot = place(i);
                if (!pet.gone(spot, HomePet.RUN)) continue;
                pet.turn(foot, 40);
                // Waiting is hard.
                if (random.nextInt(25) == 0) pet.hop(0.28);
            }
            if (queue.isEmpty() || pusher != null) return;
            Slider next = queue.getFirst();
            boolean clear = all.stream().noneMatch(one -> one.now == Now.CLIMBING || one.now == Now.SEATING || one.now == Now.SITTING);
            if (clear && next.pet.there(place(0), 0.6) && !people()) {
                queue.removeFirst();
                next.to(Now.CLIMBING);
            }
        }

        /** Whether somebody is on their way up or down it. They go first. */
        private boolean people() {
            if (YardSpots.people(meadow, foot, 1, 7)) return true;
            return meadow.level.players().stream().anyMatch(player -> player.getVehicle() instanceof PoolSlideEntity);
        }

        /** The last one jumps to the front, is told off, and goes back where it came from. */
        private void push() {
            HomePet pet = pusher.pet;
            int since = age - pushed;
            Vec3 front = place(0), beside = meadow.floor(front.add(-0.2, 0, -1));
            HomePet first = queue.getFirst().pet;
            if (since == 1) pet.leap(meadow.floor(front.add(-1, 0, 0)), 1.1, 16, null);
            if (since > 18 && since < 40 && !pet.leaping()) pet.turn(beside, 30);
            if (since == 22) {
                first.turn(pet.position(), 180);
                first.act("point");
                first.say("life.queue");
            }
            if (since == 42) pet.act("shrug");
            if (since >= PUSH) pusher = null;
        }

        private void slide(Slider one) {
            HomePet pet = one.pet;
            if (one.now != Now.QUEUE) one.since++;
            switch (one.now) {
                case CLIMBING -> {
                    if (one.since == 1) pet.loop("");
                    if (!pet.propped() && !pet.gone(meadow.floor(foot), HomePet.RUN)) {
                        one.since = 0;
                        return;
                    }
                    pet.loop("climb");
                    double y = Math.min(top.y, foot.y + one.since * 0.24);
                    pet.hold(new Vec3(foot.x, y, foot.z), 90);
                    if (y >= top.y) one.to(Now.SEATING);
                }
                case SEATING -> {
                    pet.loop("");
                    double t = Math.min(1, one.since / 10.0);
                    pet.hold(top.lerp(seat, t).add(0, Math.sin(t * Math.PI) * 0.4, 0), 180);
                    if (t >= 1) one.to(Now.SITTING);
                }
                case SITTING -> {
                    pet.loop("sit");
                    pet.hold(seat, 180);
                    if (one.since > 10) one.to(Now.SLIDING);
                }
                case SLIDING -> {
                    pet.loop("cheer");
                    double t = Math.min(1, one.since / (double) SLIDES), share = t * t * 0.7 + t * 0.3;
                    Vec3 at = meadow.world(PlaySpots.slide(share)), ahead = meadow.world(PlaySpots.slide(Math.min(1, share + 0.05)));
                    float yaw = ahead.distanceToSqr(at) < 0.001 ? -90 : (float) Math.toDegrees(Math.atan2(-(ahead.x - at.x), ahead.z - at.z));
                    pet.hold(at, yaw);
                    meadow.level.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, at.x, at.y + 0.1, at.z, 6, 0.2, 0.05, 0.2, 0);
                    if (one.since == 4) meadow.level.playSound(null, at.x, at.y, at.z, SoundEvents.ALLAY_AMBIENT_WITH_ITEM, SoundSource.NEUTRAL, 0.4f, 1.8f);
                    if (t < 1) return;
                    slid++;
                    one.goes++;
                    one.to(Now.FLYING);
                    Vec3 in = water();
                    pet.leap(in, 1.4, 14, landed -> {
                        one.to(Now.SWIMMING);
                        landed.hold(in, -90);
                        PoolSide.splash(meadow, in, 4);
                        drops.burst(new Vec3(in.x, PoolSide.surface(meadow), in.z), 7, 0.13, 0.45, PoolSide.surface(meadow), 0.22);
                        if (!told && slid >= 4) {
                            told = true;
                            landed.say("life.slide");
                        }
                    });
                }
                case SWIMMING -> {
                    pet.loop("swim");
                    // Up again, and over to the side.
                    double t = Math.min(1, one.since / 24.0);
                    Vec3 from = water(), to = PoolSide.at(meadow, -7, 0, 5.2);
                    Vec3 at = new Vec3(from.x + (to.x - from.x) * t, from.y + 0.15, from.z + (to.z - from.z) * t);
                    pet.hold(at, (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z)));
                    if (t < 1) return;
                    one.to(Now.LEAVING);
                    pet.loop("");
                    pet.leap(meadow.floor(PoolSide.at(meadow, -4.4, 0, 5.4)), 1.2, 14, out -> {
                        out.act("shake");
                        PoolSide.drip(meadow, out);
                        if (one.goes < GOES) {
                            one.to(Now.QUEUE);
                            queue.add(one);
                        } else one.to(Now.DONE);
                    });
                }
                case FLYING, LEAVING, QUEUE, DONE -> {}
            }
        }

        private Vec3 water() {
            Vec3 at = PoolSide.at(meadow, -8.8, 0, 5.8);
            return new Vec3(at.x, PoolSide.surface(meadow) - 0.45, at.z);
        }

        @Override
        protected boolean without(HomePet gone) {
            all.removeIf(one -> one.pet == gone);
            queue.removeIf(one -> one.pet == gone);
            if (pusher != null && (pusher.pet == gone || queue.isEmpty())) pusher = null;
            return all.size() > 1;
        }

        @Override
        protected void end() {
            all.forEach(one -> PoolSide.dry(meadow, one.pet));
        }
    }
}
