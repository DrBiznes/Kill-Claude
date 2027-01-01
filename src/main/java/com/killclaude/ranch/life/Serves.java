package com.killclaude.ranch.life;

import com.killclaude.subagent.SubagentKind;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A friend serves and a parry returns it with its shield, faster and faster. Then the friend serves a bale of hay, and that comes back as well. */
final class Serves implements Idea {
    private static final Vec3 STAGE = new Vec3(8.5, 0, 3.8);
    /** How far each stands from the middle. */
    private static final double SIDE = 1.9;
    /** Ticks of each way: a serve and a return in turn. */
    private static final int[] FLIGHTS = {18, 16, 15, 14, 12, 11, 10, 9, 8, 7, 7, 6, 6, 6};

    @Override
    public String id() {
        return "serves";
    }

    @Override
    public int weight(Meadow meadow) {
        return 7;
    }

    @Override
    public int rest() {
        return 1200;
    }

    @Override
    public View view() {
        return Stunt.look(STAGE.add(0, 1.9, -3.9), STAGE.add(0, 0.7, 0));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        HomePet parry = Stunt.one(free, SubagentKind.PARRY);
        if (parry == null || free.size() < 2) return null;
        return new Running(meadow, parry, free.getFirst() == parry ? free.get(1) : free.getFirst());
    }

    private static final class Running extends Stunt {
        private static final double BALE = 0.95;

        private final HomePet parry, friend;
        private Prop ball, bale, pane;
        private int way, since, paneSince;

        Running(Meadow meadow, HomePet parry, HomePet friend) {
            super(meadow, STAGE);
            this.parry = parry;
            this.friend = friend;
            join(parry);
            join(friend);
        }

        private Vec3 server() {
            return at(SIDE, 0, 0);
        }

        private Vec3 keeper() {
            return at(-SIDE, 0, 0);
        }

        /** Where a ball is met, before each of them. */
        private Vec3 hand(boolean keeper) {
            return keeper ? at(-SIDE + 0.62, 0.55, 0) : at(SIDE - 0.55, 0.62, 0);
        }

        private void both() {
            stand(parry, keeper(), stage);
            stand(friend, server(), stage);
        }

        /** The hexagons, for the moment it counts. */
        private void pane() {
            if (pane == null) return;
            if (++paneSince > 7) {
                pane.discard();
                pane = null;
                return;
            }
            double size = 0.62 * Math.min(1, 0.7 + paneSince * 0.15);
            pane.to(at(-SIDE + 0.55, 0.5 - 0.81 * size, 0)).turn(-90, 0, 0).size(size);
        }

        private void guard() {
            parry.act("parry");
            if (pane == null) pane = prop(keeper()).shape("shield", parry);
            paneSince = 0;
        }

        private void clang(Vec3 where, float pitch) {
            sound(SoundEvents.SHIELD_BLOCK, where, 0.6f, pitch);
            sound(SoundEvents.AMETHYST_BLOCK_HIT, where, 0.7f, pitch);
            puff(ParticleTypes.CRIT, where, 8, 0.1, 0.3);
        }

        @Override
        protected boolean play() {
            pane();
            switch (scene) {
                case 0 -> {
                    boolean a = place(parry, keeper(), stage), b = place(friend, server(), stage);
                    if (a && b || t > 300) {
                        // A line on the grass between them.
                        prop(at(0, 0.02, 0)).block(Blocks.WHITE_CONCRETE).size(0.1, 0.03, 2.2);
                        parry.act("bow");
                        next();
                    }
                }
                case 1 -> {
                    both();
                    if (t == 20) {
                        ball = prop(hand(false)).model("ranch_ball").size(0.62);
                        friend.say("life.serves.serve");
                    }
                    if (t > 20) ball.to(hand(false).add(0, -0.22 + Math.abs(Math.sin((t - 20) * 0.22)) * 0.3, 0));
                    if (t >= 62) next();
                }
                case 2 -> rally();
                case 3 -> fetchBale();
                case 4 -> big();
                default -> {
                    return under();
                }
            }
            return true;
        }

