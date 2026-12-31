package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.world.hub.people.Resident;
import com.killclaude.world.miniature.MiniWorld;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Where the Claude who directs your runs does his chores (docs/HUB_PEOPLE.md §7). All positions are level coordinates; how high the ground is there is looked up. */
public final class HubHost {
    private HubHost() {}

    private static final Plot SITE = Homestead.plot("claude_site"), LANDING = Homestead.plot("landing"), RANCH = Homestead.plot("ranch"), RANGE = Homestead.plot("range"), JETTY = Homestead.plot("fishing_spot"),
            FIRE = Homestead.plot("campfire");
    /** The first world's table, which faces west. */
    private static final net.minecraft.core.BlockPos TABLE = HubWorlds.at(0);

    /** @param look what he looks at from there */
    public record Stand(Vec3 at, Vec3 look) {}

    /** The middle of his building site, on the ground. What he builds stays within three blocks of it. */
    public static final BlockPos BUILD = new BlockPos(SITE.x(), SITE.y() + 1, SITE.z());
    /** Where he meets a party that comes back from a run: beside the way up, out of the lobby camera's sight. */
    public static final Stand WELCOME = stand(LANDING.x() - 3, LANDING.y() + 1, LANDING.z() - 6, LANDING.x(), LANDING.y() + 2, LANDING.z());
    /** The bell that calls him to the gate, on the inbox's west post. */
    public static final BlockPos BELL = HubGate.BELL;
    /** Where somebody stands to ring it, at the road's edge: not in {@link HubGate#HOST}, where he comes running to. */
    public static final Vec3 RINGER = Vec3.atBottomCenterOf(BELL).add(-2, -2, 3);

    /**
     * For each chore, by the id of its {@code Chore}, the places he goes back and forth between. One place for a chore he does
     * sitting or standing still.
     */
    public static final Map<String, List<Stand>> CHORES = Map.ofEntries(
            // Along the wall of request cards.
            Map.entry("sorting", List.of(new Stand(HubGate.HOST, HubGate.HOST.add(1, 1.8, -3)), new Stand(HubGate.HOST.add(4, 0, 0), HubGate.HOST.add(4, 1.4, -3)), new Stand(HubGate.HOST.add(7, 0, 0), HubGate.HOST.add(7, 2.4, -3)))),
            Map.entry("building", List.of(around(4, 0), around(0, 4), around(3, -3), around(0, -4))),
            Map.entry("admiring", List.of(around(6, 2))),
            Map.entry("tinkering", List.of(stand(TABLE.getX() - 2, TABLE.getY(), TABLE.getZ(), TABLE.getX(), TABLE.getY() + 1, TABLE.getZ()), stand(TABLE.getX() - 2, TABLE.getY(), TABLE.getZ() + 1, TABLE.getX(), TABLE.getY() + 1, TABLE.getZ()))),
            // Beside a crack that crosses the grass near the main road.
            Map.entry("mending", List.of(stand(14, Homestead.LANDING + 1, 60, 16, Homestead.LANDING + 1, 56))),
            Map.entry("fishing", List.of(stand(JETTY.x() + 20, Homestead.UPLAND, JETTY.z() - 2, JETTY.x() + 21, Homestead.UPLAND - 2, JETTY.z() - 8))),
            Map.entry("gardening", List.of(stand(-70, 120, 27, -70, 119, 30), stand(-66, 120, 27, -66, 119, 30), stand(-63, 120, 28, -63, 119, 31))),
            Map.entry("feeding", List.of(stand(RANCH.x() - 14, RANCH.y() + 1, RANCH.z(), RANCH.x() - 8, RANCH.y() + 1, RANCH.z()), stand(RANCH.x() - 11, RANCH.y() + 1, RANCH.z() - 4, RANCH.x() - 5, RANCH.y() + 1, RANCH.z() - 5))),
            // Against the great oak.
            Map.entry("reading", List.of(stand(-14, 121, 19, -4, 122, 20))),
            Map.entry("resting", List.of(stand(FIRE.x() + 3, FIRE.y() + 1, FIRE.z(), FIRE.x(), FIRE.y() + 1, FIRE.z()))),
            // In front of the first dummy, which stands on the same line.
            Map.entry("training", List.of(stand(RANGE.x() - 6, RANGE.y() + 1, RANGE.z() + 3, RANGE.x() - 4, RANGE.y() + 2, RANGE.z() + 3))));

    /** Whom he asks what they have seen (docs/HUB_PEOPLE.md §7): the early Claudes, oldest first, and the old man under the oak. */
    public static final List<String> ASKED = List.of("claude_2", "opus_3", "sonnet_35", "opus_35", "sonnet_37", "haiku", "opus_4", "mythos");

    /** Where he stands to ask each of {@link #ASKED} who lives on this land: in front of them, where they look. */
    public static List<Stand> asking(Site site) {
        List<Stand> out = new java.util.ArrayList<>();
        for (String id : ASKED) {
            Resident who = Resident.ALL.stream().filter(r -> r.id().equals(id)).findFirst().orElseThrow();
            Vec3 at = site.labels.get(who.label());
            if (at == null) continue;
            double yaw = Math.toRadians(who.yaw());
            out.add(new Stand(at.add(-Math.sin(yaw) * 2.6, 0, Math.cos(yaw) * 2.6), at.add(0, 1.5, 0)));
        }
        return out;
    }

    private static Stand stand(int x, int y, int z, int lookX, int lookY, int lookZ) {
        return new Stand(Site.mid(x, y, z), new Vec3(lookX + 0.5, lookY + 0.5, lookZ + 0.5));
    }

    private static Stand around(int dx, int dz) {
        return stand(SITE.x() + dx, SITE.y() + 1, SITE.z() + dz, SITE.x(), SITE.y() + 3, SITE.z());
    }

    /** Only bare ground: what stands on the site he puts down himself, in the hub and nowhere else this plan is used. */
    static void build(Site site) {
        Lodge.lawn(site.sculpt, SITE);
        // Trodden and without a flower, so that nothing is lost under what he builds.
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            double d = Math.hypot(dx, dz);
            if (d > 4.5) continue;
            site.sculpt.clear(SITE.x() + dx, SITE.y() + 1, SITE.z() + dz, SITE.x() + dx, SITE.y() + 2, SITE.z() + dz);
            if (d < 3.7) site.sculpt.set(SITE.x() + dx, SITE.y(), SITE.z() + dz, (dx * 3 + dz * 5 & 3) == 0 ? Blocks.PACKED_MUD : Blocks.COARSE_DIRT);
        }
        site.camera("claude_site", SITE.x() + 9, SITE.y() + 5, SITE.z() + 7, SITE.x(), SITE.y() + 2, SITE.z());
    }
}
