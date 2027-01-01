package com.killclaude.ranch.life;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

/** Ways over the whole ranch, up the stairs and round what is built. The game's own search, only farther, and it stays off the play things. */
final class PetPaths extends GroundPathNavigation {
    /** Blocks it looks at before it gives up. The ranch from its fence to the house's upper floor and the end of the dock is fewer. */
    private static final int MOST = 20000;
    /** How far a way may be. The game compares it with the longest detour it tried, not with the way, so it is far more than any. */
    private static final int WALKED = 1000;
    /** How far round the pet it may lead. */
    private static final int WIDE = 118;

    PetPaths(HomePet pet, Level level) {
        super(pet, level);
    }

    @Override
    protected PathFinder createPathFinder(int visited) {
        nodeEvaluator = new Round();
        nodeEvaluator.setCanPassDoors(true);
        return new PathFinder(nodeEvaluator, MOST);
    }

    /** The whole way to that point, or null if there is none. */
    @org.jetbrains.annotations.Nullable Path way(Vec3 to) {
        Path path = createPath(Set.of(BlockPos.containing(to.x, to.y + 0.2, to.z)), WIDE - WALKED, false, 0, WALKED);
        return path != null && path.canReach() ? path : null;
    }

    /** Which step of its way it was on when the game last looked. */
    private int step = -1;

    /**
     * The game takes a mob off its way when it is near where it was 100 ticks ago, as on stairs that turn back on themselves, or when it has
     * been under way for too long: the time for one step is never begun anew with the next. Over the whole ranch both strike a pet that walks
     * well. So both begin again with each step, and only one that stays at a step is stuck.
     */
    @Override
    protected void doStuckDetection(Vec3 at) {
        if (path != null && path.getNextNodeIndex() != step) {
            step = path.getNextNodeIndex();
            lastStuckCheck = tick;
            lastStuckCheckPos = at;
            timeoutTimer = 0;
        }
        super.doStuckDetection(at);
    }

    private static final class Round extends WalkNodeEvaluator {
        @Override
        public PathType getPathTypeOfMob(PathfindingContext context, int x, int y, int z, Mob mob) {
            if (mob instanceof HomePet pet && pet.meadow() != null && pet.meadow().shut(x, y, z, pet)) return PathType.BLOCKED;
            PathType type = super.getPathTypeOfMob(context, x, y, z, mob);
            // Nothing here hurts them, and they swim only if there is no other way.
            return type == PathType.DANGER_FIRE || type == PathType.DANGER_OTHER ? PathType.WALKABLE : type;
        }
    }
}
