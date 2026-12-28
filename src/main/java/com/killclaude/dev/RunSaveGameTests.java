package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.combat.Move;
import com.killclaude.items.RunItems;
import com.killclaude.items.tool.Tool;
import com.killclaude.run.RunChoices;
import com.killclaude.run.RunPack;
import com.killclaude.run.save.Facts;
import com.killclaude.run.save.NotSaved;
import com.killclaude.run.save.PackTag;
import com.killclaude.run.save.RunSave;
import com.killclaude.run.save.SaveCoverage;
import com.killclaude.run.save.SaveFile;
import com.killclaude.run.save.SavePart;
import com.killclaude.run.save.Saved;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Saving a run (docs/dev/SAVING.md): what goes in comes out, and a bad file or part never takes the rest with it. */
@GameTestHolder(KillClaude.MODID)
public final class RunSaveGameTests {
    private RunSaveGameTests() {}

    private static final String BATCH = "run_save";
    private static final UUID ANN = new UUID(1, 2), BEN = new UUID(3, 4);

    private static Facts someFacts() {
        Facts facts = new Facts();
        Facts.Place place = facts.at("terraces");
        place.mark("fight", "ambush");
        place.add("smile", "found", 2);
        place.mark("chest", "roof", ANN);
        place.mark("chest", "roof", BEN);
        facts.at("load_test").mark("chest", "roof", BEN);
        return facts;
    }

    private static RunSave save(HolderLookup.Provider registries, long seed, SavePart... parts) {
        // An order no sorting would give.
        Map<String, String> dealt = new LinkedHashMap<>();
        dealt.put("west", "load_test");
        dealt.put("east", "containment");
        dealt.put("drop_tower", "drop_tower");
        CompoundTag pack = new CompoundTag();
        pack.putInt("Tokens", 37);
        return new RunSave(com.killclaude.Build.NAME, new RunChoices(List.of("terraces"), 1, seed, "terraces", dealt, "tutorial"), RunSave.collect(List.of(parts), registries), Map.of(ANN, pack));
    }

