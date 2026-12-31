package com.killclaude.dev;

import static com.killclaude.dev.LifeGameTests.check;

import com.killclaude.KillClaude;
import com.killclaude.ranch.life.Activity;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Meadow;
import com.killclaude.ranch.life.Prop;
import com.killclaude.rooms.content.hub.HubRanch;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What they do with their abilities at home, each played to its end (docs/RANCH.md §9). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LifeTalentsGameTests {
    private LifeTalentsGameTests() {}

    /** What was seen of one act while it went on. */
    private static final class Seen {
        final Set<String> lines = new HashSet<>();
        final Set<Block> blocks = new HashSet<>();
        final Set<Integer> apples = new HashSet<>();
        double highest;
        int ticks;

        boolean said(String event) {
            return lines.stream().anyMatch(line -> line.contains("killclaude.ranch.life." + event + "."));
        }
    }

    /** Plays it from the start until it is over by itself, and looks at it each tick. */
    private static void play(GameTestHelper helper, String id, Consumer<Seen> judge) {
        var level = LifeGameTests.ranch(helper);
        ServerPlayer a = LifeGameTests.player(level, 34);
        Meadow meadow = LifeGameTests.meadow(level, 3);
        Seen seen = new Seen();
        LifeGameTests.until(helper, meadow, List.of(a), 10, () -> meadow.ticks() > 3, "", () -> {
            check(helper, meadow.force(id), id + " doesn't begin");
            Activity act = meadow.going().stream().filter(one -> one.id().equals(id)).findFirst().orElseThrow();
            LifeGameTests.until(helper, meadow, List.of(a), 900, () -> {
                seen.ticks++;
                for (HomePet pet : act.cast()) {
                    seen.highest = Math.max(seen.highest, meadow.local(pet.position()).y - HubRanch.MIDDLE.y);
                    seen.lines.add(pet.says().toString());
                }
                List<Prop> props = level.getEntitiesOfClass(Prop.class, AABB.ofSize(meadow.world(HubRanch.MIDDLE), 60, 40, 60));
                for (Prop prop : props) {
                    seen.blocks.add(prop.block().getBlock());
                    if (prop.item().is(Items.APPLE)) seen.apples.add(prop.getId());
                }
                return act.over();
            }, id + " never ended", () -> {
                judge.accept(seen);
                meadow.close();
                TestKit.leave(a);
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1200, batch = "life_talents_1")
    public static void lifeForkTwins(GameTestHelper helper) {
        play(helper, "fork_twins", seen -> {
            for (String event : new String[] {"split", "copy", "faster", "wrong", "merge"}) check(helper, seen.said("fork_twins." + event), "nobody said " + event);
            check(helper, seen.ticks < 800, "it took " + seen.ticks);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1200, batch = "life_talents_2")
    public static void lifeRocketRide(GameTestHelper helper) {
        play(helper, "rocket_ride", seen -> {
            check(helper, seen.highest > 7, "they only got " + seen.highest + " high");
            check(helper, seen.blocks.contains(Blocks.RED_WOOL) && seen.blocks.contains(Blocks.HAY_BLOCK), "no parachute or no hay");
            check(helper, seen.said("rocket_ride.up") && seen.said("rocket_ride.landed"), "they never came down");
            check(helper, seen.ticks < 800, "it took " + seen.ticks);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1200, batch = "life_talents_3")
    public static void lifeStormShower(GameTestHelper helper) {
        play(helper, "storm_shower", seen -> {
            check(helper, seen.highest > 1.5 && seen.blocks.contains(Blocks.LIGHT_GRAY_WOOL), "no cloud over anybody");
            check(helper, seen.blocks.contains(Blocks.YELLOW_WOOL), "no hair stood on end");
            check(helper, seen.said("storm_shower.again"), "nobody asked for more");
            check(helper, seen.ticks < 800, "it took " + seen.ticks);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1200, batch = "life_talents_4")
    public static void lifeDragonMarshmallow(GameTestHelper helper) {
        play(helper, "dragon_marshmallow", seen -> {
            check(helper, seen.blocks.containsAll(Set.of(Blocks.WHITE_WOOL, Blocks.HONEYCOMB_BLOCK, Blocks.TERRACOTTA, Blocks.COAL_BLOCK)), "not every shade: " + seen.blocks);
            check(helper, seen.said("dragon_marshmallow.ate"), "the coal was not eaten");
            check(helper, seen.ticks < 850, "it took " + seen.ticks);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1200, batch = "life_talents_5")
    public static void lifeBlackHoleTidy(GameTestHelper helper) {
        play(helper, "black_hole_tidy", seen -> {
            // The apple that lay about went in, and another came out on the stack.
            check(helper, seen.apples.size() >= 2 && seen.blocks.contains(Blocks.BLACK_CONCRETE), "nothing went round: " + seen.apples.size() + " apples");
            check(helper, seen.said("black_hole_tidy.caught") && seen.said("black_hole_tidy.proud"), "nobody was caught, or no stack");
            check(helper, seen.ticks < 800, "it took " + seen.ticks);
        });
    }
}
