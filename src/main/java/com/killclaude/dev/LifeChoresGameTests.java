package com.killclaude.dev;

import static com.killclaude.dev.LifeGameTests.check;

import com.killclaude.KillClaude;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Meadow;
import com.killclaude.ranch.life.Prop;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.RanchSpots;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The chores (ranch/life/Chores), each played to its end: somebody gets to the place, the high point comes, and it is over by itself in time. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LifeChoresGameTests {
    private LifeChoresGameTests() {}

    private static final String LINES = "killclaude.ranch.life.";

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "life_chores_1")
    public static void lifeChoresWatering(GameTestHelper helper) {
        play(helper, "watering", "field", RanchSpots.FIELD.add(0, 0, 3), List.of("water_start", "water_dry", "water_drop"));
    }

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "life_chores_2")
    public static void lifeChoresCrates(GameTestHelper helper) {
        play(helper, "crates", "orchard", RanchSpots.CART, List.of("crates_start", "crates_done"));
    }

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "life_chores_3")
    public static void lifeChoresCooking(GameTestHelper helper) {
        play(helper, "cooking", "kitchen", RanchSpots.KITCHEN, List.of("cook_start", "cook_"));
    }

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "life_chores_4")
    public static void lifeChoresModelling(GameTestHelper helper) {
        play(helper, "modelling", "sewing", RanchSpots.SEWING, List.of("model_start", "model_last"));
    }

    @GameTest(template = "empty", timeoutTicks = 2000, batch = "life_chores_5")
    public static void lifeChoresFishing(GameTestHelper helper) {
        play(helper, "fishing", "dock", RanchSpots.DOCK, List.of("fish_start", "fish_bite", "fish_big", "fish_in"));
    }

    /** @param place in level coordinates, where one of them has to get to @param said the lines, by how their event begins, that have to be heard */
    private static void play(GameTestHelper helper, String id, String held, Vec3 place, List<String> said) {
        ServerLevel level = LifeGameTests.ranch(helper);
        ServerPlayer player = LifeGameTests.player(level, 8);
        Meadow meadow = LifeGameTests.meadow(level, 0);
        List<ServerPlayer> here = List.of(player);
        LifeGameTests.until(helper, meadow, here, 10, () -> meadow.ticks() > 3, "", () -> {
            AABB all = AABB.ofSize(meadow.world(HubRanch.MIDDLE), 200, 100, 200);
            // The ranch's own things, the swing's ropes for one, are not the chore's.
            Set<Integer> before = new HashSet<>();
            level.getEntitiesOfClass(Prop.class, all).forEach(one -> before.add(one.getId()));
            check(helper, meadow.force(id), id + " doesn't begin");
            int began = meadow.ticks();
            boolean[] came = {false};
            Set<String> heard = new HashSet<>();
            Vec3 at = meadow.world(place);
            LifeGameTests.until(helper, meadow, here, 1600, () -> {
                var now = meadow.going().stream().filter(one -> one.id().equals(id)).findFirst().orElse(null);
                if (now == null) return true;
                for (HomePet pet : now.cast()) {
                    came[0] |= pet.position().distanceTo(at) < 3;
                    if (pet.says().getContents() instanceof TranslatableContents words && words.getKey().startsWith(LINES)) heard.add(words.getKey().substring(LINES.length()));
                }
                return false;
            }, id + " never ends", () -> {
                int took = meadow.ticks() - began;
                check(helper, came[0], "nobody got to the place of " + id);
                List<String> missing = new ArrayList<>(said);
                missing.removeIf(start -> heard.stream().anyMatch(key -> key.startsWith(start)));
                check(helper, missing.isEmpty(), id + " never said " + missing + " but " + heard);
                check(helper, took < 1200, id + " took " + took + " ticks");
                KillClaude.LOGGER.info("[ranch] {} took {} ticks and said {}", id, took, heard);
                check(helper, meadow.open(held), id + " left " + held + " taken");
                // Whatever else they thought of in the meantime goes now.
                meadow.stopAll();
                for (HomePet pet : meadow.pets()) check(helper, !pet.propped() && !pet.leaping() && !pet.isInvisible() || pet.seen() == HomePet.Seen.NAP, id + " left one as it was");
                check(helper, level.getEntitiesOfClass(Prop.class, all).stream().allMatch(one -> before.contains(one.getId())), id + " left things lying");
                meadow.close();
                check(helper, level.getEntitiesOfClass(Prop.class, all).isEmpty(), "the ranch left things lying after " + id);
                TestKit.leave(player);
                helper.succeed();
            });
        });
    }
}