    /** A folder of its own, gone afterwards. */
    private static void inFolder(GameTestHelper helper, java.util.function.BiConsumer<Path, SaveFile> work) {
        try {
            Path folder = Files.createTempDirectory("kc_run_save");
            try (SaveFile file = new SaveFile(folder.resolve(SaveFile.NAME))) {
                work.accept(folder.resolve(SaveFile.NAME), file);
            } finally {
                try (var left = Files.list(folder)) {
                    for (Path path : left.toList()) Files.delete(path);
                }
                Files.delete(folder);
            }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void runSaveComesBackTheSame(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        inFolder(helper, (path, file) -> {
            helper.assertTrue(!file.exists() && file.read() == null, "a run before any was saved");
            RunSave before = save(registries, 4711, someFacts());
            file.write(before);
            RunSave after = file.read();
            helper.assertTrue(before.equals(after), "saved " + before + " and read " + after);
            helper.assertTrue(List.copyOf(before.choices().dealt().keySet()).equals(List.copyOf(after.choices().dealt().keySet())), "the entrances changed places");
            Facts facts = new Facts();
            helper.assertTrue(after.restore(List.of(facts), registries).isEmpty(), "the facts could not be read");
            Facts.Place place = facts.at("terraces");
            helper.assertTrue(place.has("fight", "ambush") && !place.has("fight", "other"), "wrong fights");
            helper.assertTrue(place.count("smile", "found") == 2, "wrong count");
            helper.assertTrue(place.players("chest", "roof").equals(Set.of(ANN, BEN)), "wrong players");
            helper.assertTrue(facts.at("load_test").players("chest", "roof").equals(Set.of(BEN)), "two places share a chest");
        });
    }

    /** Many saves in a row leave the last one; a party that died stays dead, also with a save still on its way. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void runSaveLastWinsAndDeletes(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        inFolder(helper, (path, file) -> {
            for (int seed = 1; seed <= 30; seed++) file.write(save(registries, seed, someFacts()));
            RunSave read = file.read();
            helper.assertTrue(read != null && read.choices().runSeed() == 30, "not the last save");
            for (int i = 0; i < 20; i++) {
                file.write(save(registries, i, someFacts()));
                file.delete();
                helper.assertTrue(!Files.exists(path), "the file is still there");
            }
            helper.assertTrue(file.read() == null, "a finished run came back");
        });
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void runSaveBrokenFileIsPutAside(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        inFolder(helper, (path, file) -> {
            try {
                file.write(save(registries, 1, someFacts()));
                file.flush();
                byte[] whole = Files.readAllBytes(path);
                Files.write(path, java.util.Arrays.copyOf(whole, whole.length / 2));
                helper.assertTrue(file.read() == null, "half a file was read");
                helper.assertTrue(!file.exists() && Files.exists(path.resolveSibling(SaveFile.NAME + ".broken")), "the broken file is in the way");
                file.write(save(registries, 2, someFacts()));
                RunSave read = file.read();
                helper.assertTrue(read != null && read.choices().runSeed() == 2, "no new run after a broken one");
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        });
    }

    /** Runs don't go on in another build, also not in one from before builds were noted. Nothing else in the folder is touched. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void runSaveOfAnotherBuildIsDropped(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        inFolder(helper, (path, file) -> {
            try {
                Path other = Files.writeString(path.resolveSibling("profile.dat"), "unlocks");
                RunSave mine = save(registries, 1, someFacts());
                for (String build : new String[] {"0.0.1-another", ""}) {
                    file.write(new RunSave(build, mine.choices(), mine.parts(), mine.players()));
                    file.flush();
                    helper.assertTrue(SaveFile.left(path) == null, "the menu offers a run of build '" + build + "'");
                    helper.assertTrue(file.read() == null && !Files.exists(path), "a run of build '" + build + "' is still there");
                }
                file.write(mine);
                file.flush();
                helper.assertTrue(SaveFile.left(path) != null && !file.dropOther() && mine.equals(file.read()), "a run of this build is gone");
                helper.assertTrue(Files.exists(other), "something else was deleted");
            } catch (IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        });
    }

    /** A part that throws or comes from a newer build. */
    private record Faulty(String id, int version, boolean onSave, boolean onLoad) implements SavePart {
        @Override
        public CompoundTag save(HolderLookup.Provider registries) {
            if (onSave) throw new IllegalStateException("on purpose, for the test");
            return new CompoundTag();
        }

        @Override
        public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
            if (onLoad) throw new IllegalStateException("on purpose, for the test");
        }
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void runSaveOneBadPartIsLeftOut(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        RunSave save = save(registries, 1, new Faulty("a", 1, true, false), new Faulty("b", 1, false, false), new Faulty("c", 2, false, false), someFacts());
        helper.assertTrue(save.parts().keySet().equals(Set.of("b", "c", Facts.ID)), "saved " + save.parts().keySet());
        Facts facts = new Facts();
        List<String> failed = save.restore(List.of(new Faulty("b", 1, false, true), new Faulty("c", 1, false, false), new Faulty("new", 1, false, true), facts), registries);
        helper.assertTrue(failed.equals(List.of("b", "c")), "could not read " + failed);
        helper.assertTrue(facts.at("terraces").has("fight", "ambush"), "a bad part took the facts with it");
        helper.succeed();
    }

    @SuppressWarnings("unused")
    private static final class Sample {
        @Saved("facts") private int kept;
        @NotSaved("a fight is never saved") private int lost;
        @Saved("nothing") private int misnamed;
        @NotSaved("") private int unexplained;
        private int forgotten;
        private static int forgottenToo;
        private static final int CONSTANT = 1;
    }

    /** The check that finds forgotten state finds it. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void runSaveFindsForgottenState(GameTestHelper helper) {
        List<String> problems = SaveCoverage.problems(Sample.class, Set.of(Facts.ID));
        for (String name : List.of("misnamed", "unexplained", "forgotten", "forgottenToo")) {
            helper.assertTrue(problems.stream().anyMatch(p -> p.startsWith("Sample." + name + " ")), name + " was not found: " + problems);
        }
        helper.assertTrue(problems.size() == 4, "too many: " + problems);
        helper.succeed();
    }

    /** Whoever adds a field to one of these has to say whether a run still needs it after leaving and coming back. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void runStateIsDecidedAbout(GameTestHelper helper) throws ClassNotFoundException {
        for (String name : List.of("run.Run", "run.Progress", "run.Ground", "rooms.level.SiteLoot", "rooms.chest.Chests", "rooms.level.SiteChests",
                "ai.Director", "ai.Purse", "ai.Table", "ai.Watcher", "ai.Watcher$Seen", "stats.RunStats", "stats.PlayerStats")) {
            List<String> problems = SaveCoverage.problems(Class.forName("com.killclaude." + name), Set.of(Facts.ID, "progress", "ground", "shop", "chests", "chest_loot", "director", "stats", "items"));
            helper.assertTrue(problems.isEmpty(), String.join("; ", problems));
        }
        helper.succeed();
    }

    /** Only a real change asks for a new save. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void factsCountChanges(GameTestHelper helper) {
        Facts facts = someFacts();
        int before = facts.changes();
        Facts.Place place = facts.at("terraces");
        helper.assertTrue(!place.mark("fight", "ambush") && !place.mark("chest", "roof", ANN), "marked twice");
        place.set("smile", "found", 2);
        helper.assertTrue(facts.changes() == before, "nothing changed, but it says so");
        helper.assertTrue(place.mark("fight", "next") && facts.changes() == before + 1, "a change was missed");
        helper.succeed();
    }

    /** Every part of a player's pack survives the file, also one the player gets back in another session. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void runSaveKeepsAPack(GameTestHelper helper) {
        ListTag inventory = new ListTag();
        inventory.add(new ItemStack(Items.BREAD, 3).save(helper.getLevel().registryAccess()));
        RunPack pack = new RunPack(inventory, 4, new RunItems.Kept(37, 2, EnumSet.allOf(Tool.class)), EnumSet.allOf(Move.class), 7.5f);
        PackTag before = new PackTag(pack, true);
        PackTag after = PackTag.fromTag(before.toTag());
        helper.assertTrue(before.equals(after), "saved " + before + " and read " + after);
        helper.assertTrue(RunPack.class.getRecordComponents().length == 5 && RunItems.Kept.class.getRecordComponents().length == 3,
                "a player's pack holds something new: add it to PackTag and to this test");
        CompoundTag odd = before.toTag();
        helper.assertTrue(odd.contains("Moves"), "moves from an old save are lost when it is saved again");
        odd.getList("Moves", Tag.TAG_STRING).add(StringTag.valueOf("a_move_that_was_removed"));
        helper.assertTrue(PackTag.fromTag(odd).equals(before), "an unknown move spoils the pack");
        helper.succeed();
    }
}
