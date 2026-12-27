package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.director.Battle;
import com.killclaude.enemy.Asks;
import com.killclaude.enemy.Cast;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The list of enemies and the list of branches: nothing is missing from an entry, and fights buy from the first as they should. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class EnemyListGameTests {
    private EnemyListGameTests() {}

    @GameTest(template = "empty")
    public static void everyEntryIsComplete(GameTestHelper helper) {
        for (Enemy<?> enemy : EnemyEntities.forSale()) {
            String id = enemy.id().getPath();
            helper.assertTrue(Stream.of(Tag.GROUND, Tag.FLYING, Tag.FIXED).filter(enemy::has).count() == 1, id + " needs one tag for its place");
            helper.assertTrue(Stream.of(Tag.FODDER, Tag.NORMAL, Tag.HEAVY).filter(enemy::has).count() == 1, id + " needs one tag for its weight");
            helper.assertTrue(EnumSet.range(Tag.SWARMER, Tag.PUZZLE).stream().anyMatch(enemy::has), id + " needs a tag for how it plays");
            helper.assertTrue(enemy.says() != null, id + " has no sentence for the director");
        }
        for (Enemy<?> enemy : EnemyEntities.all()) {
            helper.assertTrue(Language.getInstance().has("entity.killclaude." + enemy.id().getPath()), enemy.id().getPath() + " has no name");
        }
        for (Wings.Wing wing : Wings.all()) {
            helper.assertTrue(Language.getInstance().has("killclaude.wing." + wing.id()), wing.id() + " has no name");
            helper.assertTrue(EnemyEntities.all().stream().anyMatch(e -> e.isBoss() && e.id().equals(wing.boss())), wing.id() + " has no boss");
        }
        helper.succeed();
    }

    /** Every fight, whatever markers its room has, gets enemies that fit them, and never too many of one kind. */
    @GameTest(template = "empty")
    public static void fightsBuyFromTheList(GameTestHelper helper) {
        for (int mask = 1; mask < 8; mask++) {
            List<Site.Spawn> spawns = new ArrayList<>();
            if ((mask & 1) != 0) spawns.add(new Site.Spawn(Vec3.ZERO, Site.Mode.GROUND));
            if ((mask & 2) != 0) spawns.add(new Site.Spawn(Vec3.ZERO, Site.Mode.AIR));
            if ((mask & 4) != 0) spawns.add(new Site.Spawn(Vec3.ZERO, Site.Mode.TURRET));
            for (int seed = 0; seed < 300; seed++) {
                Site.Fight fight = new Site.Fight("test", Site.box(0, 0, 0, 1, 1, 1), List.of(), List.of(), spawns, 3 + seed % 30, 1 + seed % 4, seed % 2 == 0, null, null);
                List<List<String>> plan = Battle.of(helper.getLevel(), new Site("test_list", BlockPos.ZERO, 1), fight, 1 + seed % 3, 1, seed).plan();
                for (List<String> wave : plan) {
                    helper.assertTrue(!wave.isEmpty(), "an empty wave");
                    for (Enemy<?> enemy : EnemyEntities.forSale()) {
                        long count = wave.stream().filter(enemy.id().getPath()::equals).count();
                        boolean fits = (mask & (enemy.has(Tag.FLYING) ? 2 : enemy.has(Tag.FIXED) ? 4 : 1)) != 0;
                        helper.assertTrue(fits || count == 0, "a " + enemy.id().getPath() + " in a room without a place for it");
                        helper.assertTrue(count <= enemy.perWave() || (mask & 1) == 0, count + " of " + enemy.id().getPath() + " in one wave");
                    }
                }
            }
        }
        helper.succeed();
    }

    private static final List<Site.Spawn> EVERYWHERE = List.of(new Site.Spawn(Vec3.ZERO, Site.Mode.GROUND), new Site.Spawn(Vec3.ZERO, Site.Mode.AIR), new Site.Spawn(Vec3.ZERO, Site.Mode.TURRET));

    /** The first three enemies in a fight that asks for nothing: what each seed brought in playtest three. james likes those fights as they are. */
    @GameTest(template = "empty")
    public static void theFirstFightsStayTheSame(GameTestHelper helper) {
        int digest = 1;
        for (int mask = 1; mask < 8; mask++) {
            List<Site.Spawn> spawns = new ArrayList<>();
            for (int i = 0; i < 3; i++) if ((mask & 1 << i) != 0) spawns.add(EVERYWHERE.get(i));
            for (int seed = 0; seed < 200; seed++) {
                Site.Fight fight = new Site.Fight("test", Site.box(0, 0, 0, 1, 1, 1), List.of(), List.of(), spawns, 3 + seed % 30, 1 + seed % 4, seed % 2 == 0, null, null).only("token", "cursor", "spinner");
                digest = 31 * digest + Battle.of(helper.getLevel(), new Site("test_list", BlockPos.ZERO, 1), fight, 1 + seed % 4, 1 + seed % 3 * 0.5, seed).plan().hashCode();
            }
        }
        helper.assertTrue(digest == 261092915, "the old fights changed: " + digest);
        helper.succeed();
    }

    private static Enemy<?> named(String id) {
        return EnemyEntities.all().stream().filter(e -> e.id().getPath().equals(id)).findFirst().orElseThrow();
    }

    private static List<List<String>> plan(GameTestHelper helper, Site.Fight fight, int party, double difficulty, int seed) {
        return Battle.of(helper.getLevel(), new Site("test_list", BlockPos.ZERO, 1), fight, party, difficulty, seed).plan();
    }

    private static Site.Fight fight(int budget, int waves) {
        return new Site.Fight("test", Site.box(0, 0, 0, 1, 1, 1), List.of(), List.of(), EVERYWHERE, budget, waves, false, null, null);
    }

    /** A fight that asks for tags gets enemies that have them, as many as it said, and more of them as a run gets harder. */
    @GameTest(template = "empty")
    public static void fightsGetWhatTheyAskFor(GameTestHelper helper) {
        for (int seed = 0; seed < 200; seed++) {
            Site.Fight asks = fight(20, 3).wave(Asks.many(Tag.FODDER, Tag.GROUND), Asks.one(Tag.SHOOTER, Tag.TELEPORTS)).wave(Asks.two(Tag.FLYING, Tag.TELEPORTS));
            List<List<String>> plan = plan(helper, asks, 1, 1, seed);
            helper.assertTrue(plan.get(0).stream().filter("cursor"::equals).count() == 1 && plan.get(0).stream().filter(id -> named(id).has(Tag.FODDER)).count() >= 2, "wave 1: " + plan.get(0));
            helper.assertTrue(plan.get(1).equals(List.of("cursor", "cursor")) && plan.get(2).equals(plan.get(1)), "waves 2 and 3: " + plan);
            helper.assertTrue(plan(helper, asks, 1, 2, seed).get(1).size() == 3, "no more of them later in a run, or more than a wave may have");
            for (List<String> wave : plan(helper, fight(20, 2).without(Tag.FLYING), 2, 1, seed)) helper.assertTrue(wave.stream().noneMatch(id -> named(id).has(Tag.FLYING)), "a flyer under a low ceiling: " + wave);
            for (List<String> wave : plan(helper, fight(20, 2).only("cursor"), 1, 1, seed)) helper.assertTrue(wave.stream().allMatch("cursor"::equals), "not only Cursors: " + wave);
            // Nothing is both: the place counts for more than the way it plays.
            List<String> odd = plan(helper, fight(8, 1).wave(Asks.one(Tag.FIXED, Tag.PUZZLE, Tag.SPLITS)), 1, 1, seed).get(0);
            helper.assertTrue(odd.size() == 1 && named(odd.get(0)).has(Tag.FIXED), "asked for something that stands still, got " + odd);
        }
        helper.succeed();
    }

    /** A mixed wave: few kinds, something on the ground, and new enemies one at a time in small groups. */
    @GameTest(template = "empty")
    public static void mixesCanBeRead(GameTestHelper helper) {
        for (int seed = 0; seed < 300; seed++) {
            Cast cast = Cast.everyone(1);
            Set<String> met = new HashSet<>(cast.members().stream().filter(cast::hasMet).map(e -> e.id().getPath()).toList());
            for (int n = 0; n < 4; n++) {
                for (List<String> wave : Battle.of(helper.getLevel(), new Site("test_list", BlockPos.ZERO, 1), fight(8 + seed % 20, 2), 1, 1, cast, seed * 31L + n).plan()) {
                    Set<String> kinds = new HashSet<>(wave), fresh = new HashSet<>(wave);
                    fresh.removeAll(met);
                    helper.assertTrue(kinds.size() <= 3 && fresh.size() <= 1, "too much at once: " + wave + ", new are " + fresh);
                    for (String id : fresh) helper.assertTrue(wave.stream().filter(id::equals).count() <= 3, "too many of a new one: " + wave);
                    helper.assertTrue(wave.stream().noneMatch(id -> named(id).has(Tag.FODDER)) || wave.stream().anyMatch(id -> named(id).has(Tag.GROUND)), "all of it in the air: " + wave);
                    met.addAll(fresh);
                }
            }
        }
        helper.succeed();
    }

    /** A layer's cast always has what a fight is made of, two runs differ, and layers share enemies without being the same. */
    @GameTest(template = "empty")
    public static void castsAreSharedAndDiffer(GameTestHelper helper) {
        for (Enemy<?> enemy : EnemyEntities.forSale()) helper.assertTrue(IntStream.rangeClosed(1, 4).anyMatch(enemy::isOn), enemy.id().getPath() + " belongs to no layer");
        Set<Enemy<?>> before = Set.of();
        for (int layer = 1; layer <= 4; layer++) {
            Set<Enemy<?>> here = new HashSet<>(Cast.everyone(layer).members()), shared = new HashSet<>(here);
            shared.retainAll(before);
            helper.assertTrue(!here.equals(before) && (layer == 1 || shared.size() >= 3), "layer " + layer + " shares " + shared.size() + " enemies with the one before");
            before = here;
            Set<List<Enemy<?>>> casts = new HashSet<>();
            for (int seed = 0; seed < 100; seed++) {
                Cast cast = Cast.draw(EnemyEntities.forSale(), layer, seed);
                casts.add(cast.members());
                helper.assertTrue(cast.members().size() <= 7, cast.members().size() + " kinds on layer " + layer);
                for (Tag tag : new Tag[] {Tag.GROUND, Tag.FLYING}) helper.assertTrue(cast.members().stream().anyMatch(e -> e.has(Tag.FODDER) && e.has(tag)), "no fodder that is " + tag + " on layer " + layer);
                helper.assertTrue(cast.members().stream().anyMatch(e -> e.isFirst() && !e.has(Tag.FODDER)), "neither a Cursor nor a Spinner on layer " + layer);
            }
            helper.assertTrue(layer == 1 || casts.size() > 3, "only " + casts.size() + " casts on layer " + layer);
        }
        helper.succeed();
    }

    /** What a level asks for, its rooms have a marker for. */
    @GameTest(template = "empty", timeoutTicks = 2400)
    public static void levelsCanHaveWhatTheyAskFor(GameTestHelper helper) {
        for (String id : Levels.ids()) {
            for (Site.Fight fight : Levels.get(id).join().fights) {
                fight.asks().waves().stream().flatMap(List::stream).flatMap(slot -> slot.tags().stream()).filter(t -> t.row() == Tag.Row.PLACE).forEach(place -> {
                    Site.Mode marker = place == Tag.FLYING ? Site.Mode.AIR : place == Tag.FIXED ? Site.Mode.TURRET : Site.Mode.GROUND;
                    helper.assertTrue(fight.spawns().stream().anyMatch(s -> s.mode() == marker), id + "/" + fight.id() + " asks for " + place + " and has no marker for it");
                });
                for (String only : fight.asks().only()) named(only);
            }
        }
        helper.succeed();
    }
}
