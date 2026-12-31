package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.meta.ProfilePart;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.ranch.Boost;
import com.killclaude.ranch.Boosts;
import com.killclaude.ranch.Builder;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.Materials;
import com.killclaude.ranch.RanchTuning;
import com.killclaude.ranch.Receipt;
import com.killclaude.ranch.Sheet;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.ranch.play.PlayModule;
import com.killclaude.run.RunChoices;
import com.killclaude.run.save.RunSave;
import com.killclaude.run.save.SavePart;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.RanchBook;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What the ranch is built of (docs/RANCH.md §2 to §6): what runs pay, what is bought, what it gives in a run, and that nobody's old profile breaks. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class RanchBuildGameTests {
    private RanchBuildGameTests() {}

    private static final String BATCH = "ranch_build";

    private static <T> T again(ProfilePart<T> part, T value) {
        return part.codec().parse(NbtOps.INSTANCE, part.codec().encodeStart(NbtOps.INSTANCE, value).getOrThrow()).getOrThrow();
    }

    private static <T> T read(ProfilePart<T> part, String nbt) {
        try {
            return part.codec().parse(NbtOps.INSTANCE, TagParser.parseTag(nbt)).getOrThrow();
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new IllegalArgumentException(nbt, e);
        }
    }

    private static int timber(ServerPlayer player) {
        return Profiles.get(player, Built.PART).timber();
    }

    /** A wool and a boss are paid once in a run, to everybody, and to whoever lost the connection when they are back. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchPaysEverybodyOnce(GameTestHelper helper) {
        ServerPlayer ann = TestKit.fakePlayer(helper.getLevel());
        UUID ben = UUID.randomUUID(), run = UUID.randomUUID();
        Set<UUID> party = Set.of(ann.getUUID(), ben);
        // Taken, then the game broke down before a save, and it was taken again: what is paid is in the profile, not in the run.
        for (int i = 0; i < 2; i++) Materials.pay(ann.server, run, party, "wool.terraces.bees", "terraces", RanchTuning.WOOL);
        check(helper, timber(ann) == 1 && Profiles.get(ann, Gear.PART).scraps(GearSet.GARDENER) == 1, "a wool twice in one run: " + Profiles.get(ann, Built.PART) + Profiles.get(ann, Gear.PART));
        Materials.pay(ann.server, run, party, "wool.terraces.mill", "terraces", RanchTuning.WOOL);
        for (int i = 0; i < 2; i++) Materials.pay(ann.server, run, party, "boss.terraces", "terraces", RanchTuning.BOSS);
        // The next layer of the same run, one without an outfit of its own, and another run.
        Materials.pay(ann.server, run, party, "wool.sandbox.bees", "sandbox", RanchTuning.WOOL);
        Materials.pay(ann.server, run, party, "wool.load_test.bees", "load_test", RanchTuning.WOOL);
        Materials.pay(ann.server, UUID.randomUUID(), party, "wool.terraces.bees", "terraces", RanchTuning.WOOL);
        ServerPlayer back = TestKit.fakePlayer(helper.getLevel(), ben);
        for (ServerPlayer player : List.of(ann, back)) {
            Gear gear = Profiles.get(player, Gear.PART);
            check(helper, timber(player) == 7, (player == ann ? "she" : "he, who was away,") + " has timber: " + timber(player));
            check(helper, gear.scraps(GearSet.GARDENER) == 3 && gear.crests(GearSet.GARDENER) == 1 && gear.scraps().size() == 2, "cloth: " + gear);
        }
        TestKit.leave(ann);
        TestKit.leave(back);
        helper.succeed();
    }

    /** The run's own note comes through a save, and the profile's through the disk. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchPayIsRemembered(GameTestHelper helper) {
        Set<String> after = new HashSet<>();
        List<String> bad = saved(helper, new Materials.Paid(new HashSet<>(Set.of("wool.terraces.bees", "boss.terraces")))).restore(List.of(new Materials.Paid(after)), helper.getLevel().registryAccess());
        check(helper, bad.isEmpty() && after.equals(Set.of("wool.terraces.bees", "boss.terraces")), "from the save: " + after + bad);
        UUID run = UUID.randomUUID();
        Built built = again(Built.PART, Built.NONE.paid(run, "boss.terraces", 2));
        check(helper, built.timber() == 2 && built.paid(run, "boss.terraces", 2) == built, "paid again: " + built);
        Receipt receipt = Receipt.NONE;
        for (int i = 0; i < 200; i++) receipt = receipt.with(run, "wool.terraces." + i);
        check(helper, receipt.has(run, "wool.terraces.199") && receipt.paid().size() < 100, "a receipt grows for ever: " + receipt.paid().size());
        helper.succeed();
    }

    private static RunSave saved(GameTestHelper helper, SavePart part) {
        return new RunSave(com.killclaude.Build.NAME, new RunChoices(List.of("terraces"), 1, 5, "terraces", Map.of(), "tutorial"), RunSave.collect(List.of(part), helper.getLevel().registryAccess()), Map.of());
    }

    /** A click sent twice buys once, nobody goes below zero, and levels 2 and 3 want their bosses. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchIsBuiltForItsPrice(GameTestHelper helper) {
        ServerPlayer player = TestKit.fakePlayer(helper.getLevel());
        check(helper, !Builder.buy(player, Building.TRAMPOLINE, 1) && timber(player) == 0, "built for nothing");
        Profiles.change(player, Built.PART, built -> built.plus(10));
        check(helper, Builder.buy(player, Building.TRAMPOLINE, 1) && timber(player) == 7, "level 1 for 3: " + timber(player));
        check(helper, !Builder.buy(player, Building.TRAMPOLINE, 1) && timber(player) == 7, "the same click twice: " + timber(player));
        check(helper, !Builder.buy(player, Building.TRAMPOLINE, 3) && !Builder.buy(player, Building.TRAMPOLINE, 0) && !Builder.buy(player, Building.TRAMPOLINE, 4), "a level that isn't next");
        check(helper, !Builder.buy(player, Building.TRAMPOLINE, 2) && !Builder.buy(player, Building.KITCHEN, 2) && timber(player) == 7, "level 2 without a boss");
        Worlds.beaten(player.getUUID(), "terraces");
        check(helper, Builder.buy(player, Building.TRAMPOLINE, 2) && timber(player) == 1, "level 2 with one boss: " + timber(player));
        check(helper, !Builder.buy(player, Building.SPARRING_STAGE, 1) && timber(player) == 1, "too poor");
        Profiles.change(player, Built.PART, built -> built.plus(100));
        Worlds.beaten(player.getUUID(), "terraces");
        Worlds.beaten(player.getUUID(), "sandbox");
        check(helper, !Builder.buy(player, Building.TRAMPOLINE, 3), "level 3 with three bosses");
        Worlds.beaten(player.getUUID(), "frontier");
        check(helper, Builder.buy(player, Building.TRAMPOLINE, 3) && !Builder.buy(player, Building.TRAMPOLINE, 4) && timber(player) == 91, "level 3 for 10: " + timber(player));
        check(helper, !Builder.buy(player, Building.KITCHEN, 1) && Builder.buy(player, Building.KITCHEN, 2) && timber(player) == 86, "the kitchen starts at 1: " + timber(player));
        Built built = Profiles.get(player, Built.PART);
        check(helper, again(Built.PART, built).equals(built) && built.level(Building.TRAMPOLINE) == 3 && built.level(Building.SEWING_ROOM) == 1 && built.level(Building.RAILWAY) == 0, "kept: " + built);
        // A change made up for later runs on another profile than the one it was looked at with.
        check(helper, Built.NONE.buy(Building.TRAMPOLINE, 1, 9).equals(Built.NONE), "paid with timber that isn't there");
        // The book's button, which does nothing away from the ranch (this server has none). A double click sends the same again.
        Builder.Buy pool = new Builder.Buy(Building.SWIMMING_POOL.id(), 1);
        Builder.clicked(player, pool);
        check(helper, Profiles.get(player, Built.PART).equals(built), "sold to somebody far from the ranch");
        Builder.buy(player, Building.SWIMMING_POOL, pool.level());
        Builder.buy(player, Building.SWIMMING_POOL, pool.level());
        check(helper, Profiles.get(player, Built.PART).level(Building.SWIMMING_POOL) == 1 && timber(player) == 83, "a double click in the book: " + Profiles.get(player, Built.PART));
        Built bought = Profiles.get(player, Built.PART);
        // What isn't on sale yet is not sold, whatever a client sends.
        for (Building building : Building.values()) {
            if (building.open()) continue;
            Builder.clicked(player, new Builder.Buy(building.id(), bought.level(building) + 1));
            check(helper, Profiles.get(player, Built.PART).equals(bought), building + " isn't open and was sold");
        }
        TestKit.leave(player);
        helper.succeed();
    }

    /** The sheet stays under its caps whatever adds to it, and comes through a save and into the next layer, for whoever dropped out too. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchBoostsAreCappedAndKept(GameTestHelper helper) {
        Built all = Built.NONE;
        for (Building building : Building.values()) all = all.at(building, 3);
        Sheet built = PlayModule.from(all, Sheet.NONE);
        check(helper, built.equals(new Sheet(10, 10, 15, 15, List.of())), "everything built gives " + built);
        check(helper, PlayModule.from(Built.NONE, Sheet.NONE).equals(Sheet.NONE), "nothing gives something");
        Sheet high = built;
        for (Boost boost : Boost.values()) high = high.plus(boost, 90);
        check(helper, high.punch() == 25 && high.recharge() == 25 && high.size() == 30 && high.linger() == 30, "over the cap: " + high);
        check(helper, high.plus(Boost.PUNCH, -200).punch() == 0 && Math.abs(high.times(Boost.RECHARGE) - 0.75f) < 1e-5 && Math.abs(high.times(Boost.SIZE) - 1.3f) < 1e-5, "what it multiplies with");
        Sheet meal = built.with("feast").with("feast");
        check(helper, meal.has("feast") && meal.meal().size() == 1, "a meal: " + meal);

        UUID here = UUID.randomUUID(), away = UUID.randomUUID();
        Map<UUID, Sheet> sheets = Map.of(here, meal, away, high);
        SavePart part = new Boosts.Kept(new HashMap<>(sheets));
        Map<UUID, Sheet> after = new HashMap<>(), next = new HashMap<>();
        check(helper, saved(helper, part).restore(List.of(new Boosts.Kept(after)), helper.getLevel().registryAccess()).isEmpty() && after.equals(sheets), "from the save: " + after);
        CompoundTag carried = RunSave.carry(List.of(part), helper.getLevel().registryAccess()).get(part.id()).data();
        new Boosts.Kept(next).load(carried, part.version(), helper.getLevel().registryAccess());
        check(helper, next.equals(sheets), "in the next layer: " + next);
        // Outside of a run nobody has any, and the dummy reads what is built now.
        ServerPlayer player = TestKit.fakePlayer(helper.getLevel());
        Profiles.change(player, Built.PART, old -> old.at(Building.SPARRING_STAGE, 2));
        check(helper, Boosts.of(player).equals(Sheet.NONE) && Boosts.atRanch(player).punch() == 7, "at the ranch: " + Boosts.of(player) + Boosts.atRanch(player));
        Boosts.test(player, high);
        check(helper, Boosts.of(player).equals(Sheet.NONE), "a sheet to try counts outside of the playground");
        TestKit.leave(player);
        helper.succeed();
    }

    /** A profile as 0.2.4 wrote it: errands, a plan, parcels, finds, postcards, scraps and crests. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchReadsOldProfiles(GameTestHelper helper) {
        Herd herd = read(Herd.PART, """
                {all:[{kind:"fork",skin:"clay",paint:"gold",hat:"crown",scarf:"stripes",name:"Biscuit",plan:"shopping",runs:4,wins:2,errands:7,back:"leaf_cape",calls:31},
                      {kind:"dragon",skin:"moss",plan:"digging",errands:2},{kind:"sprout",skin:"sand",wrapped:1b}],
                 with:"fork.clay",paints:["gold"],without:1,
                 things:{clothes:["crown","stripes"],finds:["trampoline","well"],cards:["terraces_bees"],
                         news:[{key:"dragon.moss",errand:"shopping",what:"beanie"},{key:"sprout.sand",errand:"digging",what:"bath"},{key:"fork.clay",errand:"travelling",what:"sandbox_boat"}]}}""");
        Herd.One first = herd.all().getFirst();
        check(helper, herd.all().size() == 3 && first.equals(new Herd.One("fork", "clay", "gold", false, "crown", "stripes", "Biscuit", 4, 2, "leaf_cape", 31)), "the pets: " + herd.all());
        check(helper, herd.with().equals("fork.clay") && herd.paints().equals(List.of("gold")) && herd.without() == 1, "the rest: " + herd);
        check(helper, herd.clothes().equals(List.of("crown", "stripes", "beanie")) && herd.has(Clothes.BEANIE), "the clothes, one of them from a parcel: " + herd.clothes());
        Tag tag = Herd.PART.codec().encodeStart(NbtOps.INSTANCE, herd).getOrThrow();
        check(helper, Herd.PART.codec().parse(NbtOps.INSTANCE, tag).getOrThrow().equals(herd) && !tag.getAsString().contains("news") && !tag.getAsString().contains("errands"), "written again: " + tag);
        check(helper, read(Herd.PART, "{}").equals(Herd.NONE), "an empty one");

        Gear gear = read(Gear.PART, "{scraps:{terraces:4,sandbox:1},crests:{terraces:1},made:[\"vine_scarf\"]}");
        check(helper, gear.scraps(GearSet.GARDENER) == 4 && gear.scraps(GearSet.of("sandbox")) == 1 && gear.crests(GearSet.GARDENER) == 1 && gear.has(Clothes.VINE_SCARF), "cloth: " + gear);
        // All four steps of 0.2.4: he has been here, so he isn't welcomed again. There was nothing to build then.
        int lesson = RanchBook.LESSON.codec().parse(NbtOps.INSTANCE, IntTag.valueOf(63)).getOrThrow();
        check(helper, RanchBook.has(lesson, RanchBook.Step.WELCOMED) && RanchBook.shown().stream().allMatch(step -> step == RanchBook.Step.BUILD || RanchBook.has(lesson, step)), "the first visit: " + lesson);
        // Levels, buildings and food of a later build stay in.
        Built built = read(Built.PART, "{timber:12,levels:{railway:7,ferris_wheel:2}}");
        check(helper, built.level(Building.RAILWAY) == 3 && again(Built.PART, built).levels().equals(Map.of("railway", 7, "ferris_wheel", 2)), "a later build's: " + built);
        Pantry pantry = read(Pantry.PART, "{all:{wheat:3,pumpkin:2}}").plus(Ingredient.WHEAT, -5);
        check(helper, pantry.count(Ingredient.WHEAT) == 0 && pantry.all().equals(Map.of("pumpkin", 2)), "food: " + pantry);
        helper.succeed();
    }

    private static void said(GameTestHelper helper, Component text) {
        check(helper, text.getContents() instanceof TranslatableContents words && Language.getInstance().has(words.getKey()), "no text for " + text);
    }

    /** Everything in the lists has its words, and every step of the first visit too. */
    @GameTest(template = "empty", batch = BATCH)
    public static void ranchHasItsWords(GameTestHelper helper) {
        for (Building building : Building.values()) {
            said(helper, building.title());
            for (int level = 1; level <= Building.TOP; level++) said(helper, building.does(level));
        }
        for (Boost boost : Boost.values()) {
            said(helper, boost.title());
            said(helper, boost.says(5));
        }
        for (Ingredient one : Ingredient.values()) said(helper, one.title());
        for (GearSet set : GearSet.values()) for (Component text : List.of(set.title(), set.scrap(), set.crest(), Component.translatable("killclaude.gear.world." + set.world()))) said(helper, text);
        for (RanchBook.Step step : RanchBook.shown()) {
            String id = step.name().toLowerCase(Locale.ROOT);
            said(helper, Component.translatable("killclaude.ranch.lesson." + id));
        }
        helper.succeed();
    }
}
