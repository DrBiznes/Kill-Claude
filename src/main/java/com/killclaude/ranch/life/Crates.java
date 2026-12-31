package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.RanchSpots;
import com.killclaude.subagent.SubagentKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The harvest goes from the orchard to the cart, on their heads in one line, one of them with far too much. The last trips, and its crate flies on:
 * onto the head of the one before, who doesn't notice, or exactly into the cart.
 */
final class Crates implements Idea {
    /** The open ground between the meadow's fence and the apple trees. */
    private static final Vec3 LINE = RanchSpots.ORCHARD.add(0, 0, -2);

    @Override
    public String id() {
        return "crates";
    }

    @Override
    public int weight(Meadow meadow) {
        return 5;
    }

    @Override
    public int rest() {
        return 1600;
    }

    @Override
    public View view() {
        return new View(LINE.add(0.6, 3.3, -4.6), LINE.add(-2.0, 0.9, 0));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.size() < 3 || !meadow.open("orchard")) return null;
        Running made = new Running(meadow, Chore.picked(free, 4, SubagentKind.DELIVERY));
        return made.hold("orchard") ? made : null;
    }

    private static final class Running extends Chore {
        private static final double SPACE = 1.35, PACE = 0.05, HIGH = 0.46, HEAD = 0.95;
        private static final int TALL = 4, FLIGHT = 22;
        private static final Item[] GOODS = {Items.APPLE, Items.CARROT, Items.GOLDEN_CARROT, Items.APPLE};

        /** One crate with what lies in it. */
        private final class Crate {
            final Prop box, goods;

            Crate(Vec3 at, int what) {
                box = prop(at).block(Blocks.COMPOSTER).size(0.56);
                goods = what < 0 ? null : prop(at).item(new ItemStack(GOODS[what % GOODS.length])).size(1.05);
            }

            void at(Vec3 to, float yaw, double roll) {
                box.to(to).turn(yaw, 0, roll);
                if (goods != null) goods.to(to.add(0, 0.42, 0)).turn(yaw, 0, roll);
            }
        }

        private static final class Flight {
            final Crate crate;
            final Vec3 from;
            final double high;
            /** Whose head it comes down on, or null for the cart. */
            final HomePet onto;
            int t;

            Flight(Crate crate, Vec3 from, double high, HomePet onto) {
                this.crate = crate;
                this.from = from;
                this.high = high;
                this.onto = onto;
            }
        }

        /** The front of the line first. */
        private final List<HomePet> line;
        private final List<List<Crate>> loads = new ArrayList<>();
        private final List<Flight> flights = new ArrayList<>();
        private final List<Crate> stacked = new ArrayList<>();
        private final double[] x;
        private final Vec3 base, cart;
        private final int tall, last;
        private int tripped = -1, tripTick;

        Running(Meadow meadow, List<HomePet> with) {
            super(meadow);
            with.forEach(this::join);
            line = List.copyOf(with);
            last = line.size() - 1;
            tall = Math.min(1, last - 1);
            x = new double[line.size()];
            base = ground(LINE);
            cart = meadow.world(RanchSpots.CART.add(1, 1, 0));
            for (int i = 0; i <= last; i++) x[i] = -3.0 - i * SPACE;
        }

        @Override
        protected boolean work() {
            if (step == 0) gather();
            else if (step == 1) march();
            else done();
            fly();
            wear();
            return step < 3;
        }

        private Vec3 at(double along) {
            return base.add(along, 0, 0);
        }

        private void gather() {
            boolean all = true;
            for (int i = 0; i <= last; i++) all &= post(line.get(i), ground(LINE.add(x[i], 0, 0)), -90, 260);
            if (!all) return;
            for (int i = 0; i <= last; i++) {
                List<Crate> load = new ArrayList<>();
                int high = i == tall ? TALL : 1;
                for (int k = 0; k < high; k++) load.add(new Crate(at(x[i]).add(0, HEAD + k * HIGH, 0), k == high - 1 ? i : -1));
                loads.add(load);
                line.get(i).loop("haul");
            }
            line.get(0).say("life.crates_start");
            sound(SoundEvents.COMPOSTER_FILL_SUCCESS, at(x[0]), 0.6f, 1);
            next(1);
        }

        private Vec3 top(double along, int i) {
            return ground(LINE.add(along, 0, 0)).add(0, HEAD + loads.get(i).size() * HIGH, 0);
        }

        private void march() {
            boolean walking = false;
            for (int i = 0; i <= last; i++) {
                HomePet pet = line.get(i);
                if (i == tripped && since < tripTick + 30) continue;
                double end = i == last ? -0.6 - 0.2 : -0.2;
                if (!loads.get(i).isEmpty() || i == tripped && x[i] < end - 0.8) {
                    if (x[i] < end) {
                        x[i] += PACE;
                        walking = true;
                        pet.loop(loads.get(i).isEmpty() ? "march" : "haul");
                        pet.hold(ground(LINE.add(x[i], 0, 0)), -90);
                        continue;
                    }
                    unload(i);
                }
                // Out of the way, to the side of the line, and watching.
                Vec3 aside = ground(LINE.add(-0.6 - i * 0.9, 0, 1.1));
                if (pet.position().distanceTo(aside) > 0.15) {
                    Vec3 gap = aside.subtract(pet.position());
                    pet.loop("march");
                    pet.hold(pet.position().add(gap.scale(Math.min(1, 0.11 / gap.length()))), yaw(pet.position(), aside));
                    walking = true;
                } else {
                    pet.loop("");
                    pet.hold(aside, 180);
                }
            }
            if (tripped < 0 && since == 34) trip();
            if (!walking && flights.isEmpty() && since > 60) next(2);
            else if (since > 420) next(2);
        }

        private void trip() {
            tripped = last;
            tripTick = since;
            HomePet pet = line.get(last);
            pet.loop("");
            pet.act("trip");
            sound(SoundEvents.ARMOR_STAND_FALL, pet.position(), 0.7f, 0.8f);
            List<Crate> load = loads.get(last);
            HomePet before = random.nextBoolean() || last - 1 == tall ? null : line.get(last - 1);
            flights.add(new Flight(load.removeLast(), at(x[last]).add(0, HEAD, 0), 2.2, before));
        }

        private void unload(int i) {
            List<Crate> load = loads.get(i);
            if (load.isEmpty()) return;
            int k = 0;
            for (Crate crate : load) {
                Flight flight = new Flight(crate, at(x[i]).add(0, HEAD + k * HIGH, 0), 0.9 + k * 0.15, null);
                flight.t = -5 * k++;
                flights.add(flight);
            }
            load.clear();
            line.get(i).loop("");
            line.get(i).act("throw");
        }

        /** Where the crate so far up the cart's stacks goes: two stacks beside each other. */
        private Vec3 slot(int n) {
            return cart.add(n % 2 * 0.62, 0.26 + n / 2 * HIGH, 0);
        }

        private void fly() {
            int waiting = 0;
            for (var each = flights.iterator(); each.hasNext(); ) {
                Flight f = each.next();
                int place = stacked.size() + waiting;
                if (f.onto == null) waiting++;
                if (++f.t < 0) continue;
                double t = f.t / (double) FLIGHT;
                Vec3 to = f.onto == null ? slot(place) : top(x[line.indexOf(f.onto)], line.indexOf(f.onto));
                f.crate.at(bow(f.from, to, f.high, Math.min(1, t)), -90, f.high > 2 ? t * 360 : 0);
                if (t < 1) continue;
                each.remove();
                sound(SoundEvents.WOOD_PLACE, to, 0.6f, 0.9f + random.nextFloat() * 0.3f);
                if (f.onto == null) stacked.add(f.crate);
                else {
                    loads.get(line.indexOf(f.onto)).add(f.crate);
                    line.get(0).say("life.crates_unnoticed");
                }
            }
        }

        private void wear() {
            for (int i = 0; i < loads.size(); i++) {
                HomePet pet = line.get(i);
                List<Crate> load = loads.get(i);
                for (int k = 0; k < load.size(); k++) {
                    double high = load.size() > 2 ? k + 1 : 0, sway = Math.sin(since * 0.16 - k * 0.5) * 0.035 * high;
                    load.get(k).at(pet.position().add(0, HEAD + k * HIGH, sway), pet.getYRot(), sway * 40);
                }
            }
            for (int n = 0; n < stacked.size(); n++) stacked.get(n).at(slot(n), -90, 0);
        }

        private void done() {
            for (int i = 0; i <= last; i++) {
                HomePet pet = line.get(i);
                pet.hold(pet.position(), yaw(pet.position(), cart));
                if (i == last) pet.loop(since < 30 ? "" : "cheer");
                else pet.loop(since > 10 && since < 60 ? "cheer" : "");
            }
            if (since == 2 && tripped >= 0) line.get(last).act("shrug");
            if (since == 30) line.get(tripped < 0 ? 0 : last).say("life.crates_done");
            if (since >= 80) next(3);
        }

        @Override
        protected void end() {
            flights.clear();
        }
    }
}
