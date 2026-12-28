package com.killclaude.dev;

import static com.killclaude.dev.PlaygroundSelfTest.check;
import static com.killclaude.dev.PlaygroundSelfTest.press;
import static com.killclaude.dev.PlaygroundSelfTest.then;
import static com.killclaude.dev.PlaygroundSelfTest.view;

import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.rooms.content.branches.finders_keepers.GoldenThings;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

/** The five golden things from near and from 15 blocks, then two thieves take them, for {@link PlaygroundSelfTest}. */
final class GoldenThingsScript {
    private GoldenThingsScript() {}

    static void things(Map<String, PlacedButton> buttons) {
        BlockPos board = buttons.get("golden_things/put").buttonPos();
        view(80, board.getX() + 0.5, board.getY() + 2, board.getZ() + 4.5, 0, 20, true);
        press(buttons, "golden_things/clear", 5);
        press(buttons, "golden_things/put", 10);
        Vec3[] middle = {Vec3.ZERO};
        then(5, p -> {
            check("golden things: five lie there", count(p) == 5, count(p) + " there");
            for (ItemEntity item : p.serverLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(40), GoldenThingsScript::golden)) middle[0] = middle[0].add(item.position().scale(1 / 5.0));
        });
        for (double far : new double[] {3.5, 3.5, 7, 15}) {
            for (int i = 0; i < 2; i++) then(18, p -> {
                // The far one from the other side: the board stands in the way on this one.
                boolean behind = far > 10;
                p.teleportTo(p.serverLevel(), middle[0].x, middle[0].y + 0.6, middle[0].z + (behind ? far : -far), behind ? 180f : 0f, behind ? 7f : 22f);
            });
        }
        press(buttons, "golden_things/thieves", 10);
        for (int i = 0; i < 14; i++) then(15, p -> p.teleportTo(p.serverLevel(), middle[0].x, middle[0].y + 2, middle[0].z - 6, 0f, 25f));
        then(5, p -> check("golden things: the thieves got some", count(p) < 5, count(p) + " left"));
        press(buttons, "golden_things/clear", 5);
    }

    private static boolean golden(ItemEntity item) {
        return GoldenThings.ALL.stream().anyMatch(thing -> item.getItem().is(thing.get()));
    }

    private static long count(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(40), GoldenThingsScript::golden).size();
    }
}