        private void rally() {
            both();
            int ticks = FLIGHTS[way];
            boolean serve = way % 2 == 0;
            if (since++ == 0) {
                if (serve) friend.act(way == 0 ? "throw" : "punch");
                sound(SoundEvents.SLIME_BLOCK_HIT, hand(!serve), 0.5f, 1 + way * 0.05f);
            }
            if (serve && since == Math.max(1, ticks - 3)) guard();
            Vec3 to = hand(serve);
            ball.to(Chore.bow(hand(!serve), to, 0.25 + ticks * 0.05, since / (double) ticks).add(0, -0.22, 0)).turn(0, (serve ? -1 : 1) * age * 24, 0);
            if (since < ticks) return;
            if (serve) clang(to, 0.9f + way * 0.05f);
            since = 0;
            way++;
            if (way == 5) parry.say("life.serves.returned");
            if (way < FLIGHTS.length) return;
            // The last one is too quick for whoever served it.
            friend.act("hurt");
            ball.discard();
            puff(ParticleTypes.POOF, to, 8, 0.15, 0.03);
            sound(SoundEvents.WOOL_HIT, to, 0.8f, 0.7f);
            next();
        }

        /** Off it goes, and comes back with something bigger. */
        private void fetchBale() {
            stand(parry, keeper(), stage);
            Vec3 away = at(SIDE + 1.6, 0, -0.9);
            if (t < 26) {
                stand(friend, server(), stage);
                if (t == 12) friend.act("no");
            } else if (t < 60) friend.gone(away, HomePet.RUN);
            else {
                double k = ease((t - 64) / 34.0);
                stand(friend, away.lerp(server(), k), k < 1 ? stage : keeper());
                if (t == 60) {
                    bale = prop(friend.position()).block(Blocks.HAY_BLOCK).size(BALE);
                    puff(ParticleTypes.POOF, onHead(), 10, 0.4, 0.02);
                    sound(SoundEvents.GRASS_PLACE, away, 0.8f, 0.7f);
                    friend.loop("haul");
                }
                bale.to(onHead().add(0, Math.abs(Math.sin(t * 0.3)) * 0.05, 0));
                if (t == 66) parry.act("shrug");
                if (t == 104) friend.say("life.serves.bale");
                if (t >= 140) next();
            }
        }

        /** Where the bale is on the server's head. */
        private Vec3 onHead() {
            return friend.position().add(0, 0.72 + BALE / 2, 0);
        }

        private void big() {
            both();
            int go = 6, there = go + 24, holds = there + 16, back = holds + 24;
            Vec3 met = at(-SIDE + 0.65 + BALE / 2, 0.62, 0), down = server().add(0, BALE / 2, 0), edge = met.add(-BALE / 2, 0, 0);
            if (t == 1) {
                friend.loop("");
                friend.act("heave");
            }
            if (t == there - 4) guard();
            // It holds against it for a moment, and the pane with it.
            if (t > there - 4 && t < holds) paneSince = Math.min(paneSince, 4);
            if (t <= go) bale.to(onHead());
            else if (t <= there) bale.to(Chore.bow(onHead(), met, 1.5, (t - go) / 24.0)).turn(0, 0, (t - go) * 7.5);
            else if (t <= holds) {
                bale.to(met.add(Math.sin(t * 2.4) * 0.03, 0, 0)).turn(0, 0, 180);
                if (t % 3 == 0) puff(ParticleTypes.CRIT, edge, 3, 0.15, 0.1);
            } else bale.to(Chore.bow(met, down, 1.8, (t - holds) / 24.0)).turn(0, 0, 180 - (t - holds) * 7.5);
            if (t == there) {
                clang(edge, 0.6f);
                sound(SoundEvents.GRASS_BREAK, met, 0.9f, 0.6f);
            }
            if (t == holds) {
                parry.act("parry_catch");
                clang(edge, 1.4f);
            }
            if (t == holds + 6) friend.act("no");
            if (t < back) return;
            // Under it altogether.
            friend.setInvisible(true);
            straw(down, 50, 0.45);
            sound(SoundEvents.GRASS_BREAK, down, 1, 0.6f);
            next();
        }

        private void straw(Vec3 where, int count, double wide) {
            puff(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.HAY_BLOCK.defaultBlockState()), where, count, wide, 0.12);
        }

        /** It looks out at the top, and says whose point that was. */
        private boolean under() {
            stand(parry, keeper(), stage);
            stand(friend, server().add(0, t < 24 ? 0 : 0.42, 0), stage);
            double flat = Math.max(0, 6 - t) * 0.03;
            bale.to(server().add(0, 0.35, 0)).size(1.15 + flat, 0.7 - flat, 1.15 + flat).turn(0, 0, 0);
            if (t == 24) {
                friend.setInvisible(false);
                friend.loop("sit");
                straw(server().add(0, 0.8, 0), 16, 0.3);
                sound(SoundEvents.GRASS_BREAK, server(), 0.8f, 1.3f);
            }
            if (t == 44) friend.say("life.serves.under");
            if (t == 70) {
                parry.act("bow");
                friend.act("clap");
            }
            return t < 120;
        }
    }
}
