package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;

import com.killclaude.KillClaude;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.unlock.ItemPool;
import com.killclaude.meta.unlock.Unlocked;
import com.killclaude.meta.unlock.Unlocks;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubStorage;
import com.killclaude.world.Playground;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.phys.Vec3;

/** The buttons of the unlock board, for {@link PlaygroundSelfTest}. */
final class UnlockScript {
    private UnlockScript() {}

    static void unlocks(Map<String, PlacedButton> buttons) {
        int all = Unlocks.all().size();
        BlockPos button = buttons.get("unlocks/next").buttonPos();
        then(60, player -> {
            Direction out = player.serverLevel().getBlockState(button).getValue(ButtonBlock.FACING);
            Vec3 stand = Vec3.atBottomCenterOf(button.relative(out, 4)).with(Direction.Axis.Y, Playground.STAND_Y);
            player.teleportTo(player.serverLevel(), stand.x, stand.y, stand.z, Set.of(), out.getOpposite().toYRot(), 0);
        });
        push(buttons, "clear", mine -> mine.items().isEmpty());
        push(buttons, "next", mine -> mine.items().size() == 1);
        push(buttons, "next", mine -> mine.items().size() == 2);
        then(1, player -> check(() -> ItemPool.lockedFor(player.server).isEmpty(), "the playground holds something back"));
        press(buttons, "unlocks/pool", 30);
        then(1, player -> check(() -> ItemPool.lockedFor(player.server).size() == all - 2, "a run would lack " + ItemPool.lockedFor(player.server)));
        press(buttons, "unlocks/pool", 30);
        push(buttons, "all", mine -> mine.items().size() == all);
        press(buttons, "unlocks/hall", 1200);
        then(1, player -> check(() -> HubLayout.of(player.level()) == HubLayout.LAND && player.position().distanceTo(HubLayout.LAND.world(HubStorage.ARRIVE)) < 1, "not in the hall but at " + player.position()));
        // The weapons' end wall, from the middle of its aisle, and one thing on it from close by.
        for (double far : new double[] {5.5, 1.8}) {
            then(40, player -> {
                HubStorage.Face wall = HubStorage.Aisle.WEAPONS.end();
                Vec3 stand = HubLayout.LAND.world(wall.middle()).add(wall.faces().getStepX() * far, 0, wall.faces().getStepZ() * far);
                player.teleportTo(player.serverLevel(), stand.x, HubLayout.LAND.world(HubStorage.ARRIVE).y, stand.z, Set.of(), wall.faces().getOpposite().toYRot(), 0);
            });
        }
    }

    private static void push(Map<String, PlacedButton> buttons, String id, Predicate<Unlocked> then) {
        press(buttons, "unlocks/" + id, 30);
        then(1, player -> check(() -> then.test(Profiles.get(player, Unlocked.PART)), id + " left " + Profiles.get(player, Unlocked.PART)));
    }

    private static void check(BooleanSupplier ok, String problem) {
        if (ok.getAsBoolean()) KillClaude.LOGGER.info("[selftest] unlocks fine");
        else KillClaude.LOGGER.error("[selftest] FAIL unlocks: {}", problem);
    }
}
