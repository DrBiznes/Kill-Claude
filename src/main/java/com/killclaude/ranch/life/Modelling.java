package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.RanchSpots;
import com.killclaude.subagent.SubagentKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A fashion show in the sewing room: one on a stool tries one hat after the other, one measures and notes, one claps at every one of them. Except
 * the last, which is a cauldron.
 */
final class Modelling implements Idea {
    /** Where the stool stands, on the open floor before the tailor's bench. */
    private static final Vec3 STOOL = RanchSpots.SEWING.add(0.5, 0, -0.9);

    @Override
    public String id() {
        return "modelling";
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
        return new View(STOOL.add(3.9, 1.3, 0.2), STOOL.add(0, 0.75, -0.1));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        if (free.size() < 3 || !meadow.open("sewing")) return null;
        Running made = new Running(meadow, Chore.picked(free, 3, SubagentKind.FORK, SubagentKind.SEARCH, SubagentKind.DELIVERY));
        return made.hold("sewing") ? made : null;
    }

    private static final class Running extends Chore {
        private static final double HIGH = 0.45, HEAD = 0.73;
        private static final int LOOK = 58, ON = 14, HATS = 6;
        private static final String[] POSES = {"twist", "bow", "point", "dance", "backflip", "bow"};

        private final HomePet model, noter, clapper;
        private final Vec3 foot, top, notes, claps, heap;
        private final List<Prop> pile = new ArrayList<>();
        private Tool hat;
        private Prop tape;

        Running(Meadow meadow, List<HomePet> three) {
            super(meadow);
            three.forEach(this::join);
            model = three.get(0);
            noter = three.get(1);
            clapper = three.get(2);
            foot = meadow.world(STOOL);
            top = foot.add(0, HIGH, 0);
            notes = foot.add(0.25, 0, -1.15);
            claps = foot.add(0.45, 0, 1.15);
            heap = foot.add(0.7, 0, -1.9);
        }

        @Override
        protected boolean work() {
            if (step == 0) {
                boolean a = post(model, foot.add(0, 0, 0.05), -90, 440), b = post(noter, notes, yaw(notes, foot), 440), c = post(clapper, claps, yaw(claps, foot), 440);
                if (a && b && c) {
                    set();
                    model.say("life.model_start");
                    model.leap(top, 0.5, 10, null);
                    next(1);
                }
                return true;
            }
            int n = Math.min(since / LOOK, HATS - 1);
            show(n, since - n * LOOK);
            return since < HATS * LOOK + 60;
        }

        private void set() {
            prop(foot.add(0, HIGH / 2, 0)).block(Blocks.STRIPPED_SPRUCE_LOG).size(0.62, HIGH, 0.62);
            // The clothes still to be tried, in a heap.
            Block[] wool = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.LIME_WOOL, Blocks.PINK_WOOL, Blocks.PURPLE_WOOL};
            for (int i = 0; i < wool.length; i++) {
                double wide = 0.66 - i * 0.06;
                Prop one = prop(heap.add((i % 3 - 1) * 0.07, 0.07 + i * 0.13, (i % 2 - 0.5) * 0.14)).block(wool[i]).size(wide, 0.13, wide).turn(i * 37, 0, 0);
                pile.add(one);
            }
        }

