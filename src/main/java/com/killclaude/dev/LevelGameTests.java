package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.director.Economy;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.level.LevelChecks;
import com.killclaude.rooms.level.Reachable;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.sets.Layouts;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.level.ChestDeal;
import com.killclaude.rooms.level.SiteLoot;
import com.killclaude.run.Temperature;
import com.killclaude.run.save.Facts;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sculpted levels, checked without building them in a world (docs/ROOM_KIT.md §14). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LevelGameTests {
    private LevelGameTests() {}

    private static final String BATCH = "levels";

    /** Everything in every level can be reached and left again. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void levelsAreSound(GameTestHelper helper) {
        List<String> problems = TestKit.inEveryLevel(LevelChecks::run);
        // Which platforms go up and down, and what keeps things from under them (ROOM_KIT §5a).
        TestKit.inEveryLevel(com.killclaude.rooms.level.Guards::describe).forEach(line -> KillClaude.LOGGER.info("[levels] lift {}", line));
        problems.forEach(p -> KillClaude.LOGGER.error("[levels] {}", p));
        helper.assertTrue(problems.isEmpty(), problems.size() + " problems in the levels, first: " + (problems.isEmpty() ? "" : problems.get(0)));
        helper.succeed();
    }

    /** A party of four gets four places at the way in of every level, apart from each other and on ground they can stand on. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void aPartyArrivesSpreadOut(GameTestHelper helper) {
        List<String> crowded = TestKit.inEveryLevel(site -> {
            List<String> out = new ArrayList<>();
            List<net.minecraft.world.phys.Vec3> spots = com.killclaude.rooms.level.ArrivalSpots.of(site, site.arrivals.get("in"));
            if (spots.size() < 4) out.add("only " + spots.size() + " places at its way in");
            for (int i = 0; i < spots.size(); i++) {
                for (int j = 0; j < i; j++) if (spots.get(i).distanceTo(spots.get(j)) < com.killclaude.rooms.level.ArrivalSpots.APART) out.add("places " + j + " and " + i + " are on top of each other");
                BlockPos at = BlockPos.containing(spots.get(i).add(0, 0.1, 0));
                if (!site.volume.isOpen(at.getX(), at.getY(), at.getZ()) || !site.volume.isOpen(at.getX(), at.getY() + 1, at.getZ())) out.add("place " + i + " is in a block");
            }
            return out;
        });
        crowded.forEach(p -> KillClaude.LOGGER.info("[levels] {}", p));
        // A branch may start in a doorway. A layer's own map may not.
        List<String> maps = crowded.stream().filter(p -> Layers.maps().stream().anyMatch(map -> p.startsWith(map + ": "))).toList();
        helper.assertTrue(maps.isEmpty(), "no room for a party: " + maps);
        helper.succeed();
    }

    /** Speed alone never gets anyone to a wool that is meant to need rides or the Hookshot. Smaller skips are only logged. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void speedSkipsNoWing(GameTestHelper helper) {
        List<String> whole = TestKit.inEveryLevel(site -> {
            List<String> skips = LevelChecks.skips(site);
            if (!skips.isEmpty()) KillClaude.LOGGER.info("[levels] {}: speed alone reaches {}", site.id, skips);
            return skips.stream().filter(s -> s.startsWith("wool")).toList();
        });
        helper.assertTrue(whole.isEmpty(), "speed alone reaches " + whole);
        helper.succeed();
    }

    /** Whoever comes in with Leap, Wall Kick and Slam still has to open a door before they get to a wool. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void noMoveSkipsAWing(GameTestHelper helper) {
        List<String> open = TestKit.inEveryLevel(LevelChecks::unguarded);
        KillClaude.LOGGER.info("[levels] with every move and no door open, in reach: {}", open);
        helper.assertTrue(open.isEmpty(), "moves alone reach " + open);
        helper.succeed();
    }

    /** The minimap can't tell a glass roof from the sky: every level with a roof has to say so (HUD_AND_UI §3). */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void minimapLooksInside(GameTestHelper helper) {
        for (Wings.Wing wing : Wings.all()) helper.assertTrue(wing.building() || Levels.get(wing.id()).join().mapInside, wing.id() + " would show its roof on the minimap: set mapInside");
        Site hub = Levels.get("terraces").join();
        helper.assertTrue(hub.mapInside(hub.arrivals.get("boss_greenhouse").pos()), "the map shows the Greenhouse's roof");
        helper.assertTrue(!hub.mapInside(hub.arrivals.get("gate_greenhouse").pos()) && !hub.mapInside(hub.arrivals.get("in").pos()), "the map looks inside out on The Terraces");
        helper.succeed();
    }

    /** What a level names stands inside it and has a name, and the big map can show a level without showing the next one (HUD_AND_UI §3). */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void mapsShowOneLevel(GameTestHelper helper) {
        List<String> problems = new ArrayList<>(TestKit.inEveryLevel(site -> {
            List<String> wrong = new ArrayList<>();
            Reachable reach = site.places.isEmpty() ? null : new Reachable(site).flood(BlockPos.containing(site.arrivals.get("in").pos()));
            for (Site.Place place : site.places) {
                BlockPos feet = site.standNear(place.way());
                check(wrong, feet != null, "nowhere to stand at the place " + place.id());
                check(wrong, feet == null || reach.reached(feet), "travelling to the place " + place.id() + " leaves you at " + feet + ", cut off from the rest");
                check(wrong, site.zone().contains(site.world(place.pos())), "the place " + place.id() + " is outside the level");
                check(wrong, net.minecraft.locale.Language.getInstance().has("killclaude.hub.place." + place.id()), "the place " + place.id() + " has no name");
                check(wrong, Layer.of(Levels.at(site.dimension, site.world(place.pos())).id).equals(Layer.of(site.id)), "another level stands at the place " + place.id());
            }
            return wrong;
        }));
        List<Site> run = Levels.ids().stream().map(id -> Levels.get(id).join()).filter(site -> site.dimension == com.killclaude.KcIds.RUN).toList();
        check(problems, !Levels.get("homestead").join().places.isEmpty() && !Levels.get("homestead_before").join().places.isEmpty(), "the hub names no places");
        for (Site a : run) {
            for (Site b : run) {
                // The maps of one world stand on the same ground, one at a time.
                if (a.id.compareTo(b.id) < 0 && !Layer.of(a.id).equals(Layer.of(b.id))) check(problems, !onMap(a).intersects(onMap(b)), a.id + " and " + b.id + " overlap on the map: " + onMap(a) + " and " + onMap(b));
            }
        }
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }

    /** The part of the big map a level takes. It looks north and 50 degrees down, so what is high reaches up over what lies north of it. */
    private static AABB onMap(Site site) {
        AABB zone = site.zone();
        double sin = Math.sin(Math.toRadians(50)), cos = Math.cos(Math.toRadians(50));
        return new AABB(zone.minX, 0, zone.minZ * sin - zone.maxY * cos, zone.maxX, 1, zone.maxZ * sin - zone.minY * cos);
    }

    /** Whatever the seed: three different wings, each with a wool that is really there, and every wing turns up sometimes. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everySeedDealsThreeWings(GameTestHelper helper) {
        for (String map : Levels.mainAreas()) {
            Layer layer = Layers.ofMap(map);
            Site hub = Levels.get(map).join();
            Set<String> seen = new HashSet<>();
            for (long seed = 0; seed < 2000; seed++) {
                Map<String, String> dealt = layer.deal(hub.slots, seed);
                helper.assertTrue(dealt.size() == 3 && new HashSet<>(dealt.values()).size() == 3, map + " seed " + seed + " deals " + dealt);
                seen.addAll(dealt.values());
                // The promise of ROOMS §3b, wherever a map has buildings to choose from.
                if (map.startsWith("terraces") || map.startsWith("sandbox")) helper.assertTrue(dealt.values().stream().anyMatch(wing -> Wings.get(wing).building()), map + " seed " + seed + " opens no building: " + dealt);
            }
            for (String wing : seen) {
                Site home = Wings.get(wing).building() ? hub : Levels.get(wing).join();
                helper.assertTrue(home.wools.containsKey(wing), wing + " has no wool");
            }
            helper.assertTrue(seen.containsAll(hub.slots.stream().filter(Layouts::has).toList()), map + " never deals its set: " + seen);
            helper.assertTrue(seen.containsAll(layer.sealed()), map + " never deals some sealed wing: " + seen);
        }
        helper.succeed();
    }

    /** Every wool has a stand that says how to take it, and every monument has all its parts and nowhere to get stuck. */
    /** Letters of Minecraft's font that are not six pixels wide with their gap. The server has no font to ask. */
    private static int wide(String line) {
        int wide = 0;
        // Without a client a button reads as its name. A player sees its cap (client/hud/KeyCaps): SHIFT and SPACE are the wide ones.
        for (var cap : java.util.Map.of("key.sneak", 24, "key.jump", 24, "key.use", 10, "key.attack", 10).entrySet()) {
            while (line.contains(cap.getKey())) {
                line = line.replaceFirst(java.util.regex.Pattern.quote(cap.getKey()), "");
                wide += cap.getValue();
            }
        }
        for (char c : line.toCharArray()) wide += "i!,.:;|'".indexOf(c) >= 0 ? 2 : c == 'l' || c == '`' ? 3 : " It[]".indexOf(c) >= 0 ? 4 : "fk<>(){}\"*".indexOf(c) >= 0 ? 5 : c == '@' || c == '~' || c == '▼' ? 7 : 6;
        return wide;
    }

    /** A sign shows only what fits on the line, and drops the words after it without a trace. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void signsShowEveryWord(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (String id : Levels.ids()) {
            Site site = Levels.get(id).join();
            for (var entry : site.volume.blockEntities().long2ObjectEntrySet()) {
                net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.of(entry.getLongKey());
                var block = site.authored(at).getBlock();
                if (!(block instanceof net.minecraft.world.level.block.SignBlock)) continue;
                int room = block instanceof net.minecraft.world.level.block.CeilingHangingSignBlock || block instanceof net.minecraft.world.level.block.WallHangingSignBlock ? 60 : 90;
                for (var message : entry.getValue().getCompound("front_text").getList("messages", net.minecraft.nbt.Tag.TAG_STRING)) {
                    var line = net.minecraft.network.chat.Component.Serializer.fromJson(message.getAsString(), helper.getLevel().registryAccess());
                    if (line != null) check(problems, wide(line.getString()) <= room, id + ": the sign at " + at.toShortString() + " has no room for \"" + line.getString() + "\"");
                }
            }
        }
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }

    /** Text in the air says something on every line it promises (rooms/text). */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void floatingTextIsWritten(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        int texts = 0;
        for (String id : Levels.ids()) {
            Site site = Levels.get(id).join();
            for (var entry : site.volume.blockEntities().long2ObjectEntrySet()) {
                net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.of(entry.getLongKey());
                if (!site.authored(at).is(com.killclaude.rooms.text.TextModule.BLOCK.get())) continue;
                texts++;
                for (String key : com.killclaude.rooms.text.FloatingTextEntity.keys(entry.getValue())) {
                    check(problems, net.minecraft.locale.Language.getInstance().has(key), id + ": the text at " + at.toShortString() + " has no " + key);
                }
            }
        }
        check(problems, texts > 0, "no level has any text");
        helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void woolsAndMonumentsAreWhole(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (String id : Levels.ids()) {
            Site site = Levels.get(id).join();
            site.wools.forEach((wing, wool) -> {
                Site.Stand stand = site.stands.get(wing);
                check(problems, stand != null && stand.wool().equals(wool), id + ": the wool of " + wing + " has no stand");
                if (stand == null) return;
                check(problems, site.authored(wool).isAir(), id + ": something stands where the wool of " + wing + " goes");
                check(problems, site.authored(wool.above(2)).is(net.minecraft.world.level.block.Blocks.BIRCH_HANGING_SIGN), id + ": no sign over the wool of " + wing);
                for (int out = 2; out <= 4; out++) {
                    net.minecraft.core.BlockPos front = wool.relative(stand.front(), out);
                    check(problems, site.volume.isOpen(front.getX(), front.getY(), front.getZ()), id + ": the wool of " + wing + " can't come out, " + front.toShortString() + " is in the way");
                }
            });
            if (!Levels.mainAreas().contains(id)) continue;
            check(problems, site.dial != null && site.dial.sockets().size() == 3 && site.dial.marks().size() == 12, id + ": the monument is not whole");
            if (site.dial == null) continue;
            Set<net.minecraft.core.BlockPos> beds = new HashSet<>();
            int soil = 0;
            for (Site.Socket socket : site.dial.sockets()) {
                check(problems, socket.cells().size() == 8 && socket.bed().size() > 10, id + ": a socket is missing cells or flowers");
                for (var cell : socket.cells()) {
                    check(problems, site.authored(cell).is(com.killclaude.rooms.block.RoomBlocks.WOOL_SOCKET.get()), id + ": something covers the socket at " + cell.toShortString());
                }
                soil += socket.bed().size();
                beds.addAll(socket.bed());
            }
            check(problems, beds.size() == soil, id + ": two sockets share a bed");
            for (long trap : site.traps) {
                var at = net.minecraft.core.BlockPos.of(trap).getCenter().subtract(site.dial.centre());
                check(problems, at.horizontalDistance() > com.killclaude.rooms.style.Monument.RADIUS || Math.abs(at.y) > 6, id + ": stuck on the monument at " + net.minecraft.core.BlockPos.of(trap).toShortString());
            }
        }
        problems.forEach(p -> KillClaude.LOGGER.error("[levels] {}", p));
        helper.assertTrue(problems.isEmpty(), problems.size() + " problems, first: " + (problems.isEmpty() ? "" : problems.get(0)));
        helper.succeed();
    }

    private static void check(List<String> problems, boolean fine, String otherwise) {
        if (!fine) problems.add(otherwise);
    }

    /** Whatever the seed: money can be spent right by the combat shrine, there is one golden chest where a spot is hidden, and each other kind at least once. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everySeedDealsChests(GameTestHelper helper) {
        for (String map : Levels.mainAreas()) {
            Site hub = Levels.get(map).join();
            helper.assertTrue(hub.shrines.stream().map(Site.Shrine::kind).distinct().count() == 2, map + " lacks a shrine");
            Set<String> used = new HashSet<>();
            // The best two are behind moves where the map has secrets, and then now and then one in the open is golden too.
            boolean secrets = hub.secrets.stream().map(Site.Secret::move).distinct().count() >= 2;
            for (long seed = 0; seed < 500; seed++) {
                Map<Site.ChestSpot, ChestKind> dealt = ChestDeal.deal(hub, seed, 0);
                long small = dealt.values().stream().filter(s -> s == ChestKind.SMALL).count(), golden = dealt.values().stream().filter(s -> s == ChestKind.GOLDEN).count();
                helper.assertTrue(dealt.size() == Economy.CHESTS, map + " seed " + seed + " fills " + dealt.size());
                helper.assertTrue(small >= Economy.STARTERS && (secrets ? golden >= 1 && golden <= 2 : golden == 1) && dealt.values().containsAll(List.of(ChestKind.LARGE, ChestKind.WEAPON, ChestKind.MEDICAL)), map + " seed " + seed + " deals " + dealt.values());
                long weapon = dealt.values().stream().filter(s -> s == ChestKind.WEAPON).count();
                helper.assertTrue(weapon >= 1 && weapon <= 2, map + " seed " + seed + " deals " + weapon + " weapon chests");
                helper.assertTrue(dealt.equals(ChestDeal.deal(hub, seed, 0)), map + " seed " + seed + " deals two ways");
                dealt.keySet().forEach(c -> used.add(c.id()));
                helper.assertTrue(ChestDeal.deal(hub, seed, 1).size() == dealt.size() + 1 && ChestDeal.deal(hub, seed, 9).size() == dealt.size() + Economy.MORE_CHESTS, map + " seed " + seed + ": luck brings the wrong number");
            }
            helper.assertTrue(hub.chestSpots.size() >= 2 * Economy.CHESTS, map + " has only " + hub.chestSpots.size() + " spots, so its chests stand where they stood last time");
            helper.assertTrue(used.size() == hub.chestSpots.size() + hub.secrets.size(), map + " never uses some spots");
        }
        helper.succeed();
    }

    /** Whatever a run remembers about a spot is noted under the spot's id: each is there once, and can be the name of a fact. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void whatRunsRememberHasAName(GameTestHelper helper) {
        for (String id : Levels.ids()) {
            Site site = Levels.get(id).join();
            Facts.Place facts = new Facts().at(site.id);
            site.fights.forEach(f -> named(helper, facts, site, "fight", f.id()));
            site.chests.forEach(c -> named(helper, facts, site, "chest", c.id()));
            site.chestSpots.forEach(c -> named(helper, facts, site, "loot_chest", c.id()));
            site.goods.forEach(g -> named(helper, facts, site, "goods", g.id()));
            site.supplies.forEach(s -> named(helper, facts, site, "supply", s.id()));
            site.shrines.forEach(s -> named(helper, facts, site, "shrine", s.id()));
            site.smiles.forEach(s -> named(helper, facts, site, "smile", s.id()));
        }
        helper.succeed();
    }

    private static void named(GameTestHelper helper, Facts.Place facts, Site site, String kind, String id) {
        helper.assertTrue(facts.mark(kind, id), site.id + " has two of " + kind + " \"" + id + "\"");
    }

    /** The size of a level is remembered, but not past the next block that makes it bigger. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void boundsFollowTheBlocks(GameTestHelper helper) {
        com.killclaude.rooms.sculpt.Volume volume = new com.killclaude.rooms.sculpt.Volume();
        var stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        volume.set(1, 1, 1, stone);
        volume.bounds()[0] = -999;
        helper.assertTrue(java.util.Arrays.equals(volume.bounds(), new int[] {0, 0, 0, 15, 15, 15}), "bounds of one section");
        volume.set(-1, 40, 1, stone);
        helper.assertTrue(java.util.Arrays.equals(volume.bounds(), new int[] {-16, 0, 0, 15, 47, 15}), "bounds after a second section");
        helper.succeed();
    }

    /** Water takes what is not solid, and some loot stands under water. */
    @GameTest(template = "empty", batch = BATCH)
    public static void waterLeavesLootAlone(GameTestHelper helper) {
        for (var block : List.of(com.killclaude.rooms.block.RoomBlocks.TOKEN_STASH.get(), com.killclaude.rooms.chest.ChestModule.block(ChestKind.SUPPLY), com.killclaude.rooms.chest.ChestModule.block(ChestKind.SMALL))) {
            helper.assertTrue(block.defaultBlockState().isSolid(), block + " would be washed away");
        }
        helper.succeed();
    }

    /** At the end of this layer, after the usual run. */
    private static double whole(Temperature temperature, int layer) {
        return Economy.difficulty(temperature.pace, layer, 2 * layer, 4 * 1200 * layer);
    }

    /** Time in a branch is free; finished branches and time in the main area are not. */
    @GameTest(template = "empty", batch = BATCH)
    public static void difficultySteps(GameTestHelper helper) {
        for (Temperature t : Temperature.values()) {
            helper.assertTrue(Economy.difficulty(t.pace, 1, 0, 0) == 1, t + " does not start at 1");
            helper.assertTrue(Economy.difficulty(t.pace, 6, 12, 1_000_000) == Economy.MAX_DIFFICULTY, t + " has no cap");
        }
        double normal = Economy.difficulty(1, 1, 2, 8 * 1200);
        helper.assertTrue(Math.abs(normal - 1.36) < 1e-9, "two branches and 8 minutes give " + normal);
        helper.assertTrue(Math.abs(Economy.difficulty(1, 2, 2, 8 * 1200) - 1.36 * 1.15) < 1e-9, "a layer does not multiply");
        // Forty minutes: four layers with two branches and four minutes outside in each. Normal is at the top by the end, hard sooner, easy never.
        helper.assertTrue(whole(Temperature.WARM, 4) == Economy.MAX_DIFFICULTY && whole(Temperature.WARM, 3) < Economy.MAX_DIFFICULTY, "normal is at the top at the wrong time");
        helper.assertTrue(whole(Temperature.HOT, 3) == Economy.MAX_DIFFICULTY, "hard is not at the top after three layers: " + whole(Temperature.HOT, 3));
        helper.assertTrue(whole(Temperature.COOL, 4) < Economy.MAX_DIFFICULTY, "easy gets to the top");
        helper.succeed();
    }

    private static List<String> names(Map<BlockPos, SiteLoot.Offer> stock, List<Site.Goods> gifts) {
        return gifts.stream().map(g -> stock.get(g.pos())).filter(java.util.Objects::nonNull).map(o -> o.stack().getHoverName().getString()).toList();
    }

    /** Whatever the seed: no empty stand in a shop, the same goods for the same seed, and not the same goods every time. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everySeedStocksTheShop(GameTestHelper helper) {
        for (String map : Levels.ids()) {
            Site site = Levels.get(map).join();
            // A food stand always has the same three.
            if (site.goods.stream().allMatch(g -> g.meal() != null)) continue;
            Set<String> seen = new HashSet<>();
            for (long seed = 0; seed < 200; seed++) {
                var stock = SiteLoot.stock(site, seed, 1);
                helper.assertTrue(stock.size() == site.goods.size(), map + " seed " + seed + " leaves a stand empty");
                String names = stock.values().stream().map(o -> o.stack().getHoverName().getString()).toList().toString();
                helper.assertTrue(names.equals(SiteLoot.stock(site, seed, 1).values().stream().map(o -> o.stack().getHoverName().getString()).toList().toString()),
                        map + " seed " + seed + " stocks two ways");
                seen.add(names);
            }
            helper.assertTrue(seen.size() > 20, map + " has only " + seen.size() + " different shops");
            // The shop's own stands: one weapon and no more, and something else for each player (james, 2026-12-30).
            List<Site.Goods> gifts = site.goods.stream().filter(g -> g.meal() == null && g.shelf() == null).toList();
            if (gifts.isEmpty()) continue;
            helper.assertTrue(gifts.stream().filter(g -> g.kind() == com.killclaude.director.LootRolls.Kind.WEAPON).count() == 1, map + " does not sell exactly one weapon");
            java.util.UUID one = new java.util.UUID(1, 2), other = new java.util.UUID(3, 4);
            int same = 0;
            for (long seed = 0; seed < 200; seed++) {
                var plan = com.killclaude.director.ShopPlan.bySeed(site, seed);
                var theirs = SiteLoot.stock(site, seed, plan, 1, one);
                List<String> first = names(theirs, gifts), again = names(SiteLoot.stock(site, seed, plan, 1, one), gifts), friend = names(SiteLoot.stock(site, seed, plan, 1, other), gifts);
                helper.assertTrue(first.size() == gifts.size() && first.equals(again), map + " seed " + seed + " stocks a player's shop two ways");
                for (Site.Goods g : gifts) {
                    net.minecraft.world.item.ItemStack stack = theirs.get(g.pos()).stack();
                    boolean weapon = com.killclaude.items.ItemKind.of(stack) == com.killclaude.items.ItemKind.WEAPON;
                    helper.assertTrue(weapon == (g.kind() == com.killclaude.director.LootRolls.Kind.WEAPON), map + " seed " + seed + " sells " + stack + " as " + g.kind());
                }
                if (first.equals(friend)) same++;
            }
            helper.assertTrue(same < 10, map + ": two players find the same shop in " + same + " of 200 runs");
        }
        helper.succeed();
    }

    /** Hunger is on, so every layer sells food. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everyMapSellsFood(GameTestHelper helper) {
        for (String map : Levels.mainAreas()) {
            Set<com.killclaude.director.Meal> menu = new HashSet<>();
            Levels.get(map).join().goods.forEach(g -> menu.add(g.meal()));
            helper.assertTrue(menu.containsAll(List.of(com.killclaude.director.Meal.values())), map + " has no canteen (rooms/style/Canteen)");
        }
        helper.succeed();
    }
}
