package com.killclaude.dev;

import static com.killclaude.dev.LifeGameTests.check;
import static com.killclaude.dev.LifeGameTests.meadow;
import static com.killclaude.dev.LifeGameTests.player;
import static com.killclaude.dev.LifeGameTests.ranch;
import static com.killclaude.dev.LifeGameTests.until;

import com.killclaude.KillClaude;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Meadow;
import com.killclaude.ranch.life.Prop;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The games in the pool and on the train, each played to its end. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LifeWatersGameTests {
    private LifeWatersGameTests() {}

    /** What was seen of those who played, while they played. */
    private static final class Seen {
        final Set<HomePet> cast = new HashSet<>();
        final Map<HomePet, String> loops = new HashMap<>();
        /** How often anybody began each loop. */
        final Map<String, Integer> began = new HashMap<>();
        double highest = -100;
        boolean props, again;
        HomePet rolled;
        int ticks;

        int began(String loop) {
            return began.getOrDefault(loop, 0);
        }
    }

    @FunctionalInterface
    private interface Then {
        void check(Seen seen);
    }

    /** Forces it on a ranch with everything at that level, watches it until it is over by itself, within so many ticks, and then asks. */
    private static void play(GameTestHelper helper, String id, int built, int most, Then then) {
        ServerLevel level = ranch(helper);
        ServerPlayer a = player(level, 16);
        Meadow meadow = meadow(level, built);
        until(helper, meadow, List.of(a), 10, () -> meadow.ticks() > 3, "", () -> {
            check(helper, meadow.force(id), id + " doesn't begin");
            Seen seen = new Seen();
            until(helper, meadow, List.of(a), most, () -> {
                var now = meadow.going().stream().filter(one -> one.id().equals(id)).findFirst().orElse(null);
                if (now == null) return true;
                seen.ticks++;
                for (HomePet pet : now.cast()) {
                    seen.cast.add(pet);
                    seen.highest = Math.max(seen.highest, meadow.local(pet.position()).y - HubRanch.MIDDLE.y);
                    String loop = pet.loop(), was = seen.loops.put(pet, loop);
                    if (loop.equals(was) || loop.isEmpty()) continue;
                    seen.began.merge(loop, 1, Integer::sum);
                    if (loop.equals("roll")) seen.rolled = pet;
                    else if (pet == seen.rolled && loop.equals("sit")) seen.again = true;
                }
                seen.props |= !level.getEntitiesOfClass(Prop.class, AABB.ofSize(meadow.world(HubRanch.MIDDLE), 100, 60, 100)).isEmpty();
                return false;
            }, id + " was not over after " + most + " ticks", () -> {
                for (HomePet pet : seen.cast) check(helper, pet.isRemoved() || !pet.propped() && !pet.leaping() && pet.loop().isEmpty(), id + " left one as it was");
                KillClaude.LOGGER.info("[ranch] {} at {} took {} ticks, began {}", id, built, seen.ticks, seen.began);
                then.check(seen);
                meadow.close();
                TestKit.leave(a);
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_life_waters_1")
    public static void lifeWatersFloating(GameTestHelper helper) {
        play(helper, "floating", 3, 1200, seen -> {
            check(helper, seen.began("float") >= 3, "only " + seen.began("float") + " floated");
            check(helper, seen.props, "no ring and no drink");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_life_waters_2")
    public static void lifeWatersFight(GameTestHelper helper) {
        play(helper, "water_fight", 2, 1100, seen -> {
            check(helper, seen.began("swim") >= 4, "only " + seen.began("swim") + " got in");
            check(helper, seen.props, "no water flew");
            check(helper, seen.ticks < 900, "it took " + seen.ticks);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "ranch_life_waters_3")
    public static void lifeWatersCannonball(GameTestHelper helper) {
        play(helper, "cannonball", 3, 1300, seen -> {
            check(helper, seen.highest > 10.5, "nobody got to the high board: " + seen.highest);
            check(helper, seen.began("roll") >= 1, "no cannonball");
            check(helper, seen.began("climb") >= 3, "only " + seen.began("climb") + " climbed");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 2400, batch = "ranch_life_waters_4")
    public static void lifeWatersSlide(GameTestHelper helper) {
        play(helper, "pool_slide", 2, 1500, seen -> {
            check(helper, seen.began("cheer") == 10, seen.began("cheer") + " goes down the slide, not ten");
            check(helper, seen.ticks < 1100, "it took " + seen.ticks);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 3000, batch = "ranch_life_waters_5")
    public static void lifeWatersTrain(GameTestHelper helper) {
        play(helper, "train", 3, 2200, seen -> {
            check(helper, seen.began("steer") == 1 && seen.began("sit") >= 4, "not aboard: " + seen.began);
            check(helper, seen.rolled != null, "nobody fell off");
            check(helper, seen.again, "whoever fell off did not get back on");
        });
    }

    /** The little cart: two seats, no tunnel. */
    @GameTest(template = "empty", timeoutTicks = 3000, batch = "ranch_life_waters_6")
    public static void lifeWatersCart(GameTestHelper helper) {
        play(helper, "train", 1, 2000, seen -> {
            check(helper, seen.began("steer") == 1 && seen.began("sit") == 1, "not aboard: " + seen.began);
            check(helper, seen.rolled == null, "somebody fell off without a tunnel");
        });
    }
}
