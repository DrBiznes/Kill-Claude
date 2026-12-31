package com.killclaude.ranch.life;

import com.killclaude.subagent.SubagentKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.phys.Vec3;

/**
 * A sawblade chops firewood. A friend puts a log on the block, then throws one into the air, and holds the third over its own head and shuts its
 * eyes. Six neat halves lie on the pile in the end.
 */
final class Firewood implements Idea {
    private static final Vec3 STAGE = new Vec3(13, 0, -6.5);
    /** The upper side of the chopping block, and a log. */
    private static final double BLOCK = 0.55, LONG = 0.6, THICK = 0.36;

    @Override
    public String id() {
        return "firewood";
    }

    @Override
    public int weight(Meadow meadow) {
        return 7;
    }

    @Override
    public int rest() {
        return 1300;
    }

    @Override
    public View view() {
        return Stunt.look(STAGE.add(-0.3, 1.8, 3.8), STAGE.add(-0.1, 0.55, 0));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        HomePet saw = Stunt.one(free, SubagentKind.SAWBLADE);
        if (saw == null || free.size() < 2) return null;
        return new Running(meadow, saw, free.getFirst() == saw ? free.get(1) : free.getFirst());
    }

    private static final class Running extends Stunt {
        /** Ticks it curls up, until it is at the log, and of the way out and the way back. */
        private static final int CURL = 16, THERE = 7, OUT = 13, BACK = 14;

        private final HomePet saw, friend;
        private final Vec3 eyes;
        private final List<Prop> halves = new ArrayList<>();
        private Prop disc, log;
        private Vec3 cutAt = Vec3.ZERO;
        /** Which of the three logs it is. */
        private int n;

        Running(Meadow meadow, HomePet saw, HomePet friend) {
            super(meadow, STAGE);
            this.saw = saw;
            this.friend = friend;
            eyes = at(0, 0, 9);
            join(saw);
            join(friend);
        }

        private Vec3 left() {
            return at(-1.55, 0, 0);
        }

        /** Behind the block, and for the last log on top of it. */
        private Vec3 behind() {
            return n == 2 ? at(0, BLOCK, 0) : at(0.1, 0, -1);
        }

        /** Its place on the pile: three, two and one on top. */
        private Vec3 pile(int i) {
            int row = i < 3 ? 0 : i < 5 ? 1 : 2, in = i < 3 ? i : i < 5 ? i - 3 : 0;
            return at(0.95 + row * 0.17 + in * 0.34, 0.14 + row * 0.27, -1.1);
        }

        private static Vec3 over(Vec3 feet) {
            return feet.add(0, 0.8 + LONG / 2, 0);
        }

        @Override
        protected boolean play() {
            switch (scene) {
                case 0 -> {
                    boolean a = place(saw, left(), eyes), b = place(friend, behind(), eyes);
                    if (a && b || t > 300) {
                        prop(at(0, BLOCK / 2, 0)).block(Blocks.STRIPPED_SPRUCE_LOG).size(0.62, BLOCK, 0.62);
                        puff(ParticleTypes.POOF, at(0, 0.3, 0), 8, 0.3, 0.02);
                        saw.say("life.firewood.start");
                        next();
                    }
                }
                case 1 -> {
                    chop();
                    if (n > 2) {
                        n = 2;
                        next();
                    }
                }
                default -> {
                    stand(saw, left(), eyes);
                    stand(friend, at(0.25, 0, 0.75), t < 40 ? pile(1) : eyes);
                    if (t == 8) friend.act("point");
                    if (t == 14) friend.say("life.firewood.done");
                    if (t == 50) {
                        saw.act("bow");
                        friend.act("clap");
                    }
                    return t < 110;
                }
            }
            return true;
        }

        /** One log: it is brought, the saw goes through it and comes back, and its halves go onto the pile. */
        private void chop() {
            int go = n == 0 ? 50 : 44, cut = go + CURL + THERE;
            if (n == 2 && t == 1) friend.leap(behind(), 0.7, 12, null);
            boolean off = n == 2 && (t <= 13 || t >= cut + 44);
            if (!off) stand(friend, behind(), eyes);
            if (t == 14) {
                log = prop(over(behind())).block(Blocks.OAK_LOG).size(THICK, LONG, THICK);
                friend.act("up");
                sound(SoundEvents.WOOD_PLACE, behind(), 0.5f, 1.2f);
            }
            if (t > 14 && t < cut) carry(cut);
            if (n == 2 && t == 22) friend.say("life.firewood.brave");
            if (n == 2 && t == go) friend.loop("hide");
            blade(go);
            if (t == cut) cut();
            if (t > cut && t <= cut + 40) fall(t - cut);
            if (n == 2 && t == cut + 24) {
                friend.loop("");
                friend.act("shake");
            }
            if (n == 2 && t == cut + 44) friend.leap(at(0.25, 0, 0.75), 0.5, 12, null);
            if (t >= cut + 58) {
                n++;
                t = 0;
            }
        }

