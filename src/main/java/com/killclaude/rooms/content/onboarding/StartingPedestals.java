package com.killclaude.rooms.content.onboarding;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.ArenaSession;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/** Four pedestals at the entry: press one to swap to its starting set. They go quiet once the run is under way. */
final class StartingPedestals {
    private StartingPedestals() {}

    /** Two on each side of the middle, {@code half} blocks out, facing in. */
    static void place(Site site, Sculpt s, int x0, int y, int z, int half) {
        StartingSet[] sets = StartingSet.values();
        for (int i = 0; i < sets.length; i++) {
            StartingSet set = sets[i];
            boolean left = i < 2;
            int x = left ? x0 : x0 + half * 2, pz = z - (i % 2) * 4;
            Direction in = left ? Direction.EAST : Direction.WEST;
            s.set(x, y, pz, Blocks.CHISELED_QUARTZ_BLOCK);
            s.set(x, y + 1, pz, Sculpt.facing(Blocks.POLISHED_BLACKSTONE_BUTTON, in).setValue(
                    net.minecraft.world.level.block.state.properties.BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
            s.wallSign(x + in.getStepX(), y, pz, in, "killclaude.sign.set." + set.id(), 3);
            site.interacts.add(new Site.Interact("set_" + set.id(), new BlockPos(x, y + 1, pz), (live, player) -> {
                if (live.run.underWay()) {
                    player.displayClientMessage(net.minecraft.network.chat.Component.translatable("killclaude.run.set.late"), true);
                    return;
                }
                ArenaSession.rekit(player, set.startingItems());
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("killclaude.run.set", set.displayName()), true);
            }));
        }
    }
}
