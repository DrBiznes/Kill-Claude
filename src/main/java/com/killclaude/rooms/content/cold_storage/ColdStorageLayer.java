package com.killclaude.rooms.content.cold_storage;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layer.Spot;
import com.killclaude.layout.Wings.Wing;
import com.killclaude.rooms.content.branches.rink.Rink;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/**
 * Layer 3: Cold Storage (docs/layers/cold_storage/README.md).
 *
 * <p>Three branches for version 0.1.0: The Snow Globe (on {@code wide_spot}), The Rink, and Thaw,
 * with {@link FloeArena#THERMOSTAT} as its final boss.
 */
public final class ColdStorageLayer {
    private ColdStorageLayer() {}

    public static final Wing SNOW_GLOBE = new Wing(
            SnowGlobe.ID,
            null,
            EnemyEntities.SKATER.id(),
            Blocks.WHITE_WOOL,
            0xF0F4F8,
            "A giant glass snow globe on a wooden foot. The foot is a music box: snow buries two of its three drums, and all three have to play at once to open the stair. Turning the brass key shakes the whole globe, tossing enemies into the air and shifting the snow drifts into three ground plans. Boss: The Skater, flipped upside down by shaking while it is mid-jump.");

    public static final Wing RINK = new Wing(
            "rink",
            Rink::build,
            EnemyEntities.GOALKEEPER.id(),
            Blocks.LIGHT_BLUE_WOOL,
            0x6EC6E6,
            "An ice hall. Everything you hit keeps sliding until it hits a board or another enemy, and curling stones bowl through rows. Boss: The Goalkeeper, opened by scoring a stone past it into the goal.");

    public static final Wing THAW = new Wing(
            Thaw.ID,
            Thaw::build,
            EnemyEntities.BOILER.id(),
            Blocks.CYAN_WOOL,
            0x3E9DB5,
            "The lake's pump station. One lever in each room freezes or thaws its water. On ice, barrels and weights slide until something stops them; in water the one floats and the other sinks, onto plates. A falling stream turns a shaft that has to be frozen in line. Boss: The Boiler, opened by freezing its feet while it wades in the pool.");

    public static final Layer LAYER = new Layer(
            "cold_storage",
            List.of(new Spot("wide_spot", List.of(SnowGlobe.ID))),
            (map, buildings) -> ColdStorage.build(),
            List.of(SNOW_GLOBE, RINK, THAW),
            List.of(FloeArena.THERMOSTAT));
}
