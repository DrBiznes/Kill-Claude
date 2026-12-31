package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.Errand;
import com.killclaude.subagent.Find;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Outfit;
import com.killclaude.subagent.Postcard;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.subagent.Things;
import com.mojang.serialization.JsonOps;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
        Herd.One scout = new Herd.One(SubagentKind.FORK, SubagentSkin.MOSS), later = new Herd.One("juggler", "plaid", "glitter");
        Herd herd = new Herd(List.of(scout, scout, later, new Herd.One("Not An Id!", "clay", "")), scout.key(), List.of("gold", "gold", "???"), 1, Things.NONE);
        check(helper, herd.all().equals(List.of(scout, later)), "kept " + herd.all());
        check(helper, herd.paints().equals(List.of("gold")), "paints " + herd.paints());
        check(helper, later.isA() == null && later.look() != null, "a kind of a later build is known here");
        check(helper, new Herd(List.of(scout), "carry.clay", List.of(), 0, Things.NONE).with().isEmpty(), "one comes along that nobody owns");
        Tag tag = Herd.PART.codec().encodeStart(NbtOps.INSTANCE, herd).getOrThrow();
        check(helper, Herd.PART.codec().parse(NbtOps.INSTANCE, tag).getOrThrow().equals(herd), "it comes back as something else");
        // Every kind in every skin one can be found in, painted and dressed, is kept.
        List<Herd.One> all = new ArrayList<>();
        for (SubagentKind kind : SubagentKind.values()) for (SubagentSkin skin : SubagentSkin.values()) if (!skin.earned()) all.add(new Herd.One(kind.id(), skin.id(), "terracotta", false, "propeller", "stripes", "WWWWWWWWWWWWWWWW", "travelling", 9999, 9999, 9999, "scroll_pack", 9999));
        Herd full = new Herd(all, "", List.of(), 0, new Things(Errand.SHOPPING.brings(), Errand.DIGGING.brings(), Errand.TRAVELLING.brings(), List.of()));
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
        Things parcel = new Things(List.of(), List.of(), List.of(), List.of(new Things.News("wizard.clay", Errand.SHOPPING.id(), Errand.SHOPPING.brings().getFirst())));
        Herd herd = new Herd(old, "carry.clay", List.of(), 0, parcel);
        List<String> keys = herd.all().stream().map(Herd.One::key).toList();
        check(helper, keys.size() == old.size() && new HashSet<>(keys).size() == keys.size(), "kept " + keys);
        check(helper, keys.subList(0, 5).equals(List.of("fork.clay", "dragon.clay", "storm.clay", "sprout.clay", "black_hole.clay")), "renamed to " + keys);
        check(helper, keys.get(6).equals("black_hole.moss") && keys.get(7).equals("rocket.clay") && keys.get(8).equals("search.clay"), "renamed to " + keys);
        // The second in clay is one they had in no skin, and it is the one that comes along, as it was.
        Herd.One second = herd.all().get(5);
        check(helper, second.skin().equals("clay") && second.isA() != null && herd.with().equals(second.key()), "the second one is " + second + ", along is " + herd.with());
        check(helper, herd.all().get(4).paint().equals("gold"), "the paint came off");
        check(helper, herd.things().news().getFirst().key().equals("storm.clay"), "the parcel is with " + herd.things().news().getFirst().key());
        check(helper, new Herd(herd.all(), herd.with(), herd.paints(), 0, herd.things()).equals(herd), "it changes again the next time");
        helper.succeed();
    }

    /** Nobody runs into a wall, sleeps in one, or plays under a tree. */
    @GameTest(template = "empty")
    public static void theRanchHasRoom(GameTestHelper helper) {
        for (boolean after : new boolean[] {false, true}) {
            Site site = Levels.get(HubLayout.LAND.id(after)).join();
            for (Vec3 bed : HubRanch.BEDS) check(helper, site.volume.isAir((int) Math.floor(bed.x), (int) bed.y + 1, (int) Math.floor(bed.z)), site.id + ": no room over the bed at " + bed);
            for (BlockPos pot : HubRanch.POTS) check(helper, site.volume.at(pot.getX(), pot.getY(), pot.getZ()).is(Blocks.CAULDRON), site.id + ": no pot at " + pot);
            for (Vec3 find : HubRanch.FINDS) check(helper, site.volume.isFull((int) Math.floor(find.x), (int) find.y - 1, (int) Math.floor(find.z)) && !site.volume.isFull((int) Math.floor(find.x), (int) find.y, (int) Math.floor(find.z)), site.id + ": no room for what is dug up at " + find);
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

    /** What they bring is always new, never more than three wait, and whoever is along or in its bundle stays where it is. */
    @GameTest(template = "empty")
    public static void errandsBringNewThings(GameTestHelper helper) {
        Herd.One along = new Herd.One(SubagentKind.BLACK_HOLE, SubagentSkin.CLAY), bundle = new Herd.One("parry", "clay", "", true, "", "", "");
        List<Herd.One> all = List.of(along, bundle, new Herd.One(SubagentKind.FORK, SubagentSkin.CLAY), new Herd.One(SubagentKind.DRAGON, SubagentSkin.CLAY), new Herd.One(SubagentKind.SPROUT, SubagentSkin.CLAY), new Herd.One(SubagentKind.STORM, SubagentSkin.CLAY));
        Herd herd = new Herd(all, along.key(), List.of(), 0, Things.NONE);
        check(helper, new Herd(List.of(along, bundle), along.key(), List.of(), 0, Things.NONE).back(1, 3).things().news().isEmpty(), "nobody was free, and somebody went");
        check(helper, herd.back(1, 1).things().news().size() == 1, "one branch is not one errand");
        int there = Errand.SHOPPING.brings().size() + Errand.DIGGING.brings().size() + Errand.TRAVELLING.brings().size(), runs = 0;
        Set<String> seen = new HashSet<>();
        while (seen.size() < there) {
            if (++runs > there) {
                helper.fail("only " + seen.size() + " things after " + runs + " runs");
                return;
            }
            herd = herd.back(runs, 3).back(runs + 1000, 3);
            check(helper, herd.things().news().size() == Math.min(3, there - seen.size()), herd.things().news().size() + " wait");
            for (Things.News news : herd.things().news()) {
                check(helper, !news.key().equals(along.key()) && !news.key().equals(bundle.key()), news.key() + " was away");
                check(helper, seen.add(news.errand() + news.what()), news.what() + " a second time");
                herd = new Herd(herd.all(), herd.with(), herd.paints(), 0, herd.things().taken(news.key()));
            }
        }
        check(helper, herd.back(5, 3).equals(herd), "something is brought when there is nothing left");
        check(helper, HubRanch.FINDS.size() == Find.values().length && HubRanch.HATS.size() == Clothes.all(true).length && HubRanch.HATS.size() == Clothes.all(false).length, "not everything has its place");
        for (Postcard card : Postcard.values()) check(helper, RanchGameTests.class.getResource("/assets/killclaude/textures/gui/postcard/" + card.id() + ".png") != null, "no picture for " + card);
        check(helper, Outfit.clean("  §4A\nvery long name indeed ").equals("4Avery long name"), Outfit.clean("  §4A\nvery long name indeed "));
        helper.succeed();
    }

    /** Whoever was sent somewhere goes first and goes there, and nobody has more wins than runs. */
    @GameTest(template = "empty")
    public static void errandsAreSent(GameTestHelper helper) {
        Herd.One sent = new Herd.One("fork", "clay", "", false, "", "", "", Errand.TRAVELLING.id(), 0, 0, 0, "", 0);
        List<Herd.One> all = List.of(new Herd.One(SubagentKind.BLACK_HOLE, SubagentSkin.CLAY), sent, new Herd.One(SubagentKind.DRAGON, SubagentSkin.CLAY), new Herd.One(SubagentKind.SPROUT, SubagentSkin.CLAY));
        for (int seed = 0; seed < 40; seed++) {
            Things.News news = new Herd(all, "", List.of(), 0, Things.NONE).back(seed, 1).things().news().getFirst();
            check(helper, news.key().equals(sent.key()) && news.from() == Errand.TRAVELLING, "with seed " + seed + " went " + news);
        }
        Things cards = new Things(List.of(), List.of(), Errand.TRAVELLING.brings(), List.of());
        Things.News other = new Herd(all, "", List.of(), 0, cards).back(3, 1).things().news().getFirst();
        check(helper, other.from() != Errand.TRAVELLING, "it went where nothing is left: " + other);
        check(helper, new Herd.One("black_hole", "clay", "", false, "", "", "", "", 2, 9, -4, "", 0).wins() == 2, "more wins than runs");
        helper.succeed();
    }

    /** Each world has a finding task of its own, and the board has a column for each errand and nothing beside them. */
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
        net.minecraft.core.BlockPos corner = net.minecraft.core.BlockPos.containing(com.killclaude.rooms.content.hub.HubRanch.ERRANDS).offset(0, -1, -1);
        for (int i = 0; i < Errand.values().length * com.killclaude.rooms.content.hub.HubRanch.ERRAND_WIDE; i++) {
            check(helper, com.killclaude.rooms.content.hub.HubRanch.errandAt(corner.offset(i, 0, 0)) == i / com.killclaude.rooms.content.hub.HubRanch.ERRAND_WIDE, "column " + i + " of the errand board");
        }
        check(helper, com.killclaude.rooms.content.hub.HubRanch.errandAt(corner.offset(-1, 0, 0)) < 0 && com.killclaude.rooms.content.hub.HubRanch.errandAt(corner.offset(6, 0, 0)) < 0 && com.killclaude.rooms.content.hub.HubRanch.errandAt(corner.offset(0, -3, 0)) < 0, "the board's posts or foot take a click");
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
        check(helper, Clothes.all(true).length == HubRanch.HATS.size() && Clothes.all(false).length == HubRanch.HATS.size(), "the wardrobe has no hook for each");
        check(helper, Outfit.whole(hat, scarf, Clothes.LEAF_CAPE) == GearSet.GARDENER && Outfit.whole(hat, scarf, Clothes.BEDROLL) == null, "what a whole set is");
        helper.succeed();
    }
}
