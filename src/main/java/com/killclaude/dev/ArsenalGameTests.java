package com.killclaude.dev;

import static com.killclaude.dev.TestKit.arena;
import static com.killclaude.dev.TestKit.check;
import static com.killclaude.dev.TestKit.fakePlayer;
import static com.killclaude.dev.TestKit.floor;
import static com.killclaude.dev.TestKit.leave;
import static com.killclaude.dev.TestKit.token;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds.GunBuild;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.gun.GunModule;
import com.killclaude.combat.gun.GunTuning;
import com.killclaude.run.kits.StartingSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The gun lock, the gun builds and the starting sets (docs/m1b/arsenal.md). */
@GameTestHolder(KillClaude.MODID)
public final class ArsenalGameTests {
    private ArsenalGameTests() {}

    private static final String BATCH = "arsenal";

    /** Every build bakes, carries its id, rarity and exact modifier list; Iron's Arms reads the slots back. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void gunBuildsBake(GameTestHelper helper) {
        List<GunBuild> builds = GunBuilds.all();
        check(helper, builds.size() == 48, "expected 48 builds, got " + builds.size());
        Set<String> names = new HashSet<>();
        for (GunBuild build : builds) {
            check(helper, names.add(build.id()), "duplicate build " + build.id());
            ItemStack gun = GunBuilds.create(build);
            check(helper, !gun.isEmpty(), "build " + build.id() + " made no stack");
            check(helper, build.id().equals(gun.get(GunModule.GUN_BUILD.get())), build.id() + ": no build component");
            check(helper, ArtificeBridge.bakedModifiers(gun).equals(build.modifiers()),
                    build.id() + ": baked " + ArtificeBridge.bakedModifiers(gun) + " != " + build.modifiers());
            check(helper, gun.getRarity() == build.tier().rarity(), build.id() + ": rarity " + gun.getRarity());
            check(helper, ArtificeBridge.magazineCount(gun) > 0, build.id() + ": empty magazine");
        }
        helper.succeed();
    }

    /** G never opens, for a plain gun or a build, in a zone or out. Goes through the mixin. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void gunModifierLock(GameTestHelper helper) {
        ServerPlayer player = fakePlayer(helper.getLevel());
        player.setItemInHand(InteractionHand.MAIN_HAND, GunKit.gun(GunTuning.SIX_SHOOTER));
        ArtificeBridge.pressModifierKeyForTest(player);
        check(helper, !ArtificeBridge.isModifierMenuOpen(player), "plain gun outside a zone: menu opened, the lock mixin did not apply");
        player.closeContainer();

        player.setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("live_wire"));
        ArtificeBridge.pressModifierKeyForTest(player);
        check(helper, !ArtificeBridge.isModifierMenuOpen(player), "build: menu opened, the lock mixin did not apply");

        // In a combat zone even a plain gun is locked.
        ServerLevel arena = arena(helper);
        player.teleportTo(arena, 0.5, 108, 0.5, Set.of(), 0f, 0f);
        player.hasChangedDimension();
        player.setItemInHand(InteractionHand.MAIN_HAND, GunKit.gun(GunTuning.SIX_SHOOTER));
        ArtificeBridge.pressModifierKeyForTest(player);
        check(helper, !ArtificeBridge.isModifierMenuOpen(player), "plain gun in a zone: menu opened");
        leave(player);
        helper.succeed();
    }

    /** Every starting set is one weapon, the Hotfix and a Stop Button, with some bread; only the Revolver brings bullets. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 20)
    public static void startingSets(GameTestHelper helper) {
        for (StartingSet set : StartingSet.values()) {
            List<ItemStack> items = new java.util.ArrayList<>(set.startingItems());
            int bullets = items.stream().filter(GunKit::isBullet).mapToInt(ItemStack::getCount).sum();
            check(helper, bullets == (set == StartingSet.REVOLVER ? GunTuning.STARTING_BULLETS : 0), set.id() + ": " + bullets + " bullets");
            items.removeIf(GunKit::isBullet);
            check(helper, items.removeIf(s -> s.is(net.minecraft.world.item.Items.BREAD) && s.getCount() == StartingSet.BREAD), set.id() + ": no food");
            check(helper, items.size() == 3 && items.get(1).is(com.killclaude.items.ItemModule.HOTFIX.get()), set.id() + ": starts with " + items);
            check(helper, items.get(items.size() - 1).is(com.killclaude.utility.UtilityModule.STOP_BUTTON.get()), set.id() + ": no Stop Button last");
        }
        check(helper, StartingSet.byId("gunslinger") == StartingSet.REVOLVER, "legacy id gunslinger");
        check(helper, BuiltInRegistries.ITEM.getKey(StartingSet.BLADE.startingItems().get(0).getItem()).equals(KcIds.BLADE), "blade set");
        helper.succeed();
    }
}
