package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KillClaude;
import com.killclaude.meta.Profiles;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.life.Activity;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Idea;
import com.killclaude.ranch.life.Ideas;
import com.killclaude.ranch.life.Meadow;
import com.killclaude.ranch.life.Meadows;
import com.killclaude.ranch.life.Moves;
import com.killclaude.ranch.life.Prop;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.RanchStation;
import com.killclaude.world.Playground;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * What the pets do at home, one thing after the other, each from where its idea says it is seen best (docs/dev/PLAYGROUND.md). KC_LIFE names the
 * ideas, with commas: all of them without it. moves0, moves1 and so on show eight animations each instead, and props what they hold. KC_LIFE_TICKS says how long each is watched, 200 without it.
 */
final class LifeScript {
    private LifeScript() {}

    static void life(Map<String, PlacedButton> buttons) {
        String named = System.getenv("KC_LIFE"), long_ = System.getenv("KC_LIFE_TICKS");
        List<Idea> ideas = new ArrayList<>();
        if (named == null || named.isBlank()) ideas.addAll(Ideas.all());
        else for (String id : named.split(",")) {
            Idea idea = id.equals("props") ? new Things() : id.startsWith("moves") ? new Parade(Integer.parseInt(id.substring(5))) : Ideas.get(id.strip());
            if (idea == null) then(0, p -> check("there is an idea " + id, false, Ideas.all().stream().map(Idea::id).toList().toString()));
            else ideas.add(idea);
        }
        int ticks = long_ == null ? 200 : Integer.parseInt(long_);
        then(40, p -> {
            for (Building one : Building.values()) if (one.boost() != null) Profiles.change(p, Built.PART, built -> built.at(one, Building.TOP));
            RanchStation.go(p, 20, true, there -> {});
        });
        // The hub is still being made when the robot is the first to go there.
        RunScripts.until("the ranch", 1600, p -> meadow(p) != null);
        then(60, p -> {
            // The same light for everything.
            p.server.overworld().setDayTime(6000);
            p.setGameMode(GameType.SPECTATOR);
            Minecraft.getInstance().options.hideGui = true;
        });
        for (Idea idea : ideas) {
            then(30, p -> {
                p.server.overworld().setDayTime(6000);
                look(p, idea.view());
            });
            then(ticks, p -> {
                Meadow meadow = meadow(p);
                PlaygroundSelfTest.closeUp = true;
                check("begins: " + idea.id(), meadow != null && begin(meadow, idea), "after picture " + PlaygroundSelfTest.pictures);
            });
            then(5, p -> {
                Meadow meadow = meadow(p);
                KillClaude.LOGGER.info("[selftest] {} until picture {}, still on: {}, a tick of the ranch costs {} ms, of the server {} ms", idea.id(), PlaygroundSelfTest.pictures,
                        meadow.going().stream().anyMatch(one -> one.id().equals(idea.id())), String.format("%.3f", meadow.cost()), String.format("%.2f", p.server.getAverageTickTimeNanos() / 1.0e6));
                PlaygroundSelfTest.closeUp = false;
                meadow.stopAll();
            });
        }
        then(60, p -> {
            Minecraft.getInstance().options.hideGui = false;
            Playground.enter(p);
        });
        then(5, p -> check("the ranch is closed", Meadows.all().isEmpty(), Meadows.all().size() + " are open"));
    }

    private static Meadow meadow(ServerPlayer p) {
        return Meadows.of(p.serverLevel());
    }

