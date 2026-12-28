package com.killclaude.rooms.content.cold_storage;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layer.Spot;
import com.killclaude.layout.Wings.Wing;
import com.killclaude.rooms.content.branches.rink.Rink;
import com.killclaude.rooms.content.branches.sled.GradientDescent;
import com.killclaude.rooms.content.branches.sled.SlipperySlope;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/**
 * Layer 3: Cold Storage (docs/layers/cold_storage/README.md).
 *
 * <p>Five branches: The Lighthouse (on {@code wide_spot}), The Ice Hotel (on {@code tall_spot}), and behind the doors The Snow Globe
 * and two sled courses in the void, Slippery Slope and Gradient Descent, with {@link FloeArena#THERMOSTAT} as its final boss. The Rink and Thaw are out of
 * the draw; their code stays until the sled courses have been played.
 */
public final class ColdStorageLayer {
    private ColdStorageLayer() {}

    public static final Wing SNOW_GLOBE = new Wing(
            SnowGlobe.ID,
            SnowGlobe::build,
            EnemyEntities.SKATER.id(),
            Blocks.WHITE_WOOL,
            0xF0F4F8,
            "A giant glass snow globe on the table of a curio shop, with the party as small as toys. The foot is a music box: snow buries two of its three drums, and all three have to play at once to open the stair. Turning the brass key shakes the whole globe, tossing enemies into the air and shifting the snow drifts into three ground plans. Boss: The Skater, flipped upside down by shaking while it is mid-jump.");

    public static final Wing LIGHTHOUSE = new Wing(
            Lighthouse.ID,
            null,
            null,
            Blocks.YELLOW_WOOL,
            0xF2C94C,
            "A mountain with a lighthouse on it, and an ice slide on trestles off its top. In the cooperage barrels roll down two ramps at whoever climbs them. A lever opens a shutter for three seconds: a barrel that rolls by just then falls into the counterweight, and three of them bring the hoist to the top. After a fight under the lamp a sled for two is the only way down: 600 blocks with two long jumps, over the harbor and the sea, round the mountain and through it. It ends beside the boathouse, and the wool's cage opens. No boss.");

    public static final Wing ICE_HOTEL = new Wing(
            IceHotel.ID,
            null,
            EnemyEntities.CONCIERGE.id(),
            Blocks.RED_WOOL,
            0xC4433A,
            "A tall hotel of ice. The lift only goes to the top floor and reception is at the bottom, so the party goes down by dropping chandeliers: they crush whoever stands under them and break thin floor. In the breakfast room the chandelier runs on a rail, and in the ballroom three of them hang on two rails that cross and each has to be cranked over the rim of its colour. Boss: The Concierge, a bell on a luggage trolley, opened by a chandelier on its head. After each round the floor goes, and the fight goes on one floor lower.");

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

    public static final Wing SLIPPERY_SLOPE = new Wing(
            SlipperySlope.ID,
            SlipperySlope::build,
            null,
            Blocks.LIGHT_BLUE_WOOL,
            0x6EC6E6,
            "A giant snowman floating in the void, and one long sled ride down him: from the top of his hat round his head, over a jump past his carrot nose, through his hollow chest, round his belly while big snowballs drop in front and roll ahead, and into the belly. Coins lie on the ice. In the belly there is a fight that opens the wool's cage, and a chest opens for whoever was quick. No boss.");

    public static final Wing GRADIENT_DESCENT = new Wing(
            GradientDescent.ID,
            GradientDescent::build,
            null,
            Blocks.CYAN_WOOL,
            0x3E9DB5,
            "Two sled rides through the void, coloured by height from red to violet. The first has two long jumps and ends in a bowl with a fight in it, the local minimum. The second goes round a corkscrew and under itself, through a crowd of snowmen and over a jump, and ends in ten bowling pins. Getting down opens the wool's cage, seven pins open a chest. No boss.");

    public static final Layer LAYER = new Layer(
            "cold_storage",
            List.of(new Spot("wide_spot", List.of(Lighthouse.ID)), new Spot("tall_spot", List.of(IceHotel.ID))),
            (map, buildings) -> ColdStorage.build(),
            List.of(LIGHTHOUSE, ICE_HOTEL, SNOW_GLOBE, SLIPPERY_SLOPE, GRADIENT_DESCENT),
            List.of(FloeArena.THERMOSTAT));
}
