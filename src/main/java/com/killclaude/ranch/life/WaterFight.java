package com.killclaude.ranch.life;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Four in the water splash each other by turns, quicker and quicker, then all at once, and then everybody laughs. */
final class WaterFight implements Idea {
    @Override
    public String id() {
        return "water_fight";
    }

    @Override
    public int weight(Meadow meadow) {
        return 6;
    }

    @Override
    public int rest() {
        return 1200;
    }

    @Override
    public Map<Building, Integer> needs() {
        return Map.of(Building.SWIMMING_POOL, 2);
    }

    @Override
    public View view() {
        return new View(HubRanch.MIDDLE.add(-8.4, 2.7, 3.7), HubRanch.MIDDLE.add(-9.3, -0.2, 8));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        List<PlaySpots.Spot> spots = PoolSide.floats(meadow);
        if (free.size() < 4 || spots.size() < 4 || !meadow.open(PoolSide.FLOATS)) return null;
        return new Running(meadow, free.subList(0, 4), spots);
    }

    private static final class Running extends Activity {
        /** Ticks between one throw and the next: it gets worse. */
        private static final int[] PACE = {36, 32, 28, 24, 20, 17, 14, 12};
        /** Ticks from the swing until the water leaves, and until it arrives. */
        private static final int LETS_GO = 6, FLIES = 12;

        private final List<PoolSide.Bather> all = new ArrayList<>();
        private final List<Throw> flying = new ArrayList<>();
        private final PoolSide.Drops drops = new PoolSide.Drops(this::prop);
        private int started, next, turn, finale, out;
        private PoolSide.Bather last;

        private static final class Throw {
            PoolSide.Bather from, at;
            boolean ducks;
            int age;
            Vec3 start, end;
            Prop blob;
        }

        Running(Meadow meadow, List<HomePet> with, List<PlaySpots.Spot> spots) {
            super(meadow);
            hold(PoolSide.FLOATS);
            for (HomePet pet : with) {
                join(pet);
                all.add(new PoolSide.Bather(meadow, pet, spots.get(all.size())));
            }
        }

        @Override
        protected boolean tick() {
            int wet = 0, done = 0;
            for (PoolSide.Bather one : all) {
                one.tick(meadow);
                if (one.now == PoolSide.Bather.Now.IN) {
                    wet++;
                    if (one.pet.loop().isEmpty()) one.pet.hold(one.spot, facing(one));
                    one.pet.loop("swim");
                    one.stay(0.16 + Math.sin(age * 0.2 + one.spot.x * 3) * 0.06, one.pet.getYRot());
                } else if (one.now == PoolSide.Bather.Now.DONE) done++;
            }
            if (started == 0 && (wet == all.size() || age > 400 && wet > 1)) {
                started = age;
                next = age + 20;
                all.getFirst().pet.say("life.splash_start");
            }
            if (started > 0 && finale == 0 && age >= next) {
                if (turn < PACE.length) single();
                else if (flying.isEmpty()) everybody();
            }
            flying.removeIf(this::fly);
            drops.tick();
            if (finale > 0) after();
            return done < all.size() && age < 1100;
        }

        /** Toward the middle of them all. */
        private float facing(PoolSide.Bather one) {
            Vec3 middle = Vec3.ZERO;
            for (PoolSide.Bather other : all) middle = middle.add(other.spot.scale(1.0 / all.size()));
            return yaw(one.spot, middle);
        }

        private static float yaw(Vec3 from, Vec3 to) {
            return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
        }

        private void single() {
            List<PoolSide.Bather> wet = all.stream().filter(one -> one.now == PoolSide.Bather.Now.IN).toList();
            next = age + PACE[turn];
            turn++;
            if (wet.size() < 2) return;
            // Whoever just got it pays it back to somebody.
            PoolSide.Bather from = last != null && wet.contains(last) ? last : wet.get(random.nextInt(wet.size()));
            PoolSide.Bather to = wet.get((wet.indexOf(from) + 1 + random.nextInt(wet.size() - 1)) % wet.size());
            throwAt(from, to, turn == 2 || turn == 5);
            last = to;
        }

        private void everybody() {
            finale = age;
            List<PoolSide.Bather> wet = all.stream().filter(one -> one.now == PoolSide.Bather.Now.IN).toList();
            if (wet.size() > 1) for (int i = 0; i < wet.size(); i++) throwAt(wet.get(i), wet.get((i + 1) % wet.size()), false);
        }

        private void throwAt(PoolSide.Bather from, PoolSide.Bather to, boolean ducks) {
            Throw one = new Throw();
            one.from = from;
            one.at = to;
            one.ducks = ducks;
            from.pet.facing(yaw(from.spot, to.spot));
            from.pet.act("throw");
            flying.add(one);
        }

        /** @return true when it has come down */
        private boolean fly(Throw one) {
            one.age++;
            if (one.age < LETS_GO) return false;
            if (one.age == LETS_GO) {
                one.start = one.from.spot.add(0, 0.8, 0);
                Vec3 head = one.at.spot.add(0, 0.75, 0);
                // Over the head of whoever ducks, and into the water behind.
                one.end = one.ducks ? head.add(head.subtract(one.start).multiply(0.3, 0, 0.3)).add(0, -0.5, 0) : head;
                one.blob = prop(one.start).block(Blocks.LIGHT_BLUE_STAINED_GLASS).size(0.55);
                one.at.pet.facing(yaw(one.at.spot, one.from.spot));
                PoolSide.splash(meadow, one.from.spot, 1);
            }
            if (one.ducks && one.age == LETS_GO + 4) one.at.pet.act("duck");
            double t = (one.age - LETS_GO) / (double) FLIES;
            if (t < 1) {
                Vec3 at = one.start.lerp(one.end, t).add(0, Math.sin(t * Math.PI) * (one.ducks ? 1.5 : 1.1), 0);
                one.blob.to(at).turn(age * 30, age * 20, 0);
                meadow.level.sendParticles(ParticleTypes.FALLING_WATER, at.x, at.y, at.z, 3, 0.1, 0.1, 0.1, 0);
                meadow.level.sendParticles(ParticleTypes.SPLASH, at.x, at.y, at.z, 4, 0.08, 0.08, 0.08, 0);
                return false;
            }
            one.blob.discard();
            PoolSide.splash(meadow, one.end, finale > 0 ? 4 : 2);
            drops.burst(one.end, finale > 0 ? 3 : 6, 0.13, 0.32, PoolSide.surface(meadow), 0.22);
            if (!one.ducks && one.at.now == PoolSide.Bather.Now.IN) one.at.pet.act("hurt");
            return true;
        }

        private void after() {
            int since = age - finale;
            if (since == 40) {
                all.forEach(one -> one.pet.act("laugh"));
                all.get(random.nextInt(all.size())).pet.say("life.splash_end");
            }
            if (since == 70) all.forEach(one -> one.pet.act("laugh"));
            if (since > 100 && out < all.size() && since % 14 == 0) all.get(out++).getOut(meadow);
        }

        @Override
        protected boolean without(HomePet gone) {
            // Whoever is next to get out keeps its turn.
            for (int i = 0; i < out && i < all.size(); i++) if (all.get(i).pet == gone) {
                out--;
                break;
            }
            all.removeIf(one -> one.pet == gone);
            flying.removeIf(one -> {
                if (one.from.pet != gone && one.at.pet != gone) return false;
                if (one.blob != null) one.blob.discard();
                return true;
            });
            last = null;
            return all.size() > 1;
        }

        @Override
        protected void end() {
            all.forEach(one -> PoolSide.dry(meadow, one.pet));
        }
    }
}
