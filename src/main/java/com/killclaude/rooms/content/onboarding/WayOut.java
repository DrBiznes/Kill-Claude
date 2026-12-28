package com.killclaude.rooms.content.onboarding;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.run.RunManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The button at the entry for whoever has had enough. What you start with is picked in the hub, not here. */
final class WayOut {
    private WayOut() {}

    /** It takes two presses, so a stray click ends nothing. */
    static void place(Site site, Sculpt s, int x, int y, int z) {
        s.set(x, y, z, Blocks.CHISELED_SANDSTONE);
        s.set(x, y + 1, z, Sculpt.facing(Blocks.POLISHED_BLACKSTONE_BUTTON, Direction.NORTH).setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        s.wallSign(x, y, z - 1, Direction.NORTH, "killclaude.sign.leave", 3);
        site.interacts.add(new Site.Interact("leave", new BlockPos(x, y + 1, z), (live, player) -> {
            Object last = live.memory().put("leave", live.run.ticks());
            if (last != null && live.run.ticks() - (int) last < 100) RunManager.leave();
            else player.displayClientMessage(Component.translatable("killclaude.run.leave.sure"), true);
        }));
    }
}
