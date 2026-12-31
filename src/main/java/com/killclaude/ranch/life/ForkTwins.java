package com.killclaude.ranch.life;

import com.killclaude.subagent.SubagentKind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** A fork splits into three: two others play its copies and do what it does half a beat later, faster and faster, until one gets it wrong. */
final class ForkTwins implements Idea {
    /** What it shows them, and how long until the next: it gets quicker. */
    private static final String[] POSES = {"wave", "clap", "flip", "shake", "duck", "twist"};
    private static final int[] BEATS = {34, 28, 22, 18, 14, 14};
    /** A copy does it this much later, and the second copy twice this. */
    private static final int LATE = 6;
    private static final Vec3 STAGE = new Vec3(-7, 0, 0);

    @Override
    public String id() {
        return "fork_twins";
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
        return Stunt.look(new Vec3(-7, 1.7, -2.8), new Vec3(-7, 0.5, 0.3));
    }

    @Override
    public Activity begin(Meadow meadow, List<HomePet> free) {
        HomePet fork = Stunt.one(free, SubagentKind.FORK);
        if (fork == null) return null;
        List<HomePet> others = new ArrayList<>(free);
        others.remove(fork);
        if (others.size() < 2) return null;
        // Copies ought to look like it, or at least like each other: other forks first, then two of one kind.
        others.sort(Comparator.comparingInt((HomePet pet) -> pet.kind() == SubagentKind.FORK ? 0 : 1));
        HomePet left = others.get(0);
        HomePet right = others.stream().filter(pet -> pet != left && pet.kind() == left.kind()).findFirst().orElse(others.get(1));
        Running made = new Running(meadow, fork, left, right);
        return made.hold("west") ? made : null;
    }

    private static final class Running extends Stunt {
        private final HomePet fork, left, right;
        private int beat, since;

        Running(Meadow meadow, HomePet fork, HomePet left, HomePet right) {
            super(meadow, STAGE);
            this.fork = fork;
            this.left = left;
            this.right = right;
            join(fork);
            join(left);
            join(right);
        }

        /** Towards whoever looks: the view is on the north side. */
        private void line() {
            stand(fork, stage, at(0, 0, -9));
            stand(left, at(1.6, 0, 0.7), at(1.6, 0, -9));
            stand(right, at(-1.6, 0, 0.7), at(-1.6, 0, -9));
        }

        @Override
        protected boolean play() {
            switch (scene) {
                case 0 -> {
                    boolean a = place(fork, stage, at(0, 0, -9));
                    boolean b = place(left, at(2.2, 0, 2.6), stage), c = place(right, at(-2.2, 0, 2.6), stage);
                    if (a && b && c || t > 300) {
                        fork.say("life.fork_twins.split");
                        fork.perform();
                        next();
                    }
                }
                case 1 -> {
                    stand(fork, stage, at(0, 0, -9));
                    if (t < 14) break;
                    if (t == 14) {
                        puff(ParticleTypes.POOF, at(0, 0.5, 0), 20, 0.4, 0.05);
                        sound(SoundEvents.CHICKEN_EGG, stage, 0.7f, 0.8f);
                        for (int side : new int[] {1, -1}) {
                            HomePet copy = side > 0 ? left : right;
                            copy.pop(at(0, 0, 0.1));
                            copy.leap(at(side * 1.6, 0, 0.7), 1.2, 14, null);
                        }
                        break;
                    }
                    if (t < 32) break;
                    line();
                    if (t == 75) left.say("life.fork_twins.copy");
                    if (t > 115) next();
                }
                case 2 -> {
                    line();
                    if (beat == POSES.length) {
                        next();
                        break;
                    }
                    if (since == 0) fork.act(POSES[beat]);
                    if (since == LATE) left.act(POSES[beat]);
                    if (since == 2 * LATE) right.act(POSES[beat]);
                    if (since == 0) sound(SoundEvents.NOTE_BLOCK_HAT.value(), stage, 0.6f, 0.9f + beat * 0.15f);
                    if (++since >= BEATS[beat] + LATE) {
                        since = 0;
                        beat++;
                        if (beat == 3) fork.say("life.fork_twins.faster");
                    }
                }
                case 3 -> {
                    // The last one: two bow, and one does something else altogether.
                    line();
                    if (t == 14) fork.act("bow");
                    if (t == 20) left.act("bow");
                    if (t == 26) {
                        right.act("trip");
                        sound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), right.position(), 0.6f, 0.8f);
                    }
                    if (t > 60) next();
                }
                case 4 -> {
                    stand(fork, stage, right.position());
                    stand(left, at(1.6, 0, 0.7), right.position());
                    stand(right, at(-1.6, 0, 0.7), at(-1.6, 0, -9));
                    if (t == 4) left.act("point");
                    if (t == 30) right.say("life.fork_twins.wrong");
                    if (t == 34) right.act("shrug");
                    if (t > 80) {
                        next();
                        fork.say("life.fork_twins.merge");
                    }
                }
                default -> {
                    line();
                    if (t == 30) {
                        fork.act("bow");
                        left.act("bow");
                        right.act("bow");
                    }
                    return t < 60;
                }
            }
            return true;
        }
    }
}
