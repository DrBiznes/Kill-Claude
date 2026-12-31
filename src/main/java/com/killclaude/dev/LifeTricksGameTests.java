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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What a sawblade, a parry, a search, a delivery and a sprout do with their abilities at home, each played to its end (docs/RANCH.md §9). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LifeTricksGameTests {
    private LifeTricksGameTests() {}

    /** What was seen of one act while it went on. */
    private static final class Seen {
        final Set<String> lines = new HashSet<>();
        final Set<Block> blocks = new HashSet<>();
        /** The models they brought, without the skin. */
        final Set<String> shapes = new HashSet<>();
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
            LifeGameTests.until(helper, meadow, List.of(a), 1400, () -> {
                seen.ticks++;
                for (HomePet pet : act.cast()) {
                    seen.highest = Math.max(seen.highest, meadow.local(pet.position()).y - HubRanch.MIDDLE.y);
                    seen.lines.add(pet.says().toString());
                }
                List<Prop> props = level.getEntitiesOfClass(Prop.class, AABB.ofSize(meadow.world(HubRanch.MIDDLE), 110, 50, 110));
                for (Prop prop : props) {
                    seen.blocks.add(prop.block().getBlock());
                    seen.shapes.add(prop.model().split("/")[0]);
                }
                return act.over();
            }, id + " never ended", () -> {
                judge.accept(seen);
                for (HomePet pet : act.cast()) check(helper, !pet.isInvisible() && !pet.propped(), pet.kind() + " is left as it was");
                meadow.close();
                TestKit.leave(a);
                helper.succeed();
            });
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1700, batch = "life_tricks_1")
    public static void lifeFirewood(GameTestHelper helper) {
        play(helper, "firewood", seen -> {
            for (String event : new String[] {"start", "brave", "done"}) check(helper, seen.said("firewood." + event), "nobody said " + event);
            check(helper, seen.shapes.containsAll(Set.of("subagent_saw")), "only seen: " + seen.shapes);
            check(helper, seen.blocks.containsAll(Set.of(Blocks.OAK_LOG, Blocks.STRIPPED_SPRUCE_LOG)), "only seen: " + seen.blocks);
            check(helper, seen.ticks < 1000, "it took " + seen.ticks);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1700, batch = "life_tricks_2")
    public static void lifeServes(GameTestHelper helper) {
        play(helper, "serves", seen -> {
            for (String event : new String[] {"serve", "returned", "bale", "under"}) check(helper, seen.said("serves." + event), "nobody said " + event);
            check(helper, seen.shapes.containsAll(Set.of("subagent_shield", "ranch_ball")), "only seen: " + seen.shapes);
            check(helper, seen.blocks.containsAll(Set.of(Blocks.HAY_BLOCK)), "only seen: " + seen.blocks);
            check(helper, seen.ticks < 1000, "it took " + seen.ticks);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1700, batch = "life_tricks_3")
    public static void lifeHideAndSeek(GameTestHelper helper) {
        play(helper, "hide_and_seek", seen -> {
            for (String event : new String[] {"rules", "count1", "found", "shut", "barrel", "missing", "gives_up", "shadow"}) check(helper, seen.said("hide_and_seek." + event), "nobody said " + event);
            check(helper, seen.blocks.containsAll(Set.of(Blocks.BARREL, Blocks.FERN, Blocks.HAY_BLOCK)), "only seen: " + seen.blocks);
            check(helper, seen.ticks < 1000, "it took " + seen.ticks);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1700, batch = "life_tricks_4")
    public static void lifePondMachine(GameTestHelper helper) {
        play(helper, "pond_machine", seen -> {
            for (String event : new String[] {"order", "wet", "fish", "tip"}) check(helper, seen.said("pond_machine." + event), "nobody said " + event);
            check(helper, seen.shapes.containsAll(Set.of("subagent_vending", "subagent_can")), "only seen: " + seen.shapes);
            check(helper, seen.ticks < 1000, "it took " + seen.ticks);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1700, batch = "life_tricks_5")
    public static void lifeFlowerNap(GameTestHelper helper) {
        play(helper, "flower_nap", seen -> {
            for (String event : new String[] {"bed", "water", "smell", "taken", "two"}) check(helper, seen.said("flower_nap." + event), "nobody said " + event);
            check(helper, seen.shapes.containsAll(Set.of("subagent_flower")), "only seen: " + seen.shapes);
            check(helper, seen.ticks < 1300, "it took " + seen.ticks);
        });
    }
}
