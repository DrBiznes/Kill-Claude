package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.RanchSpots;
import com.killclaude.subagent.SubagentKind;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Two of them in the field: one waters plant after plant, the other checks each one. Over the last the can runs dry, and it gets one drop. They
 * walk the trodden row and face south over the carrots, towards whoever watches from the fence.
 */
final class Watering implements Idea {
    @Override
    public String id() {
        return "watering";
    }

    @Override
    public int rest() {
        return 900;
    }

    /** The trodden row, three south of the middle of the field's spot. */
    private static final Vec3 ROW = RanchSpots.FIELD.add(0, 0, 3);

    @Override
    public View view() {
        return new View(ROW.add(0.9, 1.9, 4.0), ROW.add(0.3, 0.5, 0));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.size() < 2 || !meadow.open("field")) return null;
        Running made = new Running(meadow, Chore.picked(free, 2, SubagentKind.SPROUT, SubagentKind.SEARCH));
        return made.hold("field") ? made : null;
    }

    private static final class Running extends Chore {
        private static final double[] STOPS = {-1.0, 0.4, 1.8};
        /** How far behind the one that checks stays. */
        private static final double BEHIND = 1.25;
        private static final int POUR = 60, STRIDE = 24;

        private final HomePet water, check;
        private final Vec3 row;
        private Tool can;
        private Prop drop;
        private int stop;

        Running(Meadow meadow, List<HomePet> two) {
            super(meadow);
            two.forEach(this::join);
            water = two.get(0);
            check = two.get(1);
            row = ground(ROW);
        }

        private Vec3 mark(double x) {
            return row.add(x, 0, 0);
        }

        @Override
        protected boolean work() {
            switch (step) {
                case 0 -> {
                    boolean a = post(water, mark(STOPS[0]), 0, 260), b = post(check, mark(STOPS[0] - BEHIND), 0, 260);
                    if (can == null && water.from(row) < 8) can = can();
                    if (a && b) {
                        if (can == null) can = can();
                        water.say("life.water_start");
                        next(1);
                    }
                    hang(water.position(), water.getYRot(), 0);
                }
                case 1 -> pouring();
                case 2 -> walking();
                case 3 -> dry();
                default -> drop();
            }
            return step < 5;
        }

        private Tool can() {
            return new Tool().part(Blocks.LIGHT_BLUE_CONCRETE, 0, 0, 0, 0.42, 0.4, 0.42, 0)
                    .part(Blocks.LIGHT_BLUE_CONCRETE, 0, 0.03, 0.37, 0.11, 0.11, 0.44, -28)
                    .part(Blocks.IRON_BLOCK, 0, 0.16, 0.59, 0.24, 0.24, 0.08, -28)
                    .part(Blocks.IRON_BLOCK, 0, 0.36, -0.04, 0.08, 0.08, 0.42, 0)
                    .part(Blocks.IRON_BLOCK, 0, 0.27, 0.13, 0.08, 0.14, 0.08, 0)
                    .part(Blocks.IRON_BLOCK, 0, 0.27, -0.21, 0.08, 0.14, 0.08, 0);
        }

        private void hang(Vec3 feet, float yaw, float tip) {
            if (can != null) can.at(ahead(feet, yaw, 0.52, 0.45, 0), yaw, tip);
        }

        /** The rose of the can, where the water comes out. */
        private Vec3 rose() {
            return can.point(0, 0.15, 0.66);
        }

        private void water(Vec3 feet) {
            hang(feet, 0, since < 6 ? since * 6 : 36 + (float) Math.sin(since * 0.3) * 4);
            Vec3 from = rose();
            if (since > 5) puff(ParticleTypes.FALLING_WATER, from, 3, 0.07, 0);
            if (since > 14 && since % 4 == 0) puff(ParticleTypes.SPLASH, new Vec3(from.x, row.y + 0.45, from.z + 0.1), 5, 0.15, 0);
            if (since % 14 == 6) sound(SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, from, 0.5f, 1.3f);
        }

        private void pouring() {
            Vec3 at = mark(STOPS[stop]);
            water.hold(at, 0);
            water.loop("pour");
            // The one behind looks at what has been watered.
            Vec3 behind = mark(STOPS[stop] - BEHIND);
            check.hold(behind, 0);
            check.loop(since < 28 ? "sneak" : "");
            if (since == 28) check.act("point");
            if (since == 50) check.act("bow");
            if (stop < 2) {
                water(at);
                if (since >= POUR) next(2);
            } else if (since < 24) water(at);
            else {
                hang(at, 0, 36);
                next(3);
            }
        }

        private void walking() {
            double t = Math.min(1, since / (double) STRIDE);
            Vec3 a = mark(STOPS[stop] + (STOPS[stop + 1] - STOPS[stop]) * t);
            water.loop("sneak");
            check.loop("sneak");
            water.hold(a, t < 1 ? -90 : 0);
            check.hold(a.add(-BEHIND, 0, 0), t < 1 ? -90 : 0);
            hang(a, t < 1 ? -90 : 0, 0);
            if (t < 1) return;
            stop++;
            next(1);
        }

        private void dry() {
            Vec3 at = mark(STOPS[2]), beside = mark(STOPS[2] - 0.8);
            double t = Math.min(1, since / 14.0);
            water.loop("");
            check.loop(t < 1 ? "sneak" : "");
            water.hold(at, 0);
            check.hold(mark(STOPS[2] - BEHIND).lerp(beside, t), t < 1 ? -90 : -30);
            // Shaken, upside down, and nothing comes.
            float shake = since > 14 && since < 40 ? (float) Math.sin(since * 1.9) * 14 : 0;
            hang(at.add(0, shake / 300, 0), 0, 50 + shake);
            if (since == 18) sound(SoundEvents.DISPENSER_FAIL, at, 0.5f, 1.4f);
            if (since == 42) {
                water.say("life.water_dry");
                water.turn(beside, 40);
            }
            if (since >= 42 && since < 62) water.hold(at, -40);
            if (since == 46) {
                water.act("shrug");
                check.act("shrug");
            }
            if (since >= 68) next(4);
        }

        private void drop() {
            Vec3 at = mark(STOPS[2]);
            water.hold(at, 0);
            check.hold(mark(STOPS[2] - 0.8), -30);
            check.loop("sneak");
            hang(at, 0, Math.min(55, since * 3));
            if (since == 24) drop = prop(rose()).block(Blocks.BLUE_CONCRETE);
            if (drop != null && since < 46) {
                // It swells at the spout before it lets go.
                double fall = Math.max(0, since - 34) / 12.0;
                double size = Math.min(0.14, (since - 23) * 0.015);
                drop.to(rose().add(0, -0.05 - fall * fall * (rose().y - row.y - 0.4), 0)).size(size, size * 1.4, size);
            }
            if (since == 46 && drop != null) {
                drop.discard();
                puff(ParticleTypes.SPLASH, rose().add(0, -(rose().y - row.y - 0.45), 0), 14, 0.12, 0);
                sound(SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, at, 0.7f, 0.7f);
            }
            if (since == 56) {
                check.loop("");
                check.act("clap");
                water.say("life.water_drop");
            }
            if (since == 80) water.act("bow");
            if (since >= 110) next(5);
        }
    }
}
