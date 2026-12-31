package com.killclaude.dev;

import static com.killclaude.dev.LifeGameTests.check;

import com.killclaude.KillClaude;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.life.Activity;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Meadow;
import com.killclaude.ranch.play.PlaySpots;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the pets do on the trampolines and the sparring stage, each played to its end. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LifeYardsGameTests {
    private LifeYardsGameTests() {}

    /** Every mat has had a turn by several, one came near the top of its bounces, and everybody is let go. */
    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_life_yards_1")
    public static void lifeTrampolineOneMat(GameTestHelper helper) {
        trampoline(helper, 1, 4);
    }

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_life_yards_2")
    public static void lifeTrampolineTwoMats(GameTestHelper helper) {
        trampoline(helper, 3, 5);
    }

    private static void trampoline(GameTestHelper helper, int built, int jumpers) {
        Set<HomePet> high = new HashSet<>();
        play(helper, "trampoline", built, 1300, meadow -> {
            double mat = meadow.world(PlaySpots.of(Building.TRAMPOLINE, built, PlaySpots.Place.BOUNCE).getFirst().feet()).y;
            // The others may be up there on something else.
            meadow.going().stream().filter(one -> one.id().equals("trampoline")).forEach(one -> one.cast().forEach(pet -> {
                if (pet.getY() > mat + 4) high.add(pet);
            }));
        }, meadow -> check(helper, high.size() == jumpers, high.size() + " went high, of " + jumpers));
    }

    /** It gets to the end of the high board, stays there a good while, falls, goes nearly as high again, and is down and done. */
    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_life_yards_3")
    public static void lifeSpringboardJumps(GameTestHelper helper) {
        int[] waited = {0};
        boolean[] low = {false, false};
        play(helper, "springboard", 3, 1000, meadow -> {
            Vec3 edge = meadow.world(PlaySpots.of(Building.TRAMPOLINE, 3, PlaySpots.Place.EDGE).getLast().feet());
            for (HomePet pet : meadow.pets()) {
                if (pet.propped() && pet.position().distanceTo(edge) < 0.95) waited[0]++;
                if (waited[0] > 100 && !pet.loop().isEmpty() && pet.loop().equals("roll") && pet.getY() < edge.y - 8) low[0] = true;
                if (low[0] && pet.leaping() && pet.getY() > edge.y - 2) low[1] = true;
            }
        }, meadow -> {
            check(helper, waited[0] > 180, "it stood at the end for " + waited[0] + " ticks");
            check(helper, low[0] && low[1], "it fell: " + low[0] + ", and went up again: " + low[1]);
        });
    }

    /** The count goes to three, the winner rides on two heads, and it is over by itself. */
    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_life_yards_4")
    public static void lifeBoutIsWon(GameTestHelper helper) {
        bout(helper, 3);
    }

    /** On the bare mat of level 1, with a crowd that stands. */
    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_life_yards_5")
    public static void lifeBoutOnTheMat(GameTestHelper helper) {
        bout(helper, 1);
    }

    private static void bout(GameTestHelper helper, int built) {
        Set<String> said = new HashSet<>();
        int[] carried = {0};
        play(helper, "bout", built, 1100, meadow -> {
            double ring = meadow.world(PlaySpots.of(Building.SPARRING_STAGE, built, PlaySpots.Place.FIGHTER).getFirst().feet()).y;
            for (HomePet pet : meadow.pets()) {
                if (pet.says().getContents() instanceof TranslatableContents line) said.add(line.getKey());
                if (Math.abs(pet.getY() - ring - 0.75) < 0.05 && pet.loop().equals("cheer")
                        && meadow.pets().stream().filter(under -> under.loop().equals("haul") && under.from(pet.position()) < 0.5).count() == 2) carried[0]++;
            }
        }, meadow -> {
            check(helper, said.contains("killclaude.ranch.life.bout.count.3"), "nobody counted to three: " + said);
            check(helper, carried[0] > 80, "the winner was carried for " + carried[0] + " ticks");
        });
    }

    /** Sixteen pets at home, begin it, watch every tick of it, and it has to be over by itself with everybody let go. */
    private static void play(GameTestHelper helper, String id, int built, int most, Consumer<Meadow> each, Consumer<Meadow> then) {
        ServerLevel level = LifeGameTests.ranch(helper);
        ServerPlayer player = LifeGameTests.player(level, 34);
        Meadow meadow = LifeGameTests.meadow(level, built);
        List<ServerPlayer> here = List.of(player);
        LifeGameTests.until(helper, meadow, here, 10, () -> meadow.ticks() > 3, "", () -> {
            check(helper, meadow.force(id), id + " doesn't begin");
            Activity activity = meadow.going().stream().filter(one -> one.id().equals(id)).findFirst().orElseThrow();
            List<HomePet> cast = activity.cast();
            LifeGameTests.until(helper, meadow, here, most, () -> {
                each.accept(meadow);
                return activity.over();
            }, id + " was not over after " + most + " ticks", () -> {
                then.accept(meadow);
                for (HomePet pet : cast) {
                    check(helper, !pet.propped() && !pet.leaping() && pet.loop().isEmpty(), id + " left " + pet.one().key() + " as it was");
                    Vec3 at = meadow.local(pet.position()).subtract(HubRanch.MIDDLE);
                    check(helper, at.y < 0.6, id + " left " + pet.one().key() + " at " + at);
                }
                meadow.close();
                TestKit.leave(player);
                helper.succeed();
            });
        });
    }
}
