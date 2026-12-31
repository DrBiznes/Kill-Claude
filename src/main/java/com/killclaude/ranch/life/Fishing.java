package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.RanchSpots;
import com.killclaude.subagent.SubagentKind;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Fishing off the end of the dock. What comes up flies over their heads onto a row on the planks: a boot, a kettle, a sign, a much too big fish,
 * now and then somebody who was diving. The last bite is stronger than the one who holds the rod.
 */
final class Fishing implements Idea {
    @Override
    public String id() {
        return "fishing";
    }

    @Override
    public int rest() {
        return 900;
    }

    @Override
    public View view() {
        return new View(RanchSpots.DOCK.add(4.6, 2.4, 1.2), RanchSpots.DOCK.add(-0.3, 0.4, -0.3));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.isEmpty() || !meadow.open("dock")) return null;
        Running made = new Running(meadow, Chore.picked(free, 3, SubagentKind.SEARCH, SubagentKind.PARRY));
        return made.hold("dock") ? made : null;
    }

    private static final class Running extends Chore {
        private static final int BOOT = 0, KETTLE = 1, SIGN = 2, FISH = 3, DIVER = 4;
        private static final int FLIGHT = 24, WAIT = 46, CATCHES = 3;
        /** How far behind the fisher each catch comes down, and how far from the middle of the dock. */
        private static final double[][] ROW = {{-1.4, -0.3}, {-2.5, 0.2}, {-3.7, -0.2}};

        private final HomePet fisher, other, diver;
        private final Vec3 seat, side, pond, dive;
        private final List<Integer> catches = new ArrayList<>();
        private Rod rod, second;
        private Thing flying;
        private int n;

        private final class Rod {
            final Prop stick = prop(seat).model("ranch_rod"), cork = prop(seat).block(Blocks.RED_CONCRETE), cap = prop(seat).block(Blocks.WHITE_CONCRETE);

            /** @param sunk how deep the cork is under, @param bend how far the tip is pulled down */
            void at(Vec3 feet, float yaw, double sunk, double bend) {
                Vec3 out = ahead(feet, yaw, 1.75, 0, 0), float_ = new Vec3(out.x, pond.y + Math.sin(age * 0.13 + yaw) * 0.035 - sunk, out.z);
                // Upright in its file, and tipped forward out over the water; the line hangs from its tip.
                stick.to(ahead(feet, yaw, 0.42, 0.2, 0)).turn(yaw, 35 + bend * 40, 0);
                stick.loop(sunk > 0.1 ? "bite" : "idle").line(float_.add(0, 0.07, 0));
                cork.to(float_).size(0.18, 0.14, 0.18);
                cap.to(float_.add(0, 0.11, 0)).size(0.11, 0.09, 0.11);
            }

            /** Laid down on the planks, the line wound up. */
            void lay(Vec3 where) {
                stick.to(where.add(0, 0.08, 0)).turn(-90, 90, 0).loop("idle").line(null);
                cork.discard();
                cap.discard();
            }
        }

        /** What was caught: an item, or a few blocks. */
        private final class Thing {
            final Prop item;
            final Tool tool;
            final double up;
            Vec3 from;

            Thing(int what) {
                if (what == SIGN) {
                    item = null;
                    tool = new Tool().part(Blocks.OAK_PLANKS, 0, 0.18, 0, 0.8, 0.5, 0.09, 0).part(Blocks.STRIPPED_OAK_LOG, 0, -0.25, 0, 0.12, 0.45, 0.12, 0)
                            .part(Blocks.BLACK_CONCRETE, 0, 0.27, 0.05, 0.56, 0.06, 0.02, 0).part(Blocks.BLACK_CONCRETE, -0.08, 0.11, 0.05, 0.4, 0.06, 0.02, 0);
                    up = 0.48;
                } else if (what == KETTLE) {
                    item = null;
                    tool = new Tool().part(Blocks.IRON_BLOCK, 0, 0, 0, 0.44, 0.36, 0.44, 0).part(Blocks.IRON_BLOCK, 0, 0.21, 0, 0.3, 0.08, 0.3, 0)
                            .part(Blocks.POLISHED_BLACKSTONE, 0, 0.3, 0, 0.1, 0.1, 0.1, 0).part(Blocks.IRON_BLOCK, 0.3, 0.07, 0, 0.26, 0.09, 0.09, 0)
                            .part(Blocks.POLISHED_BLACKSTONE, -0.28, 0.08, 0, 0.07, 0.28, 0.08, 0);
                    up = 0.18;
                } else {
                    tool = null;
                    double size = what == FISH ? 3.6 : 1.5;
                    item = prop(seat).item(new ItemStack(what == FISH ? Items.SALMON : Items.LEATHER_BOOTS)).size(size);
                    up = what == FISH ? 0.55 : 0.3;
                }
            }

            void at(Vec3 to, double roll) {
                if (item != null) item.to(to).turn(-90, 0, roll);
                else tool.at(to, -90 + (float) roll, 0);
            }
        }

        Running(Meadow meadow, List<HomePet> with) {
            super(meadow);
            with.forEach(this::join);
            fisher = with.get(0);
            other = with.size() > 1 ? with.get(1) : null;
            List<Integer> junk = new ArrayList<>(List.of(BOOT, KETTLE, SIGN));
            Collections.shuffle(junk, new java.util.Random(random.nextLong()));
            boolean under = with.size() > 2 && random.nextInt(3) == 0;
            diver = under ? with.get(2) : null;
            if (with.size() > 2 && !under) leave(with.get(2));
            catches.add(junk.get(0));
            catches.add(under ? DIVER : junk.get(1));
            catches.add(FISH);
            seat = ground(RanchSpots.DOCK.add(0, 0, 0.3));
            side = ground(RanchSpots.DOCK.add(-0.8, 0, -0.9));
            pond = meadow.world(new Vec3(RanchSpots.DOCK.x, RanchSpots.DOCK.y - 1.08, RanchSpots.DOCK.z + 2.1));
            dive = pond.add(0.6, -1.0, 0.3);
        }

        @Override
        protected boolean work() {
            if (step == 0) gather();
            else if (step == 1) waiting();
            else if (step == 2) heaving();
            else if (step == 3) pulled();
            else back();
            // Under water from the start until it is pulled out, with the second catch.
            if (step > 0 && diver != null && n <= 1 && !(n == 1 && step == 2)) hide();
            return step < 5;
        }

        /** Nobody is left in the pond. */
        @Override
        protected void end() {
            for (HomePet pet : cast) if (pet.getY() < seat.y - 0.4 || pet.getZ() > seat.z + 0.3) pet.pop(seat.add(0, 0, -1.2));
        }

        private void gather() {
            boolean a = post(fisher, seat, 0, 420), b = other == null || post(other, side, 90, 420);
            if (diver != null) b &= post(diver, ground(RanchSpots.DOCK.add(0.7, 0, -0.3)), 0, 420);
            if (!a || !b) return;
            rod = new Rod();
            if (other != null) second = new Rod();
            if (diver != null) diver.leap(dive, 1.0, 16, null);
            fisher.say("life.fish_start");
            next(1);
        }

        private void hide() {
            if (diver.leaping()) return;
            if (!diver.isInvisible()) {
                puff(ParticleTypes.SPLASH, pond.add(0.6, 0.1, 0.3), 30, 0.3, 0);
                sound(SoundEvents.GENERIC_SPLASH, pond, 0.5f, 1.3f);
                diver.setInvisible(true);
            }
            diver.hold(dive, 0);
            if (age % 12 == 0) puff(ParticleTypes.BUBBLE_POP, pond.add(0.6, 0.05, 0.3), 3, 0.1, 0);
        }

        private void sit(double sunk, double bend) {
            fisher.loop("fish");
            fisher.hold(seat, 0);
            rod.at(seat, 0, sunk, bend);
            if (other == null) return;
            other.loop("fish");
            other.hold(side, 90);
            second.at(side, 90, 0, 0);
        }

        private void waiting() {
            boolean bite = since >= WAIT;
            sit(bite ? 0.22 + Math.sin(since * 1.7) * 0.08 : 0, bite ? 0.2 + Math.sin(since * 1.7) * 0.1 : 0);
            Vec3 cork = new Vec3(seat.x, pond.y, seat.z + 1.75);
            if (since == WAIT) {
                puff(ParticleTypes.SPLASH, cork.add(0, 0.1, 0), 22, 0.15, 0);
                puff(ParticleTypes.BUBBLE_POP, cork, 8, 0.2, 0);
                sound(SoundEvents.FISHING_BOBBER_SPLASH, cork, 0.6f, 1);
                if (n == 0) fisher.say("life.fish_bite");
            }
            if (since < WAIT + 16) return;
            if (n >= CATCHES) next(3);
            else next(2);
        }

        private void heaving() {
            int what = catches.get(n);
            fisher.hold(seat, 0);
            fisher.loop(since < 20 ? "" : "fish");
            rod.at(seat, 0, since < 4 ? 0.2 : -Math.min(0.7, (since - 4) * 0.2), since < 10 ? -0.6 : 0);
            if (other != null) {
                other.hold(side, 90);
                if (since == FLIGHT) other.hold(side, 180);
                if (since > 6) other.loop("");
                if (since >= 8 && since < 44) other.hold(side, since < 20 ? 0 : 160);
                second.at(side, 90, 0, 0);
            }
            Vec3 out = new Vec3(seat.x, pond.y, seat.z + 1.75), down = seat.add(ROW[n][1], 0, ROW[n][0]);
            if (since == 0) {
                fisher.act("heave");
                puff(ParticleTypes.SPLASH, out.add(0, 0.1, 0), 40, 0.3, 0);
                sound(SoundEvents.FISHING_BOBBER_RETRIEVE, out, 0.7f, 0.9f);
                sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, out, 0.4f, 1.3f);
                if (what == DIVER) {
                    diver.setInvisible(false);
                    diver.leap(down, 2.6, FLIGHT, pet -> pet.act("shake"));
                } else {
                    flying = new Thing(what);
                    flying.from = out;
                }
            }
            if (what != DIVER && flying != null && since <= FLIGHT) {
                double t = since / (double) FLIGHT;
                flying.at(bow(flying.from, down.add(0, flying.up, 0), 2.4, t), t >= 1 ? 0 : t * 360);
                if (since % 3 == 0) puff(ParticleTypes.FALLING_WATER, bow(flying.from, down.add(0, flying.up, 0), 2.4, t), 4, 0.2, 0);
                if (since == FLIGHT) sound(what == KETTLE ? SoundEvents.ANVIL_LAND : SoundEvents.WOOD_PLACE, down, what == KETTLE ? 0.3f : 0.7f, what == KETTLE ? 1.8f : 0.8f);
            }
            if (what == DIVER && since > FLIGHT) diver.hold(down, since < 56 ? 0 : -90);
            if (what == DIVER && since == FLIGHT + 26) diver.act("bow");
            if (since == FLIGHT + 8) fisher.say(what == DIVER ? "life.fish_diver" : what == FISH ? "life.fish_big" : "life.fish_catch");
            if (since >= FLIGHT + 34) {
                if (what == DIVER) {
                    // Home it goes, and may be called on again by others.
                    diver.down();
                    leave(diver);
                }
                flying = null;
                n++;
                next(1);
            }
        }

        private void pulled() {
            Vec3 in = pond.add(0, -0.55, 0);
            if (other != null) {
                other.loop("");
                other.hold(side, since < 8 ? 90 : 0);
                second.at(side, 90, 0, 0);
                if (since == 24) other.act("point");
            }
            if (since < 8) {
                fisher.hold(seat.add(0, 0, since * 0.04), 0);
                rod.at(seat, 0, 0.3, 0.6);
                return;
            }
            if (since == 8) {
                fisher.loop("flail");
                fisher.leap(in, 1.2, 16, null);
                sound(SoundEvents.ARMOR_STAND_FALL, seat, 0.6f, 1.3f);
            }
            if (since > 8 && since < 26) rod.at(fisher.position(), 0, 0.3, 0.5);
            if (since == 25) {
                puff(ParticleTypes.SPLASH, pond.add(0, 0.2, 0), 120, 0.5, 0);
                puff(ParticleTypes.BUBBLE_POP, pond.add(0, 0.1, 0), 20, 0.4, 0);
                sound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, pond, 0.7f, 0.9f);
            }
            if (since >= 25) {
                // Up and down once or twice, with the rod still in hand.
                fisher.hold(in.add(0, Math.sin((since - 25) * 0.22) * 0.18, 0), 180);
                rod.at(fisher.position(), 180, 0.3, 0.3);
                if (since % 5 == 0) puff(ParticleTypes.SPLASH, pond.add(0, 0.15, 0), 6, 0.35, 0);
            }
            if (since >= 62) next(4);
        }

        private void back() {
            Vec3 up = seat.add(0.2, 0, -0.5);
            if (other != null) {
                other.hold(side, 0);
                second.at(side, 90, 0, 0);
            }
            if (since == 0) {
                fisher.loop("");
                fisher.leap(up, 1.6, 16, null);
                sound(SoundEvents.GENERIC_SPLASH, pond, 0.5f, 1.5f);
            }
            if (since <= 16) rod.at(fisher.position(), 180, 0.3, 0.3);
            if (since > 16) {
                fisher.hold(up, -90);
                rod.lay(up.add(0.7, 0, -0.4));
            }
            if (since > 18 && since < 44 && since % 2 == 0) puff(ParticleTypes.SPLASH, up.add(0, 0.7, 0), 8, 0.3, 0);
            if (since == 20) fisher.act("shake");
            if (since == 40) {
                fisher.say("life.fish_in");
                if (other != null) other.act("shrug");
            }
            if (since >= 80) next(5);
        }
    }
}
