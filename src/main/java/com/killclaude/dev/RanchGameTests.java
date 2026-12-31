package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.ranch.Building;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Outfit;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import com.mojang.serialization.JsonOps;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.AABB;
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
        Herd.One scout = new Herd.One(SubagentKind.FORK, SubagentSkin.MOSS), later = new Herd.One("juggler", "plaid", "glitter");
        Herd herd = new Herd(List.of(scout, scout, later, new Herd.One("Not An Id!", "clay", "")), scout.key(), List.of("gold", "gold", "???"), 1, List.of("crown", "crown", "Not An Id!"));
        check(helper, herd.all().equals(List.of(scout, later)), "kept " + herd.all());
        check(helper, herd.paints().equals(List.of("gold")), "paints " + herd.paints());
        check(helper, herd.clothes().equals(List.of("crown")) && herd.has(Clothes.CROWN) && !herd.has(Clothes.STRAW), "clothes " + herd.clothes());
        check(helper, later.isA() == null && later.look() != null, "a kind of a later build is known here");
        check(helper, new Herd(List.of(scout), "carry.clay", List.of(), 0, List.of()).with().isEmpty(), "one comes along that nobody owns");
        Tag tag = Herd.PART.codec().encodeStart(NbtOps.INSTANCE, herd).getOrThrow();
        check(helper, Herd.PART.codec().parse(NbtOps.INSTANCE, tag).getOrThrow().equals(herd), "it comes back as something else");
        // Every kind in every skin one can be found in, painted and dressed, is kept.
        List<Herd.One> all = new ArrayList<>();
        for (SubagentKind kind : SubagentKind.values()) for (SubagentSkin skin : SubagentSkin.values()) if (!skin.earned()) all.add(new Herd.One(kind.id(), skin.id(), "terracotta", false, "propeller", "stripes", "WWWWWWWWWWWWWWWW", 9999, 9999, "scroll_pack", 9999));
        Herd full = new Herd(all, "", List.of(), 0, Stream.of(Clothes.shop()).map(Clothes::id).toList());
        check(helper, full.all().size() == all.size(), "not all of them fit");
        int bytes = Herd.PART.codec().encodeStart(JsonOps.INSTANCE, full).getOrThrow().toString().getBytes(StandardCharsets.UTF_8).length;
        check(helper, bytes < 23 * 1024, "everything there is takes " + bytes + " bytes");
        helper.succeed();
    }

    /** A profile of an earlier version: the old nine are the new ones, and whoever would be a second of a kind in a skin is another kind. */
    @GameTest(template = "empty")
    public static void oldKindsBecomeNew(GameTestHelper helper) {
        Herd.One fetch = new Herd.One("fetch", "clay", "gold"), carry = new Herd.One("carry", "clay", ""), distract = new Herd.One("distract", "moss", "");
        List<Herd.One> old = List.of(new Herd.One("scout", "clay", ""), new Herd.One("torch", "clay", ""), new Herd.One("wizard", "clay", ""), new Herd.One("medic", "clay", ""),
                fetch, carry, distract, new Herd.One("rocket", "clay", ""), new Herd.One("search", "clay", ""));
        Herd herd = new Herd(old, "carry.clay", List.of(), 0, List.of());
        List<String> keys = herd.all().stream().map(Herd.One::key).toList();
        check(helper, keys.size() == old.size() && new HashSet<>(keys).size() == keys.size(), "kept " + keys);
        check(helper, keys.subList(0, 5).equals(List.of("fork.clay", "dragon.clay", "storm.clay", "sprout.clay", "black_hole.clay")), "renamed to " + keys);
        check(helper, keys.get(6).equals("black_hole.moss") && keys.get(7).equals("rocket.clay") && keys.get(8).equals("search.clay"), "renamed to " + keys);
        // The second in clay is one they had in no skin, and it is the one that comes along, as it was.
        Herd.One second = herd.all().get(5);
        check(helper, second.skin().equals("clay") && second.isA() != null && herd.with().equals(second.key()), "the second one is " + second + ", along is " + herd.with());
        check(helper, herd.all().get(4).paint().equals("gold"), "the paint came off");
        check(helper, new Herd(herd.all(), herd.with(), herd.paints(), 0, herd.clothes()).equals(herd), "it changes again the next time");
        helper.succeed();
    }

    /** Nobody runs into a wall, sleeps in one, or plays under a tree. */
    @GameTest(template = "empty")
    public static void theRanchHasRoom(GameTestHelper helper) {
        for (boolean after : new boolean[] {false, true}) {
            Site site = Levels.get(HubLayout.LAND.id(after)).join();
            for (Vec3 bed : HubRanch.BEDS) check(helper, site.volume.isAir((int) Math.floor(bed.x), (int) bed.y + 1, (int) Math.floor(bed.z)), site.id + ": no room over the bed at " + bed);
            int feet = (int) HubRanch.MIDDLE.y;
            List<AABB> taken = RanchSites.taken(Building::first);
            for (int x = (int) (HubRanch.MIDDLE.x - HubRanch.RUN); x < HubRanch.MIDDLE.x + HubRanch.RUN; x++) {
                for (int z = (int) (HubRanch.MIDDLE.z - HubRanch.RUN); z < HubRanch.MIDDLE.z + HubRanch.RUN; z++) {
                    int px = x, pz = z;
                    if (Math.hypot(x + 0.5 - HubRanch.MIDDLE.x, z + 0.5 - HubRanch.MIDDLE.z) > HubRanch.RUN || taken.stream().anyMatch(box -> box.contains(px + 0.5, feet + 0.5, pz + 0.5))) continue;
                    check(helper, site.volume.isFull(x, feet - 1, z), site.id + ": no ground at " + x + " " + z);
                    check(helper, !site.volume.isFull(x, feet + 1, z), site.id + ": something stands in the meadow at " + x + " " + z);
                }
            }
        }
        helper.succeed();
    }

    /** Each world has a finding task of its own. */
    /** Whoever stands at the bench upstairs in the house is at the ranch, or the book would refuse every click there. */
    @GameTest(template = "empty")
    public static void theHouseIsTheRanch(GameTestHelper helper) {
        var bench = com.killclaude.rooms.content.hub.HubRanch.BENCH;
        helper.assertTrue(com.killclaude.rooms.content.hub.HubRanch.on(bench.getX() + 2.5, bench.getZ() + 0.5), "the bench is off the ranch");
        helper.assertTrue(Math.abs(bench.getY() - com.killclaude.rooms.content.hub.HubRanch.MIDDLE.y) < 12, "the bench is too high up");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void worldsHaveTheirTask(GameTestHelper helper) {
        java.util.Set<com.killclaude.subagent.Lost.Task> seen = new java.util.HashSet<>();
        for (com.killclaude.layout.Layer layer : com.killclaude.layout.Layers.ALL) {
            com.killclaude.subagent.Lost.Task first = com.killclaude.subagent.Lost.taskOf(layer.id(), 1);
            for (long seed = 2; seed < 20; seed++) check(helper, com.killclaude.subagent.Lost.taskOf(layer.id(), seed) == first, layer.id() + " has more than one task");
            check(helper, seen.add(first), layer.id() + " has the task of another world: " + first);
        }
        // A tune (ECHO) was The Cache's and is no world's now: the playground still has it.
        check(helper, seen.size() == com.killclaude.subagent.Lost.Task.values().length - 1 && !seen.contains(com.killclaude.subagent.Lost.Task.ECHO), "a task no world has: " + seen);
        helper.succeed();
    }

    /** Every find is new, the kind that was helped is the kind that moves in, and a skin that lives elsewhere isn't found here. */
    @GameTest(template = "empty")
    public static void findsAreNew(GameTestHelper helper) {
        SubagentKind[] kinds = SubagentKind.values();
        for (long seed = 0; seed < 20; seed++) {
            Herd herd = Herd.NONE;
            for (int i = 0; i < 80; i++) {
                String layer = i % 2 == 0 ? "terraces" : "sandbox";
                SubagentKind wanted = i % 3 == 0 ? null : kinds[(int) ((seed + i) % kinds.length)];
                Herd next = herd.found(seed * 1000 + i, layer, wanted);
                if (next.all().size() == herd.all().size()) {
                    helper.fail("nothing found with " + herd.all().size());
                    return;
                }
                Herd.One one = next.all().getLast();
                check(helper, one.wrapped() && next.without() == 0, "found " + one);
                check(helper, one.found() != (i % 2 == 0 ? SubagentSkin.SAND : SubagentSkin.MOSS), one + " in " + layer);
                Herd had = herd;
                long free = java.util.Arrays.stream(SubagentSkin.values()).filter(skin -> wanted != null && !skin.earned() && skin != SubagentSkin.MOSS && skin != SubagentSkin.SAND && !had.has(wanted, skin)).count();
                check(helper, free == 0 || one.isA() == wanted, "helped a " + wanted + " and got " + one);
                if (wanted == null) {
                    boolean missing = java.util.Arrays.stream(kinds).anyMatch(k -> had.all().stream().noneMatch(o -> o.isA() == k));
                    check(helper, !missing || had.all().stream().noneMatch(o -> o.isA() == one.isA()), "another " + one.kind() + " before all kinds were found");
                }
                herd = next;
                if (next.all().size() == 60) break;
            }
        }
        helper.succeed();
    }

    /** What is carved buys a set: the hat wants the crest too, nothing is made twice or for free, and it is all kept. */
    @GameTest(template = "empty")
    public static void outfitsAreMade(GameTestHelper helper) {
        for (GearSet set : GearSet.values()) {
            check(helper, set.pieces().size() == 3 && set.pieces().stream().map(Clothes::slot).distinct().count() == 3, set + " is " + set.pieces());
            check(helper, com.killclaude.layout.Layers.find(set.world()) != null, "no world " + set.world());
        }
        Clothes hat = Clothes.FLOWER_CROWN, scarf = Clothes.VINE_SCARF;
        Gear gear = Gear.NONE.carved(GearSet.GARDENER, 7, 0);
        check(helper, !gear.canMake(hat) && gear.make(hat).equals(gear), "a hat without its crest");
        gear = gear.make(scarf);
        check(helper, gear.has(scarf) && gear.scraps(GearSet.GARDENER) == 5 && !gear.canMake(scarf), "after the scarf " + gear);
        gear = gear.carved(GearSet.GARDENER, 0, 1).make(hat);
        check(helper, gear.has(hat) && gear.scraps(GearSet.GARDENER) == 0 && gear.crests(GearSet.GARDENER) == 0, "after the hat " + gear);
        check(helper, !gear.canMake(Clothes.BUCKET_HELM) && !Gear.NONE.canMake(Clothes.STRAW), "something from nothing");
        Tag tag = Gear.PART.codec().encodeStart(NbtOps.INSTANCE, gear).getOrThrow();
        check(helper, Gear.PART.codec().parse(NbtOps.INSTANCE, tag).getOrThrow().equals(gear), "it comes back as something else");
        for (Clothes piece : Clothes.shop()) check(helper, piece.set() == null && piece.slot() != Clothes.Slot.BACK, "the shop sells " + piece);
        check(helper, Outfit.clean("  §4A\nvery long name indeed ").equals("4Avery long name"), Outfit.clean("  §4A\nvery long name indeed "));
        check(helper, new Herd.One("black_hole", "clay", "", false, "", "", "", 2, 9, "", 0).wins() == 2, "more wins than runs");
        check(helper, Outfit.whole(hat, scarf, Clothes.LEAF_CAPE) == GearSet.GARDENER && Outfit.whole(hat, scarf, Clothes.BEDROLL) == null, "what a whole set is");
        helper.succeed();
    }
}
