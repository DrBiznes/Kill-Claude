package com.killclaude.rooms.content.onboarding;

import com.killclaude.enemy.boss.Friend;
import com.killclaude.enemy.boss.TutorialEntity;
import com.killclaude.rooms.finale.FinaleFloor;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The Tutorial's fight on any layer's {@link FinaleFloor} (docs/BOSSES.md §15): it lays what the helpers need on the floor, only while they are there. */
public record TutorialArena(FinaleFloor floor) implements TutorialEntity.Arena {
    private static final int RAILS = 13;

    /** @param branches what the party finished, in that order: their bosses help */
    public static void enter(TutorialEntity boss, FinaleFloor floor, List<String> branches) {
        boss.setArena(new TutorialArena(floor), branches.stream().map(Friend::of).filter(Objects::nonNull).toList());
    }

    @Override
    public Vec3 centre() {
        return floor.centre();
    }

    @Override
    public double radius() {
        return floor.radius();
    }

    @Override
    public List<Vec3> piers() {
        return floor.piers();
    }

    @Override
    public void show(Friend friend, Vec3 at, boolean there) {
        if (friend == Friend.STATIONMASTER) {
            int far = Math.min(RAILS, (int) floor.radius());
            BlockState rail = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST);
            for (int x = -far; x <= far; x++) {
                floor.set(x, -1, 0, there ? Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState() : null);
                floor.set(x, 0, 0, there ? rail : null);
            }
        } else if (friend == Friend.HIGH_STRIKER) {
            BlockPos plate = floor.at(at);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                Block block = x == 0 && z == 0 ? Blocks.SEA_LANTERN : Blocks.CUT_COPPER;
                floor.set(plate.getX() + x, -1, plate.getZ() + z, there ? block.defaultBlockState() : null);
            }
        }
    }

    @Override
    public void say(Component line) {
        floor.say(line);
    }

    @Override
    public @Nullable Vec3 keeperGoes() {
        return floor.keeperGoes();
    }
}
