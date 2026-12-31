package com.killclaude.ranch.life;

import com.killclaude.subagent.SubagentKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A black hole tidies the meadow: everything circles into it, a friend nearly too, and comes out again as one neat stack. */
final class BlackHoleTidy implements Idea {
    private static final Vec3 STAGE = new Vec3(8, 0, -0.5);
    /** What lies about, from the bottom of the stack up, and where: degrees and blocks from the middle. */
    private static final ItemLike[] THINGS = {Blocks.HAY_BLOCK, Blocks.PUMPKIN, Items.CAKE, Items.BOOK, Items.LEATHER_BOOTS, Items.APPLE, Items.BUCKET, Items.POPPY};
    private static final double[][] LIES = {{30, 3.4}, {75, 2.2}, {120, 3.6}, {165, 2.5}, {205, 3.7}, {250, 2.3}, {300, 3.3}, {345, 2.6}};
    /** Its mouth over the ground, and when the first thing and the friend are caught. */
    private static final double MOUTH = 0.75;
    private static final int PULL = 14, EACH = 6, ROUND = 34;

    @Override
    public String id() {
        return "black_hole_tidy";
    }

    @Override
    public int rest() {
        return 1000;
    }

    @Override
    public View view() {
        return Stunt.look(new Vec3(3, 3.2, -0.5), new Vec3(8, 0.8, -0.5));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        HomePet hole = Stunt.one(free, SubagentKind.BLACK_HOLE);
        if (hole == null || free.size() < 2) return null;
        Running made = new Running(meadow, hole, free.getFirst() == hole ? free.get(1) : free.getFirst());
        return made.hold("east") ? made : null;
    }

    private static final class Running extends Stunt {
        private final HomePet hole, friend;
        private final Vec3 eyes;
        private final List<Prop> things = new ArrayList<>();
        private Prop ball, rim;

        Running(Meadow meadow, HomePet hole, HomePet friend) {
            super(meadow, STAGE);
            this.hole = hole;
            this.friend = friend;
            this.eyes = at(-7, 0, 0);
            join(hole);
            join(friend);
        }

        private Vec3 lies(int i) {
            double a = Math.toRadians(LIES[i][0]);
            return at(Math.cos(a) * LIES[i][1], 0.25, Math.sin(a) * LIES[i][1]);
        }

        /** Where the friend stands before, and where it is put down after. */
        private Vec3 by() {
            return at(0.3, 0, 2.6);
        }

        private Prop thing(int i, Vec3 where) {
            Prop prop = prop(where);
            if (THINGS[i] instanceof net.minecraft.world.level.block.Block block) prop.block(block).size(0.5);
            else prop.item(new ItemStack(THINGS[i])).size(1.3);
            return prop.turn(yaw(stage, eyes), 0, 0);
        }

        @Override
        protected boolean play() {
            switch (scene) {
                case 0 -> {
                    if (things.isEmpty()) for (int i = 0; i < THINGS.length; i++) things.add(thing(i, lies(i)));
                    boolean a = place(hole, stage, eyes), b = place(friend, by(), stage);
                    if (a && b && t > 40 || t > 300) {
                        hole.say("life.black_hole_tidy.tidy");
                        next();
                    }
                }
                case 1 -> {
                    stand(hole, stage, eyes);
                    stand(friend, by(), stage);
                    if (t > 40) {
                        hole.perform();
                        sound(SoundEvents.BEACON_DEACTIVATE, stage, 0.7f, 0.7f);
                        ball = prop(at(0, MOUTH, 0)).block(Blocks.BLACK_CONCRETE).size(0.05);
                        rim = prop(at(0, MOUTH, 0)).block(Blocks.MAGENTA_CONCRETE).size(0.05);
                        next();
                    }
                }
                case 2 -> swallow();
                default -> {
                    return stacked();
                }
            }
            return true;
        }

