package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Three leap onto one end of the seesaw at once, and whoever is on the other flies: a player who stands there, or a brave one of their own. A player
 * who comes down on it again throws the three up in turn, and so on.
 */
final class Fling implements Idea {
    static final Fling IT = new Fling();
    private static final int JUMPERS = 3, FLIGHTS = 3;

    private Fling() {}

    @Override
    public String id() {
        return "fling";
    }

    @Override
    public int weight(Meadow meadow) {
        return 6;
    }

    @Override
    public int rest() {
        return 900;
    }

    @Override
    public View view() {
        return new View(HubRanch.SEESAW.add(-0.6, 2.2, 5.6), HubRanch.SEESAW.add(0, 1.7, 0));
    }

    @Override
    public @Nullable Activity begin(Meadow meadow, List<HomePet> free) {
        boolean somebody = meadow.seesaw.stands() >= 0;
        // One alone throws nobody far, so they wait a while until three have time.
        if (free.size() < (!somebody ? JUMPERS + 1 : meadow.seesaw.patient() ? 1 : JUMPERS) || !meadow.open(Seesaw.PLACE)) return null;
        return new Running(meadow, free, somebody ? meadow.seesaw.stands() : 0, somebody);
    }

    private enum Phase { GATHER, COUNT, JUMP, FLIGHT, UP }

    private static final class Running extends Activity {
        /** The end where whoever flies stands. */
        private final int target;
        private final @Nullable HomePet brave;
        private final List<HomePet> jumpers = new ArrayList<>();
        private Phase phase = Phase.GATHER;
        private int since, flights;
        private boolean lands;

        Running(Meadow meadow, List<HomePet> free, int target, boolean somebody) {
            super(meadow);
            hold(Seesaw.PLACE);
            this.target = target;
            for (int i = 0; i < JUMPERS && i < free.size(); i++) jumpers.add(free.get(i));
            brave = somebody ? null : free.get(JUMPERS);
            jumpers.forEach(this::join);
            if (brave != null) join(brave);
        }

        private int other() {
            return 1 - target;
        }

        private double side() {
            return other() == 0 ? -1 : 1;
        }

        /** Where each takes a run from. */
        private Vec3 start(int i) {
            return meadow.seesaw.at().add(side() * (1.2 + i * 0.95), 0, 2.2);
        }

        /** Side by side on the plank. */
        private Vec3 on(int i, Vec3 end) {
            return end.add(side() * (0.2 - i * 0.62), i * 0.02, 0);
        }

        private void turnTo(Phase next) {
            phase = next;
            since = 0;
        }

        @Override
        protected boolean tick() {
            Seesaw seesaw = meadow.seesaw;
            Toy toy = seesaw.toy();
            if (toy == null || age > 1500) return false;
            since++;
            switch (phase) {
                case GATHER -> {
                    boolean all = true;
                    for (int i = 0; i < jumpers.size(); i++) {
                        HomePet pet = jumpers.get(i);
                        if (pet.gone(start(i), HomePet.RUN)) pet.turn(seesaw.at().add(side() * 1.5, 0, 0), 24);
                        else all = false;
                    }
                    if (brave != null && !brave.isPassenger()) {
                        if (brave.gone(seesaw.beside(target), HomePet.RUN)) brave.sit(toy, target);
                        all = false;
                    }
                    if (brave != null && brave.isPassenger()) brave.facing(target == 0 ? -90 : 90);
                    if (all && since > 10 || since > 400) {
                        jumpers.getFirst().say(brave != null || flights > 0 ? "life.fling.count" : "life.fling.you");
                        turnTo(Phase.COUNT);
                    }
                }
                case COUNT -> {
                    // One hop each: one, two, three.
                    for (int i = 0; i < jumpers.size(); i++) if (since == 12 + i * 9) jumpers.get(i).hop(0.3);
                    if (since < 48) break;
                    lands = false;
                    for (int i = 0; i < jumpers.size(); i++) {
                        jumpers.get(i).loop("cheer");
                        jumpers.get(i).leap(on(i, seesaw.raised(other())), 3.2 - i * 0.2, 26, one -> lands = true);
                    }
                    turnTo(Phase.JUMP);
                }
                case JUMP, UP -> {
                    if (lands) slam();
                    else if (since > 60) return false;
                }
                case FLIGHT -> {
                    seesaw.load(other());
                    for (int i = 0; i < jumpers.size(); i++) jumpers.get(i).hold(on(i, seesaw.end(other())), side() > 0 ? 90 : -90);
                    // They are back, and now it is the other way round.
                    if (brave == null && seesaw.landed() == target && since > 10 && flights < FLIGHTS) {
                        lands = false;
                        for (int i = 0; i < jumpers.size(); i++) {
                            jumpers.get(i).loop("flail");
                            jumpers.get(i).leap(on(i, seesaw.raised(other())), 3.6 + i * 0.35, 28, one -> lands = true);
                        }
                        turnTo(Phase.UP);
                    } else if (since > 95) {
                        jumpers.getFirst().say(flights == 0 ? "life.fling.missed" : "life.fling.done");
                        return false;
                    }
                }
            }
            return true;
        }

        private void slam() {
            Seesaw seesaw = meadow.seesaw;
            turnTo(Phase.FLIGHT);
            jumpers.forEach(pet -> {
                pet.loop("cheer");
                pet.puff(2);
            });
            boolean flies = seesaw.slam(other(), jumpers.size()) != null;
            if (brave != null) {
                flies = true;
                brave.loop("flail");
                brave.say("life.fling.up");
                brave.leap(seesaw.beside(target).add(-side() * 0.9, 0, 0.4), 7, 50, one -> {
                    one.loop("");
                    one.puff(5);
                    one.act("trip");
                });
            }
            if (flies) flights++;
        }

        @Override
        protected boolean without(HomePet gone) {
            return false;
        }
    }
}
