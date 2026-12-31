package com.killclaude.ranch.life;

import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.toys.Toys;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Three stack four real crates, one of them climbs on top, and then it comes down: the one on top dances, another runs into it, or throws the ball
 * at it. A player who walks into it, hits it or has the ball does it just as well, at any time.
 */
final class CrateTower implements Idea {
    static final String PLACE = "crate_tower";
    private static final int CRATES = 4, STACKERS = 3;
    /** Where it stands, and where the crates lie at first, from there. */
    private static final Vec3 SPOT = HubRanch.MIDDLE.add(8, 0, 1);
    private static final double[][] LIE = {{-4.4, -1.6}, {-3.2, 2.4}, {3.6, -2.6}, {4, 1.4}};

    @Override
    public String id() {
        return "crate_tower";
    }

    @Override
    public int weight(Meadow meadow) {
        return 6;
    }

    @Override
    public int rest() {
        return 2400;
    }

    @Override
    public View view() {
        return new View(SPOT.add(-4.7, 2.6, 3.7), SPOT.add(0, 1.9, 0));
    }

    @Override
    public @Nullable Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.size() < STACKERS || !meadow.open(PLACE)) return null;
        return new Running(meadow, free.subList(0, STACKERS));
    }

    private enum Job { FETCH, LIFT, CARRY, THROW, REST }

    private enum Phase { STACK, CLIMB, STAND, FALL }

    /** What each of them is at. */
    private static final class Worker {
        final HomePet pet;
        Job job = Job.REST;
        int crate = -1, since;
        /** Where its crate was when it threw it. */
        Vec3 from = Vec3.ZERO;

        Worker(HomePet pet) {
            this.pet = pet;
        }

        void turnTo(Job next) {
            job = next;
            since = 0;
        }
    }

    private static final class Running extends Activity {
        private final List<UUID> crates = new ArrayList<>();
        private final List<Worker> workers = new ArrayList<>();
        /** A little askew each, as real ones are. */
        private final Vec3[] slots = new Vec3[CRATES];
        private final double[] yaws = new double[CRATES];
        private Phase phase = Phase.STACK;
        private int since, next, placed, how;
        private boolean hit;

        Running(Meadow meadow, List<HomePet> with) {
            super(meadow);
            hold(PLACE);
            with.forEach(pet -> {
                join(pet);
                workers.add(new Worker(pet));
            });
            for (int i = 0; i < CRATES; i++) {
                slots[i] = meadow.world(SPOT).add((random.nextDouble() - 0.5) * 0.16, i + 0.5, (random.nextDouble() - 0.5) * 0.16);
                yaws[i] = (random.nextDouble() - 0.5) * 0.3;
            }
            how = random.nextInt(3);
        }

        private void turnTo(Phase to) {
            phase = to;
            since = 0;
        }

        private @Nullable Vec3 crate(int i) {
            return i < crates.size() ? SableBridge.position(meadow.level, crates.get(i)) : null;
        }

        /** Towards that point within this tick, or as much of the way as that speed allows, and no lower through its weight. */
        private void bring(int i, Vec3 to, double most) {
            Vec3 way = to.subtract(crate(i)).scale(20 * 0.6);
            if (way.length() > most) way = way.normalize().scale(most);
            SableBridge.steer(meadow.level, crates.get(i), way.add(0, 0.3, 0), 1, true, 0.6);
        }

        @Override
        protected boolean tick() {
            if (crates.isEmpty() && !unload() || age > 2000) return false;
            since++;
            for (int i = 0; i < crates.size(); i++) if (crate(i) == null) return false;
            if (phase != Phase.FALL && placed > 0 && shaken()) fall();
            return switch (phase) {
                case STACK -> {
                    workers.forEach(this::work);
                    if (placed == CRATES) turnTo(Phase.CLIMB);
                    yield since < 1300;
                }
                case CLIMB -> climb();
                case STAND -> stand();
                case FALL -> fallen();
            };
        }

        private boolean unload() {
            for (double[] lie : LIE) {
                Vec3 at = meadow.world(SPOT).add(lie[0], 0.9, lie[1]);
                UUID id = Loose.make(meadow.level, RoomBlocks.PUSH_CRATE.get().defaultBlockState(), at, Toys.CRATE_MASS, Loose.CRATES);
                if (id == null) return false;
                crates.add(id);
                meadow.level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, at.x, at.y, at.z, 8, 0.4, 0.3, 0.4, 0.02);
            }
            meadow.level.playSound(null, workers.getFirst().pet.blockPosition(), SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 0.7f, 0.7f);
            return true;
        }

        private void work(Worker one) {
            HomePet pet = one.pet;
            Vec3 at = one.crate < 0 ? null : crate(one.crate), ground = meadow.world(SPOT);
            one.since++;
            switch (one.job) {
                case REST -> {
                    if (next < CRATES) {
                        one.crate = next++;
                        one.turnTo(Job.FETCH);
                    } else if (pet.gone(aside(workers.indexOf(one)), HomePet.WALK)) pet.turn(ground, 24);
                }
                case FETCH -> {
                    Vec3 to = new Vec3(at.x, ground.y, at.z), way = pet.position().subtract(to).multiply(1, 0, 1);
                    if (pet.from(to) > 1.25 && one.since < 300) {
                        pet.go(to.add((way.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : way.normalize()).scale(1.05)), HomePet.RUN);
                        if (pet.lost()) pet.pop(to.add(1.1, 0, 0));
                        break;
                    }
                    pet.stop();
                    pet.turn(at, 180);
                    pet.act("heave");
                    if (one.crate == 0) pet.say("life.tower.start");
                    one.turnTo(Job.LIFT);
                }
                case LIFT -> {
                    bring(one.crate, over(pet), 4);
                    if (one.since < 14) break;
                    pet.loop("haul");
                    one.turnTo(Job.CARRY);
                }
                case CARRY -> {
                    bring(one.crate, over(pet), 8);
                    // Somebody has kicked it out of its hands.
                    if (at.distanceTo(over(pet)) > 1.6) {
                        pet.loop("");
                        pet.act("shrug");
                        one.turnTo(Job.FETCH);
                        break;
                    }
                    Vec3 way = pet.position().subtract(ground).multiply(1, 0, 1), foot = ground.add(way.normalize().scale(2));
                    boolean turn = placed == one.crate;
                    if (pet.from(ground) > 2.2) {
                        pet.go(foot, HomePet.WALK * 1.15);
                        if (pet.lost()) pet.pop(foot);
                        break;
                    }
                    pet.stop();
                    pet.turn(ground, 30);
                    if (!turn) break;
                    one.from = at;
                    pet.loop("");
                    pet.act("throw");
                    pet.puff(2);
                    one.turnTo(Job.THROW);
                }
                case THROW -> {
                    // In a bow, and straight down on the others at its end.
                    double t = Math.min(1, one.since / 18.0), flat = Mth.clamp(t * 1.35, 0, 1);
                    Vec3 to = slots[one.crate], now = one.from.lerp(to, flat);
                    double top = Math.max(one.from.y, to.y) + 0.9, y = t < 0.5 ? Mth.lerp(Math.sin(t * Math.PI), one.from.y, top) : Mth.lerp(Math.pow((t - 0.5) * 2, 2), top, to.y + 0.03);
                    bring(one.crate, new Vec3(now.x, y, now.z), 14);
                    if (t < 1) break;
                    Loose.put(meadow.level, crates.get(one.crate), to.add(0, 0.02, 0), yaws[one.crate]);
                    meadow.level.playSound(null, to.x, to.y, to.z, SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 0.7f, 0.8f + one.crate * 0.15f);
                    placed++;
                    if (placed == CRATES - 1) pet.say("life.tower.more");
                    one.crate = -1;
                    one.turnTo(Job.REST);
                }
            }
        }

        private static Vec3 over(HomePet pet) {
            return pet.position().add(0, 1.42, 0);
        }

        private Vec3 aside(int i) {
            double a = Math.PI * (0.35 + i * 0.75);
            return meadow.world(SPOT).add(Math.cos(a) * 2.9, 0, Math.sin(a) * 2.9);
        }

        /** One of those that stand is not where it was put. */
        private boolean shaken() {
            for (Worker one : workers) if (one.crate >= 0 && one.crate < placed) return false;
            for (int i = 0; i < placed; i++) if (crate(i).distanceTo(slots[i]) > 0.42) return true;
            return false;
        }

        private HomePet top() {
            return workers.getFirst().pet;
        }

        private HomePet helper() {
            return workers.get(1).pet;
        }

        private Vec3 roof() {
            return crate(CRATES - 1).add(0, 0.5, 0);
        }

        private boolean climb() {
            for (int i = 1; i < workers.size(); i++) workers.get(i).pet.turn(meadow.world(SPOT), 24);
            if (top().leaping()) return true;
            if (!top().gone(aside(0), HomePet.RUN) || since < 25) return since < 300;
            top().leap(roof(), 1.2, 26, one -> {
                one.puff(3);
                one.say("life.tower.up");
                turnTo(Phase.STAND);
            });
            return true;
        }

        private boolean stand() {
            Vec3 ground = meadow.world(SPOT);
            top().hold(roof(), 120);
            top().loop(since < 50 ? "balance" : how == 0 && since > 90 ? "dance" : "cheer");
            workers.get(2).pet.loop(since > 30 && since < 90 ? "cheer" : "");
            if (since < 90) return true;
            if (how == 0) dance();
            else if (how == 1 || !ball(ground)) charge(ground);
            return since < 700;
        }

        /** More and more of it, until nothing holds that. */
        private void dance() {
            int n = since - 90;
            if (n % 12 != 0) return;
            double hard = Toys.CRATE_MASS * (0.8 + n * 0.022), side = n / 12 % 2 == 0 ? 1 : -1;
            for (int i = CRATES - 1; i > 0; i--) Push.at(meadow.level, crates.get(i), crate(i), new Vec3(side * hard, 0, hard * 0.3), null);
            meadow.level.playSound(null, top().blockPosition(), SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, 0.6f, 0.9f);
        }

        private void charge(Vec3 ground) {
            HomePet one = helper();
            Vec3 start = ground.add(-4.6, 0, 2);
            int n = since - 90;
            if (!hit && one.from(start) > 0.6 && n < 200) {
                one.gone(start, HomePet.RUN);
                return;
            }
            if (!hit) {
                hit = true;
                since = 300;
                one.say("life.tower.charge");
            }
            if (since < 325) one.turn(ground, 30);
            else if (one.from(ground) > 1.15 && since < 420) one.go(ground, HomePet.RUN * 1.5);
            else {
                one.stop();
                one.act("trip");
                Vec3 way = ground.subtract(one.position()).multiply(1, 0, 1).normalize();
                for (int i = 0; i < 2; i++) Push.at(meadow.level, crates.get(i), crate(i).add(0, -0.2, 0), way.scale(Toys.CRATE_MASS * (6 - i * 2)), null);
                meadow.level.playSound(null, one.blockPosition(), SoundEvents.WOOD_HIT, SoundSource.NEUTRAL, 1, 0.6f);
                // If that was not enough, once more.
                hit = false;
                since = 91;
            }
        }

        /** Gets the ball and throws it at it. @return false if somebody else has it */
        private boolean ball(Vec3 ground) {
            Ball ball = meadow.ball;
            HomePet one = helper();
            if (!hit) {
                if (ball.busy() || !hold(Fetch.PLACE)) return false;
                hit = true;
            }
            if (ball.holder() == null) {
                Vec3 at = ball.at();
                if (one.gone(new Vec3(at.x, ground.y, at.z), HomePet.RUN)) {
                    ball.give(one);
                    one.loop("haul");
                    since = 200;
                }
                return true;
            }
            if (ball.holder() != one) return false;
            Vec3 way = one.position().subtract(ground).multiply(1, 0, 1), start = ground.add(way.normalize().scale(4.2));
            if (since < 420 && one.from(ground) > 4.4) {
                one.go(start, HomePet.RUN);
                if (one.lost()) one.pop(start);
                since = Math.min(since, 419);
                return true;
            }
            if (since < 420) since = 420;
            one.stop();
            one.turn(ground, 40);
            if (since < 440) return true;
            one.loop("");
            one.act("throw");
            Vec3 from = one.position().add(0, 1.1, 0), aim = slots[2].subtract(from);
            ball.hurl(from, aim.normalize().scale(13).add(0, 1.6, 0));
            release(Fetch.PLACE);
            one.say("life.tower.ball");
            how = 1;
            hit = false;
            since = 91;
            return true;
        }

        private void fall() {
            boolean stood = phase == Phase.STAND;
            turnTo(Phase.FALL);
            Vec3 ground = meadow.world(SPOT);
            for (Worker one : workers) {
                one.pet.loop("");
                if (one.pet == top() && (stood || one.pet.leaping())) {
                    one.pet.loop("flail");
                    one.pet.say("life.tower.top");
                    double a = random.nextDouble() * Math.PI * 2;
                    one.pet.leap(ground.add(Math.cos(a) * 2.6, 0, Math.sin(a) * 2.6), 0.6, 20, pet -> {
                        pet.loop("");
                        pet.puff(6);
                        pet.act("trip");
                    });
                } else {
                    one.pet.stop();
                    one.pet.act("laugh");
                }
            }
            meadow.level.playSound(null, helper().blockPosition(), SoundEvents.WOOD_BREAK, SoundSource.NEUTRAL, 0.8f, 0.6f);
        }

        private boolean fallen() {
            for (Worker one : workers) if (!one.pet.leaping() && since > 10) one.pet.turn(meadow.world(SPOT), 12);
            if (since == 60) helper().say(placed == CRATES ? "life.tower.down" : "life.tower.early");
            if (since == 70) workers.get(2).pet.act("clap");
            return since < 150;
        }

        @Override
        protected void end() {
            // A game of fetch may have it by now.
            if (meadow.ball.holder() instanceof HomePet pet && cast.contains(pet)) meadow.ball.drop();
            for (UUID id : crates) {
                Vec3 at = SableBridge.position(meadow.level, id);
                if (at != null) meadow.level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, at.x, at.y, at.z, 10, 0.4, 0.4, 0.4, 0.02);
                Loose.remove(meadow.level, id);
            }
            crates.clear();
        }
    }
}
