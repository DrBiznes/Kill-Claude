package com.killclaude.dev;

import com.killclaude.layout.Layer;
import com.killclaude.KillClaude;
import com.killclaude.rooms.content.fine_print.DogEars;
import com.killclaude.rooms.content.fine_print.FinePrint;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.LocalShop;
import com.killclaude.rooms.level.LocalShop.Shelf;
import com.killclaude.rooms.level.Site;
import com.killclaude.world.locals.Act;
import com.killclaude.world.locals.Folk;
import com.killclaude.world.locals.LocalEntity;
import com.killclaude.world.locals.LocalLines;
import com.killclaude.world.locals.Locals;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The locals and their shops (docs/LOCALS.md). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class LocalGameTests {
    private LocalGameTests() {}

    private static final String BATCH = "locals";

    /** Everybody has a name and enough to say, short enough, and never the name that nobody may know yet. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everybodyHasTheirLines(GameTestHelper helper) {
        for (String map : Levels.ids()) {
            Site site = Levels.get(map).join();
            Set<String> ids = new HashSet<>();
            for (Site.Local local : site.locals) {
                String who = Layer.of(site.id) + "." + local.id();
                helper.assertTrue(ids.add(local.id()), who + " is there twice");
                helper.assertTrue(Language.getInstance().has(LocalLines.name(who)), who + " has no name");
                helper.assertTrue(local.paint() >= 1 && local.paint() <= Folk.PAINTS, who + " has no such paint");
                helper.assertTrue((local.act() == Act.WALK) == (local.to() != null), who + " walks nowhere");
                lines(helper, who, LocalLines.WORRIED, 3);
                lines(helper, who, LocalLines.GLAD, 2);
                if (local.keeper()) for (String event : List.of(LocalLines.BUY, LocalLines.POOR, LocalLines.HAD)) lines(helper, who, event, 2);
            }
            long keepers = site.locals.stream().filter(Site.Local::keeper).count();
            long shelves = site.goods.stream().filter(g -> g.shelf() != null).count();
            helper.assertTrue(keepers == (site.localShop == null ? 0 : 1) && shelves == (site.localShop == null ? 0 : Shelf.values().length), map + ": a shop with " + keepers + " to keep it and " + shelves + " shelves");
            if (site.localShop != null) for (int i = 1; i <= 4; i++) helper.assertTrue(Language.getInstance().has("killclaude.sign.local." + site.localShop.id() + "." + i), map + ": its shop's sign is empty");
        }
        helper.succeed();
    }

    private static void lines(GameTestHelper helper, String who, String event, int least) {
        List<String> lines = LocalLines.of(who, event);
        helper.assertTrue(lines.size() >= least, who + " has only " + lines.size() + " lines for " + event);
        for (String key : lines) {
            String line = Language.getInstance().getOrDefault(key);
            helper.assertTrue(line.replace("%s", "").length() <= LocalLines.MAX, key + " is longer than " + LocalLines.MAX);
            helper.assertTrue(!line.toLowerCase(Locale.ROOT).contains("grok"), key + " gives the name away");
        }
    }

    /** What stands where, and that a seed can bring up everything on the list and nothing else. */
    @GameTest(template = "empty", batch = BATCH)
    public static void theShelvesKeepTheirWord(GameTestHelper helper) {
        for (LocalShop shop : LocalShop.values()) {
            Set<Item> bundles = new HashSet<>(), pairs = new HashSet<>();
            for (long seed = 0; seed < 60; seed++) {
                ItemStack special = shop.stock(Shelf.SPECIAL, seed), bundle = shop.stock(Shelf.BUNDLE, seed), pair = shop.stock(Shelf.PAIR, seed);
                helper.assertTrue(special.getCount() == 1 && shop.special.shopOnly() && LocalShop.price(Shelf.SPECIAL, special, 1) == LocalShop.SPECIAL_PRICE, shop + " has a wrong special");
                helper.assertTrue(bundle.getCount() == (only(shop, bundle) ? 1 : shop.bundle) && ItemTiers.of(bundle) == Tier.COMMON, shop + " sells a bundle of " + bundle);
                helper.assertTrue(pair.getCount() == (only(shop, pair) ? 1 : 2) && ItemTiers.of(pair) == Tier.UNCOMMON, shop + " sells a pair of " + pair);
                bundles.add(bundle.getItem());
                pairs.add(pair.getItem());
            }
            helper.assertTrue(bundles.size() == shop.commons.size() && pairs.size() == shop.uncommons.size(), shop + " only ever sells " + bundles + " and " + pairs);
        }
        helper.succeed();
    }

    private static boolean only(LocalShop shop, ItemStack stack) {
        return stack.getItem() instanceof com.killclaude.items.PassiveItem item && shop.single(item.passive());
    }

    /** The Dog-Ears, while their land is not among the maps: names, lines, the three papers, and a move for everything one of them does. */
    @GameTest(template = "empty", batch = BATCH)
    public static void theDogEarsAreReady(GameTestHelper helper) {
        for (String id : DogEars.IDS) {
            String who = FinePrint.ID + "." + id;
            helper.assertTrue(Language.getInstance().has(LocalLines.name(who)), who + " has no name");
            lines(helper, who, LocalLines.WORRIED, 3);
            lines(helper, who, LocalLines.GLAD, 2);
            if (id.equals("keeper")) for (String event : List.of(LocalLines.BUY, LocalLines.POOR, LocalLines.HAD)) lines(helper, who, event, 2);
        }
        for (int i = 1; i <= 4; i++) helper.assertTrue(Language.getInstance().has("killclaude.sign.local." + LocalShop.FOOTNOTE.id() + "." + i), "The Footnote's sign is empty");
        String model = Folk.DOG_EAR.id();
        for (int paint = 1; paint <= Folk.PAINTS; paint++) helper.assertTrue(has("textures/entity/" + model + "_" + paint + ".png"), "no paper " + paint);
        helper.assertTrue(has("geo/entity/" + model + ".geo.json"), "the Dog-Ear has no shape");
        try (java.io.InputStream in = LocalGameTests.class.getResourceAsStream("/assets/killclaude/animations/entity/" + model + ".animation.json")) {
            helper.assertTrue(in != null, "the Dog-Ear has no moves");
            String moves = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            for (String move : List.of("move", "talk", "wave", "cheer", "hide")) helper.assertTrue(moves.contains("\"" + move + "\""), "the Dog-Ear can't " + move);
            for (Act act : Act.values()) if (!act.drifters()) helper.assertTrue(moves.contains("\"" + act.animation() + "\""), "the Dog-Ear can't " + act.animation());
        } catch (java.io.IOException e) {
            helper.fail(e.toString());
        }
        helper.succeed();
    }

    private static boolean has(String asset) {
        return LocalGameTests.class.getResource("/assets/killclaude/" + asset) != null;
    }

    /** Nothing hurts them, nobody bumps into them or shoots them, and they hide and come out again. */
    @GameTest(template = "empty", batch = BATCH)
    public static void theyAreInNobodysWay(GameTestHelper helper) {
        LocalEntity local = Locals.LOCAL.get().create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
        local.settle(Folk.NINEPIN, "sandbox.keeper", 2, Act.DIG, at, 90, null, true);
        helper.getLevel().addFreshEntity(local);
        helper.assertTrue(local.folk() == Folk.NINEPIN && local.paint() == 2 && local.act() == Act.DIG && local.keeper(), "it forgets who it is");
        helper.assertTrue(!local.hurt(helper.getLevel().damageSources().genericKill(), 1000) && local.isAlive(), "something hurts it");
        helper.assertTrue(!local.canBeHitByProjectile() && !local.isPushable() && !local.canBeCollidedWith(), "it is in the way");
        local.bought();
        helper.assertTrue(local.talking(), "it doesn't thank anybody");
        local.hide(true);
        helper.assertTrue(!local.talking() && !local.isPickable() && local.mood() == LocalEntity.Mood.HIDING, "it doesn't hide");
        local.rejoice();
        helper.assertTrue(local.mood() == LocalEntity.Mood.CHEERING, "it isn't glad");
        local.discard();
        helper.succeed();
    }
}
