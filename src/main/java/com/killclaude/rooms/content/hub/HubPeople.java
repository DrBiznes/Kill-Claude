package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.world.hub.people.Post;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** What the hub's people need of its places (docs/HUB_PEOPLE.md): where they stand, and what lies on the post office's counter. All positions are level coordinates. */
public final class HubPeople {
    private HubPeople() {}

    private static final Plot POST = Homestead.plot("post_office"), FIRE = Homestead.plot("campfire"), LANDING = Homestead.plot("landing"), RANGE = Homestead.plot("range"), HOUSE = Homestead.plot("claude_house");

    /** On the counter of the gatehouse's post office ({@link HubGatehouse}): the stack of envelopes, and the bell. */
    public static final BlockPos LETTERS = new BlockPos(HubGatehouse.COUNTER, POST.y() + 2, POST.z()), BELL = LETTERS.south(2);
    /** On top of the pigeonholes behind the counter, one for each of a party. */
    public static final List<BlockPos> HEADS = List.of(new BlockPos(HubGatehouse.HOLES, POST.y() + 5, POST.z() - 3), new BlockPos(HubGatehouse.HOLES, POST.y() + 5, POST.z() - 1),
            new BlockPos(HubGatehouse.HOLES, POST.y() + 5, POST.z() + 1), new BlockPos(HubGatehouse.HOLES, POST.y() + 5, POST.z() + 3));

    /** At the foot of the great oak, between two of its roots, looking down to the campfire. */
    private static final Vec3 OAK = Site.mid(-20, 121, 24);

    public record Spot(Vec3 at, float yaw) {}

    /** Where the playground's buttons put you: in front of whoever it is about. */
    public static final Map<String, Spot> SPOTS = Map.of(
            "campfire", new Spot(Site.mid(FIRE.x() + 4, FIRE.y() + 1, FIRE.z() - 3), 45),
            "post_office", new Spot(Site.mid(HubGatehouse.COUNTER - 2, POST.y() + 1, POST.z()), -90),
            "oak", new Spot(OAK.add(0, 0, 5), 180),
            // In the kitchen door, with the baker in front of you.
            "house", new Spot(Site.mid(HOUSE.x() + 3, HOUSE.y() + 1, HOUSE.z() + 2), 0));

    static void build(Site site) {
        site.sculpt.set(LETTERS.getX(), LETTERS.getY(), LETTERS.getZ(), Post.ENVELOPES.get());
        for (BlockPos at : HEADS) site.sculpt.set(at.getX(), at.getY(), at.getZ(), Blocks.FLOWER_POT);
        // In front of the tent, where no leg of the pot hides whoever tells the stories.
        site.labels.put("fire_1", Site.mid(FIRE.x() - 3, FIRE.y() + 1, FIRE.z() - 1));
        site.labels.put("mythos", OAK);
        int x = Mth.floor(OAK.x), y = Mth.floor(OAK.y), z = Mth.floor(OAK.z);
        site.sculpt.clear(x - 1, y, z, x + 1, y + 2, z + 1);
        site.sculpt.box(x - 1, y - 1, z - 1, x + 1, y - 1, z + 1, Blocks.MOSS_BLOCK);
        site.sculpt.set(x - 1, y, z, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        site.sculpt.set(x + 1, y, z, Blocks.BOOKSHELF);
        site.sculpt.set(x + 1, y + 1, z, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        site.labels.put("greeter", Site.mid(LANDING.x() + 5, LANDING.y() + 1, LANDING.z() - 4));
        site.labels.put("scorekeeper", HubRange.KEEPER);
    }
}