        private void swallow() {
            stand(hole, stage, eyes);
            int last = PULL + EACH * (THINGS.length - 1) + ROUND;
            double grown = Math.min(1, t / 14.0) * (t > last ? Math.max(0.05, 1 - (t - last) / 8.0) : 1);
            double beat = 1 + Math.sin(t * 0.5) * 0.07;
            ball.size(0.95 * grown * beat).turn(t * 14, 0, 0);
            rim.size(1.5 * grown, 0.09, 1.5 * grown).turn(-t * 20, 0, 16);
            puff(ParticleTypes.PORTAL, at(0, MOUTH - 0.4, 0), 4, 0.5, 0.6);
            for (int i = 0; i < THINGS.length; i++) {
                Prop prop = things.get(i);
                double k = (t - PULL - i * EACH) / (double) ROUND;
                if (k < 0 || prop.isRemoved()) continue;
                if (k >= 1) {
                    prop.discard();
                    sound(SoundEvents.ITEM_PICKUP, at(0, MOUTH, 0), 0.6f, 0.6f + i * 0.08f);
                    puff(ParticleTypes.WITCH, at(0, MOUTH, 0), 6, 0.2, 0);
                    continue;
                }
                double a = Math.toRadians(LIES[i][0]) + k * k * Math.PI * 4, far = LIES[i][1] * (1 - k * k);
                Vec3 where = at(Math.cos(a) * far, 0.25 + (MOUTH - 0.25) * Math.min(1, k * 2.5) + Math.sin(k * Math.PI) * 0.5, Math.sin(a) * far);
                prop.to(where).size((THINGS[i] instanceof net.minecraft.world.level.block.Block ? 0.5 : 1.3) * (1 - Math.max(0, k - 0.7) * 2.5)).turn(t * 23 + i * 40, t * 9, 0);
                if (t % 2 == 0) puff(ParticleTypes.END_ROD, where, 1, 0, 0);
            }
            // The friend walks in too close and goes round once.
            int caught = 34, around = 44;
            Vec3 from = by();
            double start = Math.atan2(from.z - stage.z, from.x - stage.x), out = from.distanceTo(stage);
            if (t < caught) stand(friend, from, stage);
            else if (t < caught + around) {
                double k = (t - caught) / (double) around, a = start + ease(k) * Math.PI * 2, far = out - Math.sin(k * Math.PI) * 1.1;
                friend.loop("roll");
                friend.hold(at(Math.cos(a) * far, Math.sin(k * Math.PI) * 1.1, Math.sin(a) * far), (float) Math.toDegrees(a));
                if (t == caught + 6) friend.say("life.black_hole_tidy.caught");
            } else {
                friend.loop("");
                stand(friend, from, stage);
            }
            // It unfolds about when the ball is gone.
            if (t > last + 14) {
                ball.discard();
                rim.discard();
                things.clear();
                next();
            }
        }

        private boolean stacked() {
            Vec3 where = at(0, 0, -1.7);
            stand(hole, stage, t < 24 || t > 66 ? eyes : where);
            stand(friend, by(), where);
            if (t == 4) {
                hole.act("gulp");
                sound(SoundEvents.PLAYER_BURP, stage, 0.5f, 1.3f);
                puff(ParticleTypes.POOF, where.add(0, 0.3, 0), 10, 0.3, 0.05);
            }
            // One on the other, two ticks apart, each out of its mouth.
            int i = (t - 12) / 4;
            if (t >= 12 && (t - 12) % 4 == 0 && i < THINGS.length) {
                double high = i == 0 ? 0.3 : i == 1 ? 0.85 : 1.12 + (i - 2) * 0.46 + 0.1;
                things.add(thing(i, where.add((i % 2 == 0 ? 0.03 : -0.03), high, 0)));
                puff(ParticleTypes.POOF, where.add(0, high, 0), 3, 0.15, 0.01);
                sound(SoundEvents.ITEM_FRAME_ADD_ITEM, where, 0.7f, 0.7f + i * 0.1f);
            }
            if (t == 66) {
                hole.say("life.black_hole_tidy.proud");
                hole.act("bow");
            }
            if (t == 80) friend.act("clap");
            return t < 140;
        }
    }
}
