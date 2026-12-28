package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.KcIds;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.content.branches.finders_keepers.FindersKeepers;
import com.killclaude.rooms.content.branches.rink.RinkTuning;
import com.killclaude.rooms.content.cache.Cache;
import com.killclaude.rooms.content.cold_storage.ColdStorage;
import com.killclaude.run.RunManager;
import com.killclaude.world.Playground;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The boards of the worlds no run leads to yet, for {@link PlaygroundSelfTest}: into each place, does the ground hold, and back with the green button. */
final class NextWorldsScript {
    private NextWorldsScript() {}

    static void visit(Map<String, PlacedButton> buttons) {
        BlockPos cold = new BlockPos(3, 68, 132), cache = new BlockPos(4, Cache.ENTRY + 2, 128);
        for (String place : new String[] {"in", "lake", "ship", "glacier"}) there(buttons, "cold_storage/" + place, ColdStorage.ORIGIN, ColdStorage.VISITS.get(place).pos(), cold);
        for (String place : new String[] {"in", "lagoon", "shelf", "grotto"}) there(buttons, "cache/" + place, Cache.ORIGIN, null, cache);
        for (String place : new String[] {"both", "hire", "practice"}) there(buttons, "rink/" + place, RinkTuning.ORIGIN, null, new BlockPos(-6, 1, 20));
        before(buttons, "cache_tide/high");
        for (String level : new String[] {"high", "low", "toggle", "reset"}) press(buttons, "cache_tide/" + level, 200);
        before(buttons, "finders_keepers/fk_door");
        press(buttons, "finders_keepers/fk_door", 5);
        then(400, p -> {});
        then(5, p -> check("in Finders Keepers", p.level().dimension() == KcIds.RUN && RunManager.busy() && p.isAlive(), "at " + p.position().subtract(Vec3.atLowerCornerOf(FindersKeepers.ORIGIN))));
        then(5, p -> RunManager.quit());
        then(200, p -> {});
        then(5, p -> check("back from Finders Keepers", Playground.isPlayground(p.level()), "in " + p.level().dimension().location()));
    }

    /** Far from the board its command block sleeps. */
    private static void before(Map<String, PlacedButton> buttons, String key) {
        BlockPos board = buttons.get(key).buttonPos();
        view(60, board.getX() + 0.5, board.getY() + 6, board.getZ() + 0.5, 0, 40, true);
    }

    private static void there(Map<String, PlacedButton> buttons, String key, BlockPos origin, Vec3 wanted, BlockPos back) {
        before(buttons, key);
        press(buttons, key, 5);
        // Sculpted and put up on the way: a slow machine needs a while.
        then(400, p -> {});
        Vec3[] first = new Vec3[1];
        then(100, p -> first[0] = p.position().subtract(Vec3.atLowerCornerOf(origin)));
        then(5, p -> {
            Vec3 at = p.position().subtract(Vec3.atLowerCornerOf(origin));
            boolean ground = p.onGround() || p.isInWater() || p.getAbilities().flying;
            check("stands in " + key, p.level().dimension() == KcIds.RUN && ground && at.distanceTo(wanted == null ? first[0] : wanted) < 3, "at " + at + ", " + p.getHealth() + " health");
        });
        then(10, p -> {
            BlockPos button = origin.offset(back);
            Vec3 beside = Vec3.atBottomCenterOf(button).add(-1.5, 0, 0);
            p.teleportTo(p.serverLevel(), beside.x, beside.y, beside.z, java.util.Set.of(), -90, 30);
        });
        then(10, p -> p.gameMode.useItemOn(p, p.serverLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(origin.offset(back).getCenter(), Direction.UP, origin.offset(back), false)));
        then(20, p -> check("back from " + key, Playground.isPlayground(p.level()), "in " + p.level().dimension().location()));
    }
}
