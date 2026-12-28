package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.director.ShopPlan;
import com.killclaude.items.ItemTiers;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.SiteLoot;
import com.killclaude.world.shop.ShopLines;
import com.killclaude.world.shop.Stage;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The shopkeepers (docs/SHOPKEEPERS.md). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class ShopkeeperGameTests {
    private ShopkeeperGameTests() {}

    private static final String BATCH = "shopkeepers";

    /** A new layer's shop needs somebody in it: {@code Site.clerk}. The food stand brings its own. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everyShopIsStaffed(GameTestHelper helper) {
        TestKit.startLevels();
        for (String map : Levels.ids()) {
            Site site = Levels.get(map).join();
            for (Site.Goods goods : site.goods) {
                Site.Trade trade = Site.Trade.of(goods);
                // One of the locals keeps that one (LocalGameTests).
                if (trade == null) continue;
                helper.assertTrue(site.clerks.stream().filter(c -> c.trade() == trade).count() == 1, map + " needs one clerk for its " + trade);
            }
            for (Site.Clerk clerk : site.clerks) {
                Direction side = clerk.faces().getClockWise();
                for (int u = -clerk.reach(); u <= clerk.reach(); u++) {
                    BlockPos p = clerk.pos().relative(side, u);
                    helper.assertTrue(site.volume.isOpen(p.getX(), p.getY(), p.getZ()) && site.volume.isOpen(p.getX(), p.getY() + 1, p.getZ())
                            && !site.volume.isOpen(p.getX(), p.getY() - 1, p.getZ()), map + ": the clerk of the " + clerk.trade() + " can't stand at " + p.toShortString());
                }
            }
        }
        helper.succeed();
    }

    /** Something to say for everything that happens, short enough for a sign, and never the name that nobody may know yet. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everyStageHasItsLines(GameTestHelper helper) {
        for (Stage stage : Stage.values()) {
            for (Site.Trade trade : Site.Trade.values()) {
                for (ShopLines.Event event : ShopLines.Event.values()) {
                    List<String> lines = ShopLines.of(stage, trade, event);
                    helper.assertTrue(!lines.isEmpty(), stage + " has nothing to say for " + event);
                    for (String key : lines) {
                        String line = Language.getInstance().getOrDefault(key);
                        helper.assertTrue(line.replace("%s", "").length() <= ShopLines.MAX, key + " is longer than " + ShopLines.MAX);
                        helper.assertTrue(!line.toLowerCase(java.util.Locale.ROOT).contains("grok"), key + " gives the name away");
                    }
                }
            }
        }
        helper.succeed();
    }

    /** A theme changes what is on the shelves, and neither the tiers nor the prices. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void themesKeepTiersAndPrices(GameTestHelper helper) {
        Site site = Levels.get("terraces").join();
        ShopPlan plain = new ShopPlan(ShopPlan.Theme.ANYTHING, null, null, List.of());
        Set<ShopPlan.Theme> drawn = new HashSet<>();
        for (ShopPlan.Theme theme : ShopPlan.Theme.values()) {
            ShopPlan plan = new ShopPlan(theme, null, null, List.of());
            int fits = 0, before = 0;
            for (long seed = 0; seed < 100; seed++) {
                drawn.add(ShopPlan.bySeed(site, seed).theme());
                var own = SiteLoot.stock(site, seed, plain, 1);
                var themed = SiteLoot.stock(site, seed, plan, 1);
                helper.assertTrue(own.keySet().equals(themed.keySet()), theme + " leaves a stand empty, seed " + seed);
                for (BlockPos pos : own.keySet()) {
                    helper.assertTrue(own.get(pos).price() == themed.get(pos).price() && ItemTiers.of(own.get(pos).stack()) == ItemTiers.of(themed.get(pos).stack()),
                            theme + " changes a price or a tier, seed " + seed);
                    if (Site.Trade.of(own.get(pos).goods()) != Site.Trade.SHOP) continue;
                    if (theme.fits(own.get(pos).stack())) before++;
                    if (theme.fits(themed.get(pos).stack())) fits++;
                }
            }
            helper.assertTrue(theme == ShopPlan.Theme.ANYTHING ? fits == before : fits > before, theme + " makes no difference: " + before + " and " + fits + " of 300 fit");
            KillClaude.LOGGER.info("[shop] {}: {} of 300 shelves fit, {} without it", theme, fits, before);
        }
        helper.assertTrue(drawn.size() == ShopPlan.Theme.values().length, "the seed only ever picks " + drawn);
        helper.succeed();
    }
}
