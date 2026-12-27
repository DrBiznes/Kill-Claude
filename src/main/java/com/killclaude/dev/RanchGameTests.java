package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The ranch (docs/SUBAGENTS.md §6): what is kept of a player's Subagents, and that its places are free. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class RanchGameTests {
    private RanchGameTests() {}

    @GameTest(template = "empty")
    public static void herdIsKept(GameTestHelper helper) {
        Herd.One scout = new Herd.One(SubagentKind.SCOUT, SubagentSkin.MOSS), later = new Herd.One("juggler", "plaid", "glitter");
        Herd herd = new Herd(List.of(scout, scout, later, new Herd.One("Not An Id!", "clay", "")), scout.key(), List.of("gold", "gold", "???"), 1, 2);
        check(helper, herd.all().equals(List.of(scout, later)), "kept " + herd.all());
        check(helper, herd.paints().equals(List.of("gold")), "paints " + herd.paints());
        check(helper, later.isA() == null && later.look() != null, "a kind of a later build is known here");
        check(helper, new Herd(List.of(scout), "carry.clay", List.of(), 0, 0).with().isEmpty(), "one comes along that nobody owns");
        Tag tag = Herd.PART.codec().encodeStart(NbtOps.INSTANCE, herd).getOrThrow();
        check(helper, Herd.PART.codec().parse(NbtOps.INSTANCE, tag).getOrThrow().equals(herd), "it comes back as something else");
        // Every kind in every skin, painted, is kept.
        List<Herd.One> all = new ArrayList<>();
        for (SubagentKind kind : SubagentKind.values()) for (SubagentSkin skin : SubagentSkin.values()) all.add(new Herd.One(kind.id(), skin.id(), "terracotta"));
        check(helper, new Herd(all, "", List.of(), 0, 0).all().size() == all.size(), "not all of them fit");
        helper.succeed();
    }

    /** Nobody runs into a wall, sleeps in one, or plays under a tree. */
    @GameTest(template = "empty")
    public static void theRanchHasRoom(GameTestHelper helper) {
        for (boolean after : new boolean[] {false, true}) {
            Site site = Levels.get(HubLayout.LAND.id(after)).join();
            for (Vec3 bed : HubRanch.BEDS) check(helper, site.volume.isAir((int) Math.floor(bed.x), (int) bed.y + 1, (int) Math.floor(bed.z)), site.id + ": no room over the bed at " + bed);
            for (BlockPos pot : HubRanch.POTS) check(helper, site.volume.at(pot.getX(), pot.getY(), pot.getZ()).is(Blocks.CAULDRON), site.id + ": no pot at " + pot);
            int feet = (int) HubRanch.MIDDLE.y;
            for (int x = (int) (HubRanch.MIDDLE.x - HubRanch.RUN); x < HubRanch.MIDDLE.x + HubRanch.RUN; x++) {
                for (int z = (int) (HubRanch.MIDDLE.z - HubRanch.RUN); z < HubRanch.MIDDLE.z + HubRanch.RUN; z++) {
                    int px = x, pz = z;
                    if (Math.hypot(x + 0.5 - HubRanch.MIDDLE.x, z + 0.5 - HubRanch.MIDDLE.z) > HubRanch.RUN || HubRanch.TAKEN.stream().anyMatch(box -> box.contains(px + 0.5, feet + 0.5, pz + 0.5))) continue;
                    check(helper, site.volume.isFull(x, feet - 1, z), site.id + ": no ground at " + x + " " + z);
                    check(helper, !site.volume.isFull(x, feet + 1, z), site.id + ": something stands in the meadow at " + x + " " + z);
                }
            }
        }
        helper.succeed();
    }

    /** Every find is new, kinds you miss come first, a super rare one is never far off, and a skin that lives elsewhere isn't found here. */
    @GameTest(template = "empty")
    public static void findsAreNew(GameTestHelper helper) {
        for (long seed = 0; seed < 20; seed++) {
            Herd herd = Herd.NONE;
            int since = 0;
            for (int i = 0; i < 80; i++) {
                String layer = i % 2 == 0 ? "terraces" : "sandbox";
                Herd next = herd.found(seed * 1000 + i, layer);
                if (next.all().size() == herd.all().size()) {
                    helper.fail("nothing found with " + herd.all().size());
                    return;
                }
                Herd.One one = next.all().getLast();
                check(helper, one.wrapped() && next.without() == 0, "found " + one);
                check(helper, one.found() != (i % 2 == 0 ? SubagentSkin.SAND : SubagentSkin.MOSS), one + " in " + layer);
                Herd had = herd;
                boolean missing = java.util.Arrays.stream(SubagentKind.values()).anyMatch(k -> k.rare() == one.isA().rare() && had.all().stream().noneMatch(o -> o.isA() == k));
                check(helper, !missing || had.all().stream().noneMatch(o -> o.isA() == one.isA()), "another " + one.kind() + " before all kinds were found");
                since = one.isA().rare() ? 0 : since + 1;
                check(helper, since <= 12, "no super rare one in " + since);
                herd = next;
                if (next.all().size() == 60) break;
            }
        }
        helper.succeed();
    }
}