        private Tool hat(int n) {
            Tool made = new Tool();
            return switch (n) {
                case 0 -> made.part(Blocks.BLACK_WOOL, 0, 0, 0, 0.6, 0.07, 0.6, 0).part(Blocks.BLACK_WOOL, 0, 0.27, 0, 0.36, 0.48, 0.36, 0)
                        .part(Blocks.RED_WOOL, 0, 0.09, 0, 0.38, 0.09, 0.38, 0);
                case 1 -> made.part(Blocks.CAKE, 0, 0.26, 0, 0.6, 0.62, 0.6, 0);
                case 2 -> made.part(Blocks.POTTED_POPPY, 0, 0.36, 0, 0.85, 0.85, 0.85, 0);
                case 3 -> made.part(Blocks.LIME_WOOL, 0, 0.05, 0, 0.5, 0.12, 0.5, 0).part(Blocks.PINK_WOOL, 0, 0.17, 0, 0.44, 0.12, 0.44, 0)
                        .part(Blocks.YELLOW_WOOL, 0, 0.29, 0, 0.38, 0.12, 0.38, 0).part(Blocks.LIGHT_BLUE_WOOL, 0, 0.41, 0, 0.32, 0.12, 0.32, 0)
                        .part(Blocks.PURPLE_WOOL, 0, 0.53, 0, 0.26, 0.12, 0.26, 0).part(Blocks.ORANGE_WOOL, 0, 0.65, 0, 0.2, 0.12, 0.2, 0);
                case 4 -> made.part(Blocks.LANTERN, 0, 0.3, 0, 0.8, 0.8, 0.8, 0).part(Blocks.HAY_BLOCK, 0, 0.0, 0, 0.55, 0.1, 0.55, 0);
                // Over the whole head, and most of the rest.
                default -> made.part(Blocks.CAULDRON, 0, -0.27, 0, 0.82, 0.74, 0.82, 0);
            };
        }

        /** One hat: it comes from the heap, the model poses, the others say what they think. */
        private void show(int n, int t) {
            boolean last = n == HATS - 1;
            if (t == 0 && since < HATS * LOOK) {
                if (hat != null) hat.at(meadow.world(Vec3.ZERO).add(0, -30, 0), 0, 0);
                hat = hat(n);
                if (!pile.isEmpty()) pile.removeLast().discard();
                sound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), heap, 0.6f, 1);
            }
            boolean posing = t > ON && t < ON + 30;
            if (!model.leaping()) model.hold(top, -90);
            model.loop(posing && POSES[n].equals("dance") ? "dance" : "");
            if (t == ON + 4 && !POSES[n].equals("dance") && !last) model.act(POSES[n]);
            if (hat != null) {
                Vec3 on = top.add(0, HEAD, 0);
                // A bow takes the head forward.
                if (t > ON + 8 && t < ON + 22 && POSES[n].equals("bow")) on = on.add(0.22, -0.1, 0);
                if (t < ON) on = bow(heap.add(0, 0.9, 0), on, 1.1, t / (double) ON);
                hat.at(on, -90, t > ON + 8 && t < ON + 22 && POSES[n].equals("bow") ? 25 : 0);
            }
            // The tape: held up beside every second one.
            boolean measure = n % 2 == 1 && !last && t > ON + 4 && t < ON + 40;
            noter.loop("");
            Vec3 near = foot.add(0.3, 0, -0.62);
            noter.hold(measure ? near : notes, yaw(measure ? near : notes, foot));
            noter.carry(measure ? ItemStack.EMPTY : new ItemStack(last && t > ON + 30 ? Items.WRITABLE_BOOK : Items.PAPER));
            if (measure) {
                if (tape == null || tape.isRemoved()) tape = prop(near).block(Blocks.YELLOW_CONCRETE);
                double long_ = Math.min(1.35, (t - ON - 4) * 0.12);
                tape.to(foot.add(0.12, long_ / 2, -0.42)).size(0.08, long_, 0.03).turn(-90, 0, 0);
            } else if (tape != null) tape.discard();
            clapper.hold(claps, yaw(claps, foot));
            if (!last) {
                if (t == ON + 16) {
                    clapper.act("clap");
                    puff(ParticleTypes.HAPPY_VILLAGER, claps.add(0, 0.9, 0), 4, 0.25, 0);
                    sound(clapping(), claps, 0.5f, 1.6f);
                }
                if (t == ON + 24 && n == 2) clapper.say("life.model_next");
            } else {
                clapper.hold(claps, t > ON + 26 && t < ON + 40 ? yaw(claps, notes) : yaw(claps, foot));
                if (t == ON + 8) sound(SoundEvents.ANVIL_LAND, top, 0.3f, 1.8f);
                if (t == ON + 44) clapper.act("shrug");
                if (t == ON + 62) model.act("bow");
                if (t == ON + 66) noter.say("life.model_last");
            }
        }

        private static SoundEvent clapping() {
            return SoundEvents.VILLAGER_WORK_LEATHERWORKER;
        }
    }
}