    private static void look(ServerPlayer p, Idea.View view) {
        Meadow meadow = meadow(p);
        if (meadow == null) return;
        Vec3 eyes = meadow.world(view.eyes()), d = view.at().subtract(view.eyes());
        p.teleportTo(p.serverLevel(), eyes.x, eyes.y - p.getEyeHeight(), eyes.z, Set.of(), (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
    }

    private static boolean begin(Meadow meadow, Idea idea) {
        if (Ideas.get(idea.id()) != null) return meadow.force(idea.id());
        meadow.stopAll();
        return meadow.start(idea, meadow.idle(pet -> true));
    }

    /** Eight of them in two rows, each with another animation. */
    private record Parade(int page) implements Idea {
        private static final List<String> LOOPS = List.of("float", "swim", "dance", "dance_spin", "sing", "stir", "pour", "knead", "fish", "steer", "sit", "haul", "cheer", "guard", "flail", "roll",
                "doze", "hide", "march", "climb", "balance", "sneak");

        @Override
        public String id() {
            return "moves" + page;
        }

        @Override
        public View view() {
            return new View(HubRanch.MIDDLE.add(-7, 1.9, 4), HubRanch.MIDDLE.add(-7, 0.6, 0));
        }

        @Override
        public Activity begin(Meadow meadow, List<HomePet> free) {
            List<String> all = new ArrayList<>(LOOPS);
            all.addAll(Moves.ONCE);
            List<String> mine = all.subList(Math.min(all.size(), page * 8), Math.min(all.size(), page * 8 + 8));
            KillClaude.LOGGER.info("[selftest] moves, from the left, the front row first: {}", mine);
            return new Activity(meadow) {
                {
                    free.stream().limit(mine.size()).forEach(this::join);
                }

                @Override
                protected boolean tick() {
                    for (int i = 0; i < cast.size(); i++) {
                        HomePet pet = cast.get(i);
                        // Seen from the side a little, so that forwards and backwards can be told apart.
                        pet.hold(meadow.world(HubRanch.MIDDLE.add((i % 4 - 1.5) * 1.5 - 7, 0, 1 - i / 4 * 1.8)), 30);
                        if (LOOPS.contains(mine.get(i))) pet.loop(mine.get(i));
                        else if (age % 40 == 5) pet.act(mine.get(i));
                    }
                    return true;
                }
            };
        }
    }

    /** Each of the models they play and work with, held as it is meant to be. From the left: drum, tie, guitar, rod, cup, then behind them the ball, crates, the roof's patch and the banner. */
    private record Things() implements Idea {
        @Override
        public String id() {
            return "props";
        }

        @Override
        public View view() {
            return new View(HubRanch.MIDDLE.add(-7, 2.4, 4.6), HubRanch.MIDDLE.add(-7, 0.6, 0));
        }

        @Override
        public Activity begin(Meadow meadow, List<HomePet> free) {
            return new Activity(meadow) {
                private final Prop drum, tie, guitar, rod, cup, ball, patch, banner;
                private final List<Prop> crates = new ArrayList<>();

                {
                    free.stream().limit(10).forEach(this::join);
                    drum = thing("ranch_drum").loop("beat");
                    tie = thing("ranch_referee");
                    guitar = thing("ranch_guitar").loop("strum");
                    rod = thing("ranch_rod");
                    cup = thing("ranch_cup");
                    ball = thing("ranch_ball").to(at(-3.4, -1.6));
                    for (int i = 1; i <= 3; i++) crates.add(thing("ranch_crate").load(i));
                    patch = thing("ranch_roof_patch").to(at(-4.6, 0.4));
                    banner = thing("ranch_banner").loop("wave");
                }

                private Vec3 at(double x, double z) {
                    return meadow.world(HubRanch.MIDDLE.add(x - 7, 0, z));
                }

                private Prop thing(String model) {
                    return prop(at(0, 0)).model(model);
                }

                @Override
                protected boolean tick() {
                    if (cast.size() < 10) return false;
                    String[] loops = {"march", "", "dance", "fish", "cheer", "haul", "haul", "haul", "march", "march"};
                    for (int i = 0; i < 10; i++) {
                        HomePet pet = cast.get(i);
                        pet.hold(i < 5 ? at((i - 2) * 1.35 + (i == 4 ? 1 : 0), 1.2) : i < 8 ? at((i - 7) * 1.1 - 0.4, -1.4) : at(1.9 + (i - 8) * 1.52, -1.4), i == 3 ? -80 : 30);
                        pet.loop(loops[i]);
                    }
                    if (age % 40 == 10) {
                        tie.play("blow");
                        cast.get(1).act("whistle");
                        patch.play("nailed");
                    }
                    rod.loop(age % 80 < 40 ? "idle" : "bite");
                    drum.held(cast.get(0), 0.6, 0.05, 0, 0, 0);
                    tie.held(cast.get(1), 0.32, 0.36, 0, 0, 0);
                    guitar.held(cast.get(2), 0.42, 0.36, -76, 0, 38);
                    rod.held(cast.get(3), 0.42, 0.2, 0, 35, 0);
                    rod.line(rod.position().add(Vec3.directionFromRotation(0, -80).scale(1.2)).with(net.minecraft.core.Direction.Axis.Y, at(0, 0).y + 0.1));
                    cup.held(cast.get(4), 0, 0.95, 0, 0, 0);
                    for (int i = 0; i < 3; i++) crates.get(i).held(cast.get(5 + i), 0, 0.95, 0, 0, 0);
                    banner.to(cast.get(8).position().add(cast.get(9).position()).scale(0.5).add(0, 0.3, 0)).turn(30, 0, 0);
                    return true;
                }
            };
        }
    }
}
