package com.killclaude.rooms.content.cold_storage;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Wings.Wing;
import com.killclaude.rooms.content.branches.rink.Rink;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/**
 * Layer 3: Cold Storage (docs/layers/cold_storage/README.md).
 *
 * <p>Registered in {@link com.killclaude.layout.Layers#ALL} so {@code /killclaude run start cold_storage}
 * plays it directly with {@link FloeArena#THERMOSTAT} as its final boss.
 */
public final class ColdStorageLayer {
    private ColdStorageLayer() {}

    public static final Wing RINK = new Wing(
            "rink",
            Rink::build,
            EnemyEntities.GOALKEEPER.id(),
            Blocks.LIGHT_BLUE_WOOL,
            0x6EC6E6,
            "An ice hall. Everything you hit keeps sliding until it hits a board or another enemy, and curling stones bowl through rows. Boss: The Goalkeeper, opened by scoring a stone past it into the goal.");

    public static final Layer LAYER = new Layer(
            "cold_storage",
            List.of(),
            (map, buildings) -> ColdStorage.build(),
            List.of(RINK),
            List.of(FloeArena.THERMOSTAT));
}
