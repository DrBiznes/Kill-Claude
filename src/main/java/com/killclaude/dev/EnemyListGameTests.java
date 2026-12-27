package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.director.Battle;
import com.killclaude.enemy.Enemy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.Tag;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.level.Site;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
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
}
