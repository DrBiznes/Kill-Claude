package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.RanchSpots;
import com.killclaude.subagent.SubagentKind;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Soup, in the kitchen of the ranch house: one stirs on a crate with a spoon taller than itself, one brings what goes in and throws it from ever
 * farther away, one tastes it, thinks, and either loves it or falls over.
 */
final class Cooking implements Idea {
    /** The middle of the cauldron's block, at the floor: one block west of the kitchen's spot. */
    private static final Vec3 POT = RanchSpots.KITCHEN.add(-1, 0, 0);

    @Override
    public String id() {
        return "cooking";
    }

    @Override
    public int weight(Meadow meadow) {
        return 8;
    }

    @Override
    public int rest() {
        return 1400;
    }

    @Override
    public View view() {
        return new View(POT.add(2.9, 2.5, 4.1), POT.add(1.5, 0.7, 0.4));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.size() < 3 || !meadow.open("kitchen")) return null;
        Running made = new Running(meadow, Chore.picked(free, 3, SubagentKind.FORK, SubagentKind.DELIVERY, SubagentKind.SEARCH));
        return made.hold("kitchen") ? made : null;
    }

    private static final class Running extends Chore {
        private static final Item[] IN = {Items.CARROT, Items.BEETROOT, Items.COD, Items.LEATHER_BOOTS};
        /** How far from the pot each of them is thrown from. */
        private static final double[] FROM = {1.8, 2.5, 3.3, 4.2};
        private static final double STOOL = 0.45;
        private static final int ROUND = 62, THROW = 34, FLIGHT = 18;

        private final HomePet stir, bring, taste;
        private final Vec3 pot, stoolTop, tasting, waits;
        private Prop handle, paddle, flying;
        private final boolean loved;
        private Vec3 thrown;

        Running(Meadow meadow, List<HomePet> three) {
            super(meadow);
            three.forEach(this::join);
            stir = three.get(0);
            bring = three.get(1);
            taste = three.get(2);
            pot = meadow.world(POT);
            stoolTop = pot.add(0.95, STOOL, -0.05);
            tasting = pot.add(0, 1.0, 1.0);
            waits = pot.add(0.85, 0, 1.25);
            loved = random.nextBoolean();
        }

        private Vec3 line(double far) {
            return pot.add(far, 0, 1.3);
        }

        @Override
        protected boolean work() {
            if (step == 0) {
                boolean a = post(stir, stoolTop.add(0, -STOOL, 0), 90, 420), b = post(bring, line(FROM[0]), 110, 420), c = post(taste, waits, 135, 420);
                if (a && b && c) {
                    prop(stoolTop.add(0, -STOOL / 2, 0)).block(Blocks.BARREL).size(0.5, STOOL, 0.5);
                    handle = prop(pot).block(Blocks.STRIPPED_SPRUCE_LOG);
                    paddle = prop(pot).block(Blocks.SPRUCE_PLANKS);
                    stir.say("life.cook_start");
                    next(1);
                }
                return true;
            }
            pot();
            if (step == 1) ingredients();
            else if (step == 2) tasting();
            else verdict();
            return step < 4;
        }

        /** The one on the crate, its spoon, and what comes out of the pot. */
        private void pot() {
            boolean still = step == 3;
            stir.hold(stoolTop, 90);
            stir.loop(still ? "" : "stir");
            double a = still ? 0.8 : age * 2 * Math.PI / 20;
            Vec3 down = pot.add(Math.cos(a) * 0.2, 0.75, Math.sin(a) * 0.2), up = stoolTop.add(-0.36 + Math.cos(a) * 0.07, 1.25, Math.sin(a) * 0.12);
            beam(handle, down, up, 0.11);
            paddle.to(down.add(0, 0.14, 0)).size(0.09, 0.34, 0.28).turn(90, 0, 0);
            if (age % 4 == 0) puff(ParticleTypes.BUBBLE_POP, pot.add(0, 0.98, 0), 2, 0.18, 0);
            if (age % 7 == 0) meadow.level.sendParticles(ParticleTypes.WHITE_SMOKE, pot.x, pot.y + 1.1, pot.z, 1, 0.15, 0.05, 0.15, 0.01);
            if (age % 30 == 0 && !still) sound(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, pot, 0.35f, 1.3f);
        }

        private void ingredients() {
            int n = Math.min(since / ROUND, IN.length - 1), t = since - n * ROUND;
            Vec3 mark = line(FROM[n]), was = line(n == 0 ? FROM[0] : FROM[n - 1]);
            taste.hold(waits, yaw(waits, pot));
            if (since == n * ROUND + 40) taste.turn(mark, 90);
            double walk = Math.min(1, t / 16.0);
            Vec3 here = was.lerp(mark, walk);
            bring.loop(walk < 1 && n > 0 ? "march" : "");
            bring.hold(here, walk < 1 && n > 0 ? -90 : yaw(mark, pot));
            bring.carry(t < THROW - 5 ? new ItemStack(IN[n]) : ItemStack.EMPTY);
            if (t == THROW - 8) bring.act("throw");
            if (t == THROW - 4) {
                thrown = mark.add(0, 1.0, 0);
                flying = prop(thrown).item(new ItemStack(IN[n])).size(1.1);
                sound(SoundEvents.SNOWBALL_THROW, thrown, 0.5f, 0.8f);
            }
            if (flying != null && !flying.isRemoved()) {
                double fly = Math.min(1, (t - (THROW - 4)) / (double) FLIGHT);
                flying.to(bow(thrown, pot.add(0, 0.9, 0), 0.5 + n * 0.22, fly)).turn(90, 0, fly * 540);
                if (fly >= 1) {
                    flying.discard();
                    puff(ParticleTypes.SPLASH, pot.add(0, 1.05, 0), 30, 0.2, 0);
                    sound(SoundEvents.GENERIC_SPLASH, pot, 0.4f, 1.4f);
                    // The longer the throw, the more it is worth.
                    if (n == IN.length - 1) bring.act("flip");
                }
            }
            if (since >= IN.length * ROUND + 6) next(2);
        }

        private void tasting() {
            bring.loop("");
            bring.hold(line(FROM[IN.length - 1]), yaw(line(FROM[IN.length - 1]), pot));
            if (since == 0) taste.leap(tasting, 0.6, 14, null);
            if (since < 15) return;
            taste.hold(tasting, 180);
            taste.carry(since < 50 ? new ItemStack(Items.BOWL) : ItemStack.EMPTY);
            if (since == 30) {
                taste.act("gulp");
                sound(SoundEvents.GENERIC_DRINK, tasting, 0.7f, 1.2f);
            }
            // Turned to the others, for a long think.
            if (since > 50) taste.hold(tasting, -105 + (since > 70 && since < 84 ? 40 : 0));
            if (since == 54) taste.act("shrug");
            if (since >= 100) next(3);
        }

        private void verdict() {
            bring.hold(line(FROM[IN.length - 1]), yaw(line(FROM[IN.length - 1]), pot));
            if (loved) {
                taste.hold(tasting, -100);
                if (since == 0) {
                    taste.loop("cheer");
                    taste.say("life.cook_love");
                    puff(ParticleTypes.HEART, tasting.add(0, 0.9, 0), 7, 0.3, 0);
                    sound(SoundEvents.PLAYER_LEVELUP, tasting, 0.3f, 1.7f);
                }
                if (since == 16) bring.loop("cheer");
                if (since == 22) stir.act("bow");
            } else {
                Vec3 floor = pot.add(1.9, 0, 0.75);
                if (since == 0) {
                    taste.act("knocked");
                    taste.leap(floor, 0.9, 12, null);
                    sound(SoundEvents.ARMOR_STAND_FALL, tasting, 0.7f, 0.7f);
                }
                if (since > 13) taste.hold(floor, -80);
                if (since == 8) puff(ParticleTypes.SNEEZE, tasting.add(0, 0.6, 0), 12, 0.2, 0.02);
                if (since == 24) bring.act("point");
                if (since == 36) stir.say("life.cook_fall");
                if (since == 40) stir.act("shrug");
            }
            if (since >= 70) next(4);
        }
    }
}
