package com.killclaude.rooms.content.branches.finders_keepers;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EvictorEntity;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.Plot;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The five golden things on their plinth, and two thieves who want them. */
@PlaygroundStation
public final class GoldenThingsStation extends BasicStation {
    private static final int WIDTH = 17, HEIGHT = 5, DEPTH = 20, PLINTH_Z = 11;

    public GoldenThingsStation() {
        super("golden_things", "GOLDEN THINGS", District.WORLDS, 44, Blocks.GOLD_BLOCK);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.action("put", "Put them out", "all five", this::putOut),
                StationButton.action("thieves", "Two thieves", "hit them", this::thieves),
                StationButton.action("clear", "Clear", "", player -> clear(player.serverLevel(), true)));
    }

    private Vec3 spot(double x, double y, double z) {
        return Vec3.atLowerCornerOf(PlaygroundBuilder.plot(this).origin()).add(x, y, z);
    }

    private void putOut(ServerPlayer player) {
        clear(player.serverLevel(), false);
        for (int i = 0; i < GoldenThings.ALL.size(); i++) GoldenThings.put(player.serverLevel(), GoldenThings.ALL.get(i).get(), spot(4.5 + i * 2, 0.5, PLINTH_Z + 0.5));
    }

    private void thieves(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        List<Vec3> holes = List.of(spot(1.5, 0, DEPTH - 1.5), spot(WIDTH - 1.5, 0, DEPTH - 1.5));
        for (Vec3 hole : holes) {
            EvictorEntity thief = EnemyEntities.EVICTOR.get().create(level);
            thief.moveTo(hole.x, hole.y, hole.z, 180, 0);
            thief.steal(holes, thing -> {});
            level.addFreshEntity(thief);
        }
    }

    private void clear(ServerLevel level, boolean thieves) {
        AABB here = AABB.of(PlaygroundBuilder.plot(this).box()).inflate(12);
        for (Entity e : level.getEntities((Entity) null, here, e -> isGolden(e) || thieves && e instanceof EvictorEntity)) e.discard();
    }

    private static boolean isGolden(Entity e) {
        return e instanceof ItemEntity item && GoldenThings.ALL.stream().anyMatch(thing -> item.getItem().is(thing.get()));
    }

    @Override
    public Vec3i ground() {
        return new Vec3i(WIDTH, HEIGHT, DEPTH);
    }

    @Override
    public void build(ServerLevel level, Plot plot) {
        // Low, so that a thief can reach, and dark, so that the gold shows.
        for (int x = 3; x < WIDTH - 3; x++) level.setBlock(plot.at(x, 0, PLINTH_Z), Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState(), Block.UPDATE_ALL);
        for (int x : new int[] {1, WIDTH - 2}) {
            level.setBlock(plot.at(x, -1, DEPTH - 2), Blocks.BLACK_CONCRETE.defaultBlockState(), Block.UPDATE_ALL);
            level.setBlock(plot.at(x, 0, DEPTH - 1), Blocks.SEA_LANTERN.defaultBlockState(), Block.UPDATE_ALL);
        }
    }
}
