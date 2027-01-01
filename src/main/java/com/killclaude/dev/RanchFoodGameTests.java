package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.items.Hotfix;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTuning;
import com.killclaude.meta.Profiles;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Boosts;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.RanchTuning;
import com.killclaude.ranch.Receipt;
import com.killclaude.ranch.Sheet;
import com.killclaude.ranch.food.Dish;
import com.killclaude.ranch.food.Garden;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Kitchen;
import com.killclaude.ranch.food.Meals;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.ranch.food.Perk;
import com.killclaude.ranch.food.Plate;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.RanchGarden;
import com.killclaude.rooms.content.hub.RanchKitchen;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The garden and the kitchen (docs/RANCH.md §3, §12b): growing once, cooking, giving, and a meal that is eaten once and lasts one run. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class RanchFoodGameTests {
    private RanchFoodGameTests() {}

    private static final String BATCH = "ranch_food";
    private static final Plate LOAF = Plate.of(Dish.LOAF, List.of()), STEW = Plate.of(Dish.STEW, List.of()), TURNOVER = Plate.of(Dish.TURNOVER, List.of()),
            BITES = Plate.of(Dish.FISH_BITES, List.of());

    /** As it is after the disk: what a crash leaves. */
    private static Pantry again(Pantry pantry) {
        return Pantry.PART.codec().parse(NbtOps.INSTANCE, Pantry.PART.codec().encodeStart(NbtOps.INSTANCE, pantry).getOrThrow()).getOrThrow();
    }

    private static Pantry of(ServerPlayer player) {
        return Profiles.get(player, Pantry.PART);
    }

    private static int ripe(Pantry pantry) {
        return pantry.ripe().values().stream().mapToInt(Integer::intValue).sum();
    }

    private static Pantry stocked(int each) {
        Pantry out = Pantry.NONE;
        for (Ingredient one : Ingredient.values()) out = out.plus(one, each);
        return out;
    }

    /** Once for each branch, three at most, when the run is over and never before, whatever happens in between. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchGardenGrowsOnce(GameTestHelper helper) {
        UUID run = UUID.randomUUID();
        Pantry pantry = Pantry.NONE;
        int first = ripe(pantry);
        check(helper, pantry.over(run) == pantry, "a run without a branch grows something");
        // One layer, a save and a crash in which the same branch is won again, and the next layer with a branch of the same name.
        pantry = again(pantry.finished(run, "terraces.bees")).finished(run, "terraces.bees");
        check(helper, ripe(pantry) == first, "it grows before the run is over");
        pantry = again(pantry).finished(run, "sandbox.bees");
        Pantry two = again(pantry.over(run));
        check(helper, two.grown() == 2 && ripe(two) == first + 2 * RanchTuning.GROWS.getFirst().size(), "two branches: " + two);
        for (Ingredient one : Ingredient.grown()) check(helper, two.ripe(one) > Pantry.NONE.ripe(one), "a usual run brings no " + one);
        check(helper, two.over(run).equals(two), "paid twice: " + two.over(run));
        // The end came, the game broke down before the save was gone, and the run ended once more with another branch in it.
        check(helper, two.finished(run, "sandbox.mill").over(run).grown() == 3, "the third branch only");
        for (int i = 0; i < 9; i++) pantry = pantry.finished(run, "frontier." + i);
        check(helper, pantry.over(run).grown() == RanchTuning.GROWS_MOST, "more than three times: " + pantry.over(run).grown());
        // One that was left and never went on is settled when another begins.
        UUID next = UUID.randomUUID();
        Pantry left = Pantry.NONE.finished(run, "terraces.bees").begin(next, true);
        check(helper, left.grown() == 1 && left.over(run).over(next).grown() == 1, "a run that was left: " + left);
        // Nothing rots, and a pick takes all of it.
        Pantry picked = two.pick(Ingredient.WHEAT);
        check(helper, picked.ripe(Ingredient.WHEAT) == 0 && picked.count(Ingredient.WHEAT) == two.ripe(Ingredient.WHEAT) && picked.pick(Ingredient.WHEAT) == picked, "picked: " + picked);
        helper.succeed();
    }

    /** What the sums in docs/RANCH.md promise: a usual run is a meal and a treat, and two of them are any meal, each with a treat. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchRunFeedsTwo(GameTestHelper helper) {
        for (int runs = 1; runs <= 2; runs++) {
            Pantry grown = new Pantry(Map.of(), Map.of(), 0, Optional.empty(), Optional.empty(), List.of(), Receipt.NONE);
            for (int i = 0; i < runs * 2; i++) grown = grown.grow();
            for (Ingredient one : Ingredient.values()) grown = grown.pick(one);
            Pantry all = grown;
            for (Dish meal : Dish.meals()) {
                // Two loaves of wheat take two gardens.
                if (runs == 1 && meal == Dish.LOAF || meal.wild()) continue;
                check(helper, all.affords(meal), "no " + meal + " from " + runs + " runs: " + all);
                check(helper, meal == Dish.FEAST && runs == 1 || Dish.treats().stream().anyMatch(all.spend(meal)::affords), "no treat with a " + meal + " from " + runs + " runs");
            }
        }
        helper.succeed();
    }

    /** With everybody of a party, those who are away too, and somebody late has only what was done since. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchGardenGrowsForAll(GameTestHelper helper) {
        ServerPlayer ann = TestKit.fakePlayer(helper.getLevel()), late = TestKit.fakePlayer(helper.getLevel());
        UUID away = UUID.randomUUID(), run = UUID.randomUUID();
        Garden.finished(Set.of(ann.getUUID(), away), run, "terraces.bees");
        Garden.finished(Set.of(ann.getUUID(), away, late.getUUID()), run, "terraces.mill");
        check(helper, of(ann).grown() == 0, "it grew in the middle of the run");
        for (int i = 0; i < 2; i++) Garden.over(ann.server, Set.of(ann.getUUID(), away, late.getUUID()), run);
        ServerPlayer back = TestKit.fakePlayer(helper.getLevel(), away);
        check(helper, of(ann).grown() == 2 && of(back).grown() == 2 && of(late).grown() == 1, "grown: " + of(ann).grown() + " " + of(back).grown() + " " + of(late).grown());
        // Nobody picks from the other end of the world.
        check(helper, !Garden.picked(ann, Ingredient.WHEAT) && Garden.pick(ann, Ingredient.WHEAT) && !Garden.pick(ann, Ingredient.WHEAT), "picking");
        check(helper, of(ann).count(Ingredient.WHEAT) > 0 && of(late).count(Ingredient.WHEAT) == 0, "picked from somebody else's garden");
        for (ServerPlayer one : List.of(ann, late, back)) TestKit.leave(one);
        helper.succeed();
    }

    /** Nobody cooks without enough, or above their kitchen, and thinking again costs nothing. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchCooking(GameTestHelper helper) {
        ServerPlayer player = TestKit.fakePlayer(helper.getLevel());
        check(helper, !Kitchen.cook(player, LOAF) && of(player).meal().isEmpty(), "a loaf of nothing");
        Profiles.change(player, Pantry.PART, old -> old.plus(Ingredient.WHEAT, 2).plus(Ingredient.APPLE, 1).plus(Ingredient.FISH, 1).plus(Ingredient.CARROT, 1));
        Pantry before = of(player);
        check(helper, Kitchen.cook(player, LOAF) && of(player).meal().equals(Optional.of(LOAF)) && of(player).count(Ingredient.WHEAT) == 0, "a loaf: " + of(player));
        // Its wheat goes into what takes its place.
        check(helper, Kitchen.cook(player, TURNOVER) && of(player).meal().equals(Optional.of(TURNOVER)) && of(player).count(Ingredient.WHEAT) == 1 && of(player).count(Ingredient.APPLE) == 0, "swapped: " + of(player));
        check(helper, !Kitchen.cook(player, STEW), "a stew in the first kitchen");
        Profiles.change(player, Built.PART, built -> built.at(Building.KITCHEN, 2));
        check(helper, Kitchen.cook(player, STEW), "no stew in the second");
        check(helper, !Kitchen.cook(player, BITES) && of(player).treat().isEmpty(), "bites of a fish that is in the stew");
        check(helper, !Kitchen.clear(player, Dish.LOAF) && Kitchen.clear(player, Dish.STEW) && !Kitchen.clear(player, Dish.STEW), "taking it apart");
        check(helper, of(player).all().equals(before.all()), "something was lost on the way: " + of(player).all() + ", not " + before.all());
        // The feast: two others, no more, no fewer, no one twice.
        for (List<Perk> bad : List.of(List.<Perk>of(), List.of(Perk.HEART), List.of(Perk.HEART, Perk.HEART), List.of(Perk.HEART, Perk.TOKENS, Perk.HOTFIX))) check(helper, Plate.of(Dish.FEAST, bad) == null, "a feast of " + bad);
        check(helper, Plate.of(Dish.LOAF, List.of(Perk.TOKENS)) == null, "a loaf that pays");
        Plate feast = Plate.of(Dish.FEAST, List.of(Perk.HOTFIX, Perk.TOKENS));
        check(helper, !Kitchen.cook(player, feast), "a feast in the second kitchen");
        Profiles.change(player, Built.PART, built -> built.at(Building.KITCHEN, 3));
        check(helper, Kitchen.cook(player, feast) && again(of(player)).equals(of(player)), "the feast: " + of(player));
        Sheet sheet = feast.onto(Sheet.NONE);
        check(helper, sheet.has(Perk.HOTFIX.id()) && sheet.has(Perk.TOKENS.id()) && !sheet.has(Perk.HEART.id()), "the feast gives " + sheet);
        // What the screen says counts only where the stove is.
        Profiles.change(player, Pantry.PART, old -> stocked(5));
        Kitchen.did(player, new Kitchen.Do(Kitchen.Action.COOK, Dish.LOAF.id(), List.of(), Optional.empty()));
        check(helper, of(player).meal().isEmpty(), "cooked from far away");
        TestKit.leave(player);
        helper.succeed();
    }

    /** One meal, one run: the same after a crash, a save and a second look, and nothing for the next. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchMealIsEatenOnce(GameTestHelper helper) {
        UUID run = UUID.randomUUID(), next = UUID.randomUUID();
        Pantry table = stocked(0).serve(LOAF).serve(BITES);
        Pantry eaten = again(table.begin(run, true));
        check(helper, eaten.meal().isEmpty() && eaten.treat().isEmpty() && eaten.run(run).meal().equals(Optional.of(LOAF)) && eaten.run(run).treat().equals(Optional.of(BITES)), "eaten: " + eaten);
        // It broke down before the first save, and the same run asks again, with something new on the table.
        Pantry asked = eaten.serve(STEW).begin(run, true);
        check(helper, asked.run(run).meal().equals(Optional.of(LOAF)) && asked.meal().equals(Optional.of(STEW)), "the same run ate twice: " + asked);
        // It never came to a save, so another run finds the meal again.
        Pantry lost = eaten.begin(next, true);
        check(helper, lost.run(next).meal().equals(Optional.of(LOAF)) && lost.run(next).treat().equals(Optional.of(BITES)), "a meal was lost with its run: " + lost);
        check(helper, lost.begin(UUID.randomUUID(), true).kept(next).run(next).meal().isEmpty(), "had by two runs");
        // There was a save: it is eaten.
        Pantry kept = again(eaten.kept(run));
        check(helper, kept.begin(next, true).run(next).meal().isEmpty() && kept.begin(run, true).equals(kept), "a meal that was eaten came back: " + kept.begin(next, true));
        // Something newer stands there: what the lost one was made of comes back instead.
        Pantry newer = eaten.serve(STEW).begin(next, true);
        check(helper, newer.run(next).meal().equals(Optional.of(STEW)) && newer.count(Ingredient.WHEAT) == 2, "the older one: " + newer);
        // Nobody along to eat it.
        Pantry alone = table.begin(run, false);
        check(helper, alone.treat().equals(Optional.of(BITES)) && alone.run(run).treat().isEmpty() && alone.meal().isEmpty(), "a treat without a pet: " + alone);
        helper.succeed();
    }

    /** What a run's sheet is made of: the meal of whoever is in it, a late one's too, and only a look at the ranch. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchMealGoesIntoTheSheet(GameTestHelper helper) {
        ServerPlayer ann = TestKit.fakePlayer(helper.getLevel()), late = TestKit.fakePlayer(helper.getLevel());
        UUID run = UUID.randomUUID();
        for (ServerPlayer one : List.of(ann, late)) {
            Herd.give(one.getUUID(), SubagentKind.values()[0], SubagentSkin.values()[0]);
            String key = Profiles.get(one, Herd.PART).all().getFirst().key();
            Herd.take(one, key);
            Profiles.change(one, Pantry.PART, old -> old.serve(LOAF).serve(BITES));
        }
        Sheet look = Meals.add(ann, Sheet.NONE, null);
        check(helper, look.has(Perk.HEART.id()) && look.punch() == RanchTuning.TREAT && of(ann).meal().isPresent(), "at the dummy: " + look);
        Sheet sheet = Meals.add(ann, Sheet.NONE, run);
        check(helper, sheet.equals(look) && of(ann).meal().isEmpty() && of(ann).treat().isEmpty(), "in the run: " + sheet + of(ann));
        check(helper, Meals.add(ann, Sheet.NONE, run).equals(sheet), "asked again: " + Meals.add(ann, Sheet.NONE, run));
        check(helper, of(late).meal().isPresent(), "eaten before they came");
        check(helper, Meals.add(late, Sheet.NONE, run).equals(sheet) && of(late).meal().isEmpty(), "whoever comes late");
        check(helper, Meals.add(ann, Sheet.NONE, null).equals(Sheet.NONE), "still at the table");
        check(helper, Meals.moreAway(ann.getUUID(), run, 100) == 0, "a tenth without the cake");
        // Together with everything that is built it stays under the cap.
        check(helper, Meals.add(late, Sheet.NONE.plus(Boost.PUNCH, 10), run).punch() == 25, "with the play things");
        check(helper, Boosts.of(ann).equals(Sheet.NONE), "outside of a run");
        // Whoever had Carrot Cake and is away while the party is paid has the tenth too.
        UUID third = UUID.randomUUID();
        Profiles.change(ann, Pantry.PART, old -> old.serve(Plate.of(Dish.CAKE, List.of())));
        Meals.add(ann, Sheet.NONE, third);
        check(helper, Meals.moreAway(ann.getUUID(), third, 100) == 10, "no tenth for whoever is away");
        for (ServerPlayer one : List.of(ann, late)) TestKit.leave(one);
        helper.succeed();
    }

    /** Each meal does what it says, and nothing of it is left once the sheet is gone. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 40)
    public static void ranchMealsWork(GameTestHelper helper) {
        Stage s = new Stage(helper, new BlockPos(0, 118, -10));
        ServerPlayer p = s.player;
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ItemModule.HOTFIX.get()));
        s.tick();
        Sheet all = Sheet.NONE;
        for (Perk perk : Perk.values()) all = all.with(perk.id());
        float most = p.getMaxHealth();
        p.setHealth(most);
        for (int i = 0; i < 3; i++) Meals.apply(p, all, false);
        s.near(p.getMaxHealth(), most + 2, "most health with a loaf");
        s.near(p.getHealth(), most + 2, "the new heart is empty");
        s.check(Hotfix.capacity(p) == ItemTuning.HOTFIX_CHARGES + 1 && Hotfix.charges(p) == ItemTuning.HOTFIX_CHARGES + 1, "the Hotfix holds " + Hotfix.charges(p) + "/" + Hotfix.capacity(p));
        p.getFoodData().setExhaustion(0);
        p.getFoodData().addExhaustion(1);
        s.near(p.getFoodData().getExhaustionLevel(), 0.8, "how tiring it is");
        int more = 0;
        for (int i = 0; i < 100; i++) more += Meals.more(p, all, 3);
        s.check(more == 30, more + " Tokens on top of 300 in threes");
        Meals.apply(p, Sheet.NONE, false);
        s.near(p.getMaxHealth(), most, "most health after the run");
        s.check(p.getHealth() <= most, "more health than there is: " + p.getHealth());
        s.check(Hotfix.capacity(p) == ItemTuning.HOTFIX_CHARGES && Hotfix.charges(p) == ItemTuning.HOTFIX_CHARGES, "after the run it holds " + Hotfix.charges(p) + "/" + Hotfix.capacity(p));
        p.getFoodData().setExhaustion(0);
        p.getFoodData().addExhaustion(1);
        s.near(p.getFoodData().getExhaustionLevel(), 1, "how tiring it is after the run");
        s.check(Meals.more(p, Sheet.NONE, 100) == 0, "Tokens after the run");
        s.done();
    }

    /** A friend's table: free, taken, asked, refused, too late, and somebody who left. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchGiving(GameTestHelper helper) {
        ServerPlayer ann = TestKit.fakePlayer(helper.getLevel()), ben = TestKit.fakePlayer(helper.getLevel());
        check(helper, Kitchen.give(ann, ben, LOAF) == Kitchen.Gave.NO && Kitchen.give(ann, ann, LOAF) == Kitchen.Gave.NO, "given out of nothing");
        Profiles.change(ann, Pantry.PART, old -> stocked(2));
        check(helper, Kitchen.give(ann, ben, STEW) == Kitchen.Gave.NO, "a stew from the first kitchen");
        check(helper, Kitchen.give(ann, ben, LOAF) == Kitchen.Gave.SERVED && of(ben).meal().equals(Optional.of(LOAF)) && of(ann).count(Ingredient.WHEAT) == 0 && of(ann).meal().isEmpty(), "a loaf for Ben");
        Profiles.change(ann, Pantry.PART, old -> old.plus(Ingredient.WHEAT, 1));
        // He has something now, so he is asked, and it costs nothing until he takes it.
        for (int i = 0; i < 2; i++) check(helper, Kitchen.give(ann, ben, TURNOVER) == Kitchen.Gave.OFFERED, "no offer");
        check(helper, Kitchen.offers(ben).size() == 1 && of(ben).meal().equals(Optional.of(LOAF)) && of(ann).count(Ingredient.WHEAT) == 1, "an offer that costs: " + of(ann));
        check(helper, !Kitchen.answer(ben, ann.getUUID(), Dish.TURNOVER, false) && Kitchen.offers(ben).isEmpty() && of(ann).count(Ingredient.APPLE) == 2, "refused");
        check(helper, !Kitchen.answer(ben, ann.getUUID(), Dish.TURNOVER, true) && of(ben).meal().equals(Optional.of(LOAF)), "taken after all");
        Kitchen.give(ann, ben, TURNOVER);
        check(helper, Kitchen.answer(ben, ann.getUUID(), Dish.TURNOVER, true) && of(ben).meal().equals(Optional.of(TURNOVER)) && of(ben).count(Ingredient.WHEAT) == 2 && of(ann).count(Ingredient.WHEAT) == 0, "taken: " + of(ben) + of(ann));
        // She has used it up meanwhile.
        Profiles.change(ann, Pantry.PART, old -> old.plus(Ingredient.WHEAT, 1));
        Kitchen.give(ann, ben, TURNOVER);
        Profiles.change(ann, Pantry.PART, old -> old.plus(Ingredient.WHEAT, -1));
        check(helper, !Kitchen.answer(ben, ann.getUUID(), Dish.TURNOVER, true) && of(ben).meal().equals(Optional.of(TURNOVER)) && of(ben).count(Ingredient.WHEAT) == 2, "made of nothing");
        Profiles.change(ann, Pantry.PART, old -> old.plus(Ingredient.WHEAT, 1));
        Kitchen.give(ann, ben, TURNOVER);
        TestKit.leave(ann);
        check(helper, Kitchen.offers(ben).isEmpty(), "offered by somebody who is gone");
        TestKit.leave(ben);
        helper.succeed();
    }

    /** All of it counts as the ranch, plants have air to stand in, and the stove and the free places on the table are there at every level. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchGardenIsInReach(GameTestHelper helper) {
        List<String> bad = new ArrayList<>();
        for (Ingredient one : Ingredient.grown()) {
            AABB bed = RanchGarden.bed(one);
            for (double x : new double[] {bed.minX - 1, bed.maxX + 1}) for (double z : new double[] {bed.minZ - 1, bed.maxZ + 1}) if (!HubRanch.on(x, z)) bad.add(one + " isn't at the ranch at " + x + " " + z);
            if (RanchGarden.patches(one).size() < 3) bad.add("few patches of " + one);
        }
        for (boolean after : new boolean[] {false, true}) {
            Site site = Levels.get(HubLayout.LAND.id(after)).join();
            AABB pond = RanchGarden.water();
            for (long trap : site.traps) if (pond.contains(Vec3.atCenterOf(BlockPos.of(trap)))) bad.add(site.id + ": no way out of the pond at " + BlockPos.of(trap).toShortString());
            for (Ingredient one : Ingredient.grown()) for (List<BlockPos> patch : RanchGarden.patches(one)) for (BlockPos at : patch) {
                if (!site.volume.isOpen(at.getX(), at.getY(), at.getZ())) bad.add(site.id + ": " + one + " is inside " + site.volume.at(at.getX(), at.getY(), at.getZ()) + " at " + at.toShortString());
                if (one != Ingredient.FISH && !RanchGarden.bed(one).contains(Vec3.atCenterOf(at))) bad.add(one + " can't be clicked at " + at.toShortString());
            }
            for (BlockPos at : RanchKitchen.STOVE) if (site.volume.isAir(at.getX(), at.getY(), at.getZ())) bad.add("no stove at " + at.toShortString());
        }
        for (BlockPos at : RanchKitchen.STOVE) if (!RanchSites.of(Building.KITCHEN).has(at.getX(), at.getY(), at.getZ())) bad.add("a stove outside of the kitchen at " + at.toShortString());
        check(helper, bad.isEmpty(), String.join("\n", bad));
        helper.succeed();
    }

    private static void said(GameTestHelper helper, Component text) {
        check(helper, text.getContents() instanceof TranslatableContents words && Language.getInstance().has(words.getKey()), "no text for " + text);
    }

    /** Every dish and what it does has its words, its item, and a price that can be grown. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchDishesAreWhole(GameTestHelper helper) {
        for (Dish dish : Dish.values()) {
            said(helper, dish.title());
            check(helper, !dish.needs().isEmpty() && dish.kitchen() >= 1 && dish.kitchen() <= Building.TOP && Dish.byId(dish.id()) == dish, "" + dish);
            check(helper, BuiltInRegistries.ITEM.getKey(dish.icon().asItem()).getPath().length() > 3 && !new ItemStack(dish.icon()).isEmpty(), dish + " has no item");
            check(helper, (dish.boost() != null) == dish.treat(), dish + " is neither meal nor treat");
        }
        for (Perk perk : Perk.values()) said(helper, perk.title());
        for (Boost boost : Boost.values()) check(helper, Dish.treats().stream().filter(dish -> dish.boost() == boost).count() == 1, "no treat, or two, for " + boost);
        helper.succeed();
    }
}