        /** Until it is cut: from its head onto the block, up into the air, or it stays right there. */
        private void carry(int cut) {
            Vec3 from = over(behind());
            if (n == 0) {
                Vec3 on = at(0, BLOCK + LONG / 2, 0);
                if (t == 26) friend.act("heave");
                log.to(t < 28 ? from : Chore.bow(from, on, 0.4, Math.min(1, (t - 28) / 8.0)));
                if (t == 36) sound(SoundEvents.WOOD_PLACE, on, 0.7f, 0.8f);
            } else if (n == 1) {
                int up = cut - 24;
                if (t == up - 3) friend.act("heave");
                // On its way down again it comes by just over the block.
                double k = Math.max(0, (t - up) / 24.0);
                log.to(Chore.bow(from, at(0, BLOCK + 0.45, 0), 1.5, k)).turn(0, 0, k * 360);
            } else log.to(from.add(0, Math.sin(t * 1.3) * 0.012, 0));
        }

        /** The saw: it curls up, goes out through the log, turns, and comes back round in front of everybody. */
        private void blade(int go) {
            int fly = t - go - CURL;
            if (t < go || fly > OUT + BACK) {
                stand(saw, left(), t < go ? eyes : stage);
                return;
            }
            stand(saw, left(), at(9, 0, 0));
            if (t == go) saw.perform();
            if (fly < 0) return;
            double high = (n == 0 ? BLOCK + LONG / 2 : n == 1 ? BLOCK + 0.45 : BLOCK + 0.8 + LONG / 2) - 0.02, hands = 0.4;
            if (fly == 0) {
                saw.setInvisible(true);
                disc = prop(left()).shape("saw", saw).size(0.85);
                sound(SoundEvents.UI_STONECUTTER_TAKE_RESULT, left(), 0.6f, 1.5f);
            }
            if (fly == OUT + BACK) {
                saw.setInvisible(false);
                disc.discard();
                disc = null;
                saw.act("spin");
                puff(ParticleTypes.POOF, left().add(0, 0.4, 0), 6, 0.2, 0.02);
                return;
            }
            // Out in a straight line, back in a bow round the front.
            double k = (fly - OUT) / (double) BACK;
            Vec3 middle = fly <= OUT ? at(-1.3 + 3.0 * fly / OUT, hands + (high - hands) * Math.min(1, fly / (double) THERE), 0) : at(1.7 - 3.0 * k, high + (hands - high) * k, Math.sin(k * Math.PI) * 1.1);
            // The model has its middle that far over its feet.
            disc.to(middle.add(0, -0.6875 * 0.85, 0));
            if (fly % 2 == 0) puff(ParticleTypes.CRIT, middle, 1, 0.1, 0.05);
        }

        private void cut() {
            cutAt = log.position();
            log.discard();
            log = null;
            puff(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STRIPPED_OAK_LOG.defaultBlockState()), cutAt, 26, 0.12, 0.12);
            puff(ParticleTypes.CRIT, cutAt, 8, 0.15, 0.25);
            sound(SoundEvents.AXE_STRIP, cutAt, 0.9f, 0.8f);
            sound(SoundEvents.WOOD_BREAK, cutAt, 0.7f, 1.1f);
            for (int i = 0; i < 2; i++) halves.add(prop(cutAt).block(Blocks.OAK_LOG).size(THICK / 2, LONG, THICK));
        }

        /** They fall apart to both sides, lie for a moment, and fly onto the pile one after the other. */
        private void fall(int since) {
            for (int i = 0; i < 2; i++) {
                int number = n * 2 + i, side = i == 0 ? -1 : 1, hop = since - 20 - i * 7;
                Prop half = halves.get(number);
                Vec3 lies = at(side * 0.62, 0.1, 0.42), place = pile(number);
                if (hop <= 0) {
                    double k = Math.min(1, since / 10.0);
                    half.to(Chore.bow(cutAt.add(side * 0.1, 0, 0), lies, 0.25, k)).turn(0, 0, -side * 90 * k);
                    if (since == 10 && i == 0) sound(SoundEvents.WOOD_FALL, lies, 0.8f, 0.9f);
                } else if (hop < 11) half.to(Chore.bow(lies, place, 1.0, hop / 11.0)).turn(0, hop * 16, -side * 90);
                else if (hop == 11) {
                    // On the pile they lie with an end to whoever looks.
                    half.block(Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z)).to(place).size(0.32, 0.26, LONG).turn(0, 0, 0);
                    sound(SoundEvents.WOOD_PLACE, place, 0.6f, 0.9f + number * 0.08f);
                }
            }
        }
    }
}
