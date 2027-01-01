package com.killclaude.dev;

import static com.killclaude.dev.TestKit.check;

import com.killclaude.KillClaude;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.director.LootRolls;
import com.killclaude.items.Passive;
import com.killclaude.layout.Wings;
import com.killclaude.meta.unlock.Catalogue;
import com.killclaude.meta.unlock.Catalogue.Section;
import com.killclaude.meta.unlock.Catalogue.Shown;
import com.killclaude.meta.unlock.Deed;
import com.killclaude.meta.unlock.ItemPool;
import com.killclaude.meta.unlock.Unlocked;
import com.killclaude.meta.unlock.Unlocks;
import com.killclaude.rooms.content.hub.HubStorage;
import com.killclaude.rooms.level.LocalShop;
import com.killclaude.run.save.SavePart;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The item unlocks (docs/UNLOCKS.md): what is locked never turns up, and a first run still has plenty. */
@GameTestHolder(KillClaude.MODID)
public final class UnlockGameTests {
    private UnlockGameTests() {}

    /** Of their own: they change what every other roll would give. */
    private static final String BATCH = "unlocks";

    private static Set<String> locked() {
        return ItemPool.lockedFor(Unlocked.NONE);
    }

    /** Whoever adds an item or a lock sees here whether a new player still has enough. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void unlocksLeaveEnoughForTheFirstRun(GameTestHelper helper) {
        Set<String> locked = locked();
        for (String item : locked) check(helper, Catalogue.byId(item) != null, item + " is locked and is no item of the collection");
        List<Shown> all = Catalogue.all();
        check(helper, new HashSet<>(all.stream().map(Shown::id).toList()).size() == all.size(), "two items share an id");
        check(helper, (all.size() - locked.size()) * 2 >= all.size(), "only " + (all.size() - locked.size()) + " of " + all.size() + " items are there from the start");
        for (Shown shown : all) {
            check(helper, all.stream().anyMatch(o -> o.section() == shown.section() && o.tier() == shown.tier() && !locked.contains(o.id())),
                    "every " + shown.tier() + " of the " + shown.section() + " is locked");
        }
        // A Legendary gun, blade and wand each (james, 2026-12-30).
        for (WeaponLoot.Kind kind : new WeaponLoot.Kind[] {WeaponLoot.Kind.GUN, WeaponLoot.Kind.MELEE_THROWN, WeaponLoot.Kind.MAGIC}) {
            check(helper, WeaponLoot.all().stream().filter(e -> e.kind() == kind && e.tier() == com.killclaude.items.Tier.LEGENDARY && !locked.contains(e.id())).count() == 1,
                    "not one Legendary of the kind " + kind + " is there from the start");
        }
        for (WeaponLoot.Kind kind : WeaponLoot.Kind.values()) {
            check(helper, WeaponLoot.all().stream().noneMatch(e -> e.kind() == kind) || WeaponLoot.all().stream().anyMatch(e -> e.kind() == kind && !locked.contains(e.id())),
                    "every weapon of the kind " + kind + " is locked");
        }
        for (Section section : Section.values()) {
            int n = Catalogue.of(section).size();
            HubStorage.Aisle aisle = HubStorage.Aisle.values()[section.ordinal()];
            check(helper, aisle.name().equals(section.name()), "the aisle " + aisle + " holds the " + section);
            // Room for twice what there is, and all of it at full size today (docs/HUB.md §2b).
            check(helper, aisle.room() >= 2 * n, "the aisle " + aisle + " has room for " + aisle.room() + ", and there are " + n + " things");
            check(helper, aisle.cell(n) == 1, "the " + n + " things of the aisle " + aisle + " no longer fit at full size");
        }
        for (HubStorage.Aisle aisle : HubStorage.Aisle.values()) {
            for (int n = 1; n <= aisle.room(); n++) {
                List<HubStorage.Slot> slots = aisle.slots(n);
                check(helper, slots.size() == n && new HashSet<>(slots.stream().map(HubStorage.Slot::at).toList()).size() == n, n + " things share places in the aisle " + aisle);
                for (HubStorage.Slot slot : slots) {
                    Vec3 off = slot.at().subtract(slot.face().middle());
                    check(helper, Math.abs(off.x) + Math.abs(off.z) <= slot.face().wide() / 2.0 + 1e-6 && off.y >= -1e-6 && off.y <= HubStorage.ROWS - 1 + 1e-6, n + " things hang past a wall of the aisle " + aisle);
                }
            }
        }
        helper.succeed();
    }

    /** Every deed has its words, for once and for many. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void deedsHaveHints(GameTestHelper helper) {
        for (Deed deed : Deed.values()) {
            for (String key : new String[] {"killclaude.deed." + deed.id(), "killclaude.deed." + deed.id() + ".one"}) check(helper, Language.getInstance().has(key), "no words for " + key);
        }
        Set<String> branches = new HashSet<>(Wings.all().stream().map(w -> "branch_" + w.id()).toList());
        Set<String> deeds = new HashSet<>(EnumSet.allOf(Deed.class).stream().map(Deed::id).toList());
        Arrays.stream(Passive.values()).map(p -> "copies_" + p.id).forEach(deeds::add);
        Unlocks.all().forEach((item, goal) -> check(helper, deeds.contains(goal.deed()) || branches.contains(goal.deed()), item + " asks for " + goal.deed() + ", which nobody counts"));
        // Each is an achievement with a name of its own (docs/ACHIEVEMENTS.md).
        Set<String> names = new HashSet<>();
        for (String item : Unlocks.all().keySet()) {
            check(helper, Language.getInstance().has(Unlocks.TITLE + item), "the achievement for " + item + " has no name");
            check(helper, names.add(Unlocks.title(item).getString()), "two achievements are called " + Unlocks.title(item).getString());
        }
        helper.succeed();
    }

    /** No chest, shop or shrine gives what the host lacks, and everything else still comes. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void lockedItemsNeverTurnUp(GameTestHelper helper) {
        Set<String> locked = locked(), seen = new HashSet<>();
        ItemPool.begin(locked);
        try {
            for (LootRolls.Kind kind : new LootRolls.Kind[] {LootRolls.Kind.ITEM, LootRolls.Kind.WEAPON}) {
                for (int i = 0; i < 6000; i++) {
                    ItemStack stack = LootRolls.one(null, kind, 1 + i % 3, i);
                    String id = WeaponLoot.idOf(stack);
                    check(helper, !stack.isEmpty() && !locked.contains(id), kind + " gave " + (stack.isEmpty() ? "nothing" : id));
                    seen.add(id);
                }
            }
            RandomSource random = RandomSource.create(5);
            for (int i = 0; i < 3000; i++) {
                WeaponLoot.Entry entry = WeaponLoot.pick(null, 1 + i % 3, random, EnumSet.allOf(WeaponLoot.Kind.class));
                check(helper, !locked.contains(entry.id()), "a weapon chest gave " + entry.id());
                seen.add(entry.id());
            }
            // What only the locals sell comes from no chest.
            Set<String> theirs = Arrays.stream(LocalShop.values()).map(shop -> shop.special.id).collect(Collectors.toSet());
            for (Shown shown : Catalogue.all()) check(helper, (locked.contains(shown.id()) || theirs.contains(shown.id())) != seen.contains(shown.id()), shown.id() + (seen.contains(shown.id()) ? " came" : " never came"));
        } finally {
            ItemPool.end();
        }
        check(helper, ItemPool.allows(locked.iterator().next()), "still locked after the run");
        helper.succeed();
    }

    /** Counting earns an item at its number, not before, and keeps what this build doesn't know. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void deedsEarnItems(GameTestHelper helper) {
        Unlocks.all().forEach((item, goal) -> {
            Unlocked mine = Unlocked.NONE;
            if (goal.times() > 1) mine = mine.with(goal.deed(), goal.times() - 1, false);
            check(helper, !mine.has(item), item + " came one too early");
            mine = mine.with(goal.deed(), 1, false);
            check(helper, mine.has(item), item + " did not come");
        });
        Unlocked best = Unlocked.NONE.with("weapons_carried", 3, true).with("weapons_carried", 2, true);
        check(helper, best.count("weapons_carried") == 3, "the most ever is " + best.count("weapons_carried"));
        Unlocked odd = new Unlocked(Set.of("from_a_newer_build", "retry"), Map.of("dances", 4)).with("wins", 1, false);
        Unlocked back = Unlocked.PART.codec().parse(NbtOps.INSTANCE, Unlocked.PART.codec().encodeStart(NbtOps.INSTANCE, odd).getOrThrow()).getOrThrow();
        check(helper, back.equals(odd) && back.items().contains("from_a_newer_build") && back.count("dances") == 4, "came back as " + back);
        helper.succeed();
    }

    /** A run that is continued gives what it gave before, whoever hosts it now. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH)
    public static void poolIsSavedWithTheRun(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        try {
            SavePart first = ItemPool.begin(Set.of("retry", "reply_all"));
            CompoundTag tag = first.carry(registries);
            check(helper, tag != null && tag.equals(first.save(registries)), "the next layer gets another pool");
            SavePart second = ItemPool.begin(Set.of("frost_wand"));
            second.load(tag, second.version(), registries);
            check(helper, !ItemPool.allows("retry") && !ItemPool.allows("reply_all") && ItemPool.allows("frost_wand"), "another pool after loading");
        } finally {
            ItemPool.end();
        }
        helper.succeed();
    }
}
