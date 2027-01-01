package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.StruckBlocks;
import com.killclaude.combat.arsenal.ActionItem;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.combat.reply.ReplyModule;
import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.spell.staff.Staffs;
import com.killclaude.combat.spell.tome.Tomes;
import com.killclaude.combat.spell.wand.Wands;
import com.killclaude.combat.thrown.ThrownModule;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.toys.Toys;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Every kind of weapon and spell moves a crate that stands in front of the player ({@code combat/LooseHits}). */
@GameTestHolder(KillClaude.MODID)
public final class LooseHitGameTests {
    private LooseHitGameTests() {}

    private static final BlockPos AT = new BlockPos(16, 102, -10);
    private static final String OWNER = "test/loose";

    private record Use(String name, int ticks, Runnable start) {}

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "loose_hits", timeoutTicks = 2800)
    public static void everythingPushesACrate(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        SableBridge.removeInside(s.level, new AABB(AT).inflate(30));
        List<Use> uses = new ArrayList<>();
        uses.add(action(s, "reply all", ReplyModule.REPLY_ALL.get(), false, 1, 30));
        uses.add(action(s, "pointer", MeleeModule.POINTER.get(), false, 1, 30));
        uses.add(action(s, "skewer", MeleeModule.POINTER.get(), true, 1, 30));
        uses.add(action(s, "tab and shift", MeleeModule.TAB_AND_SHIFT.get(), false, 1, 30));
        uses.add(action(s, "dance", MeleeModule.TAB_AND_SHIFT.get(), true, 6, 30));
        uses.add(action(s, "legacy code", MeleeModule.LEGACY_CODE.get(), false, 1, 30));
        uses.add(action(s, "plunge", MeleeModule.LEGACY_CODE.get(), true, 1, 30));
        uses.add(action(s, "git pull", MeleeModule.GIT_PULL.get(), false, 1, 30));
        uses.add(action(s, "ban hammer", MeleeModule.BAN_HAMMER.get(), false, 1, 30));
        uses.add(action(s, "ban", MeleeModule.BAN_HAMMER.get(), true, 1, 30));
        uses.add(action(s, "zero latency", MeleeModule.ZERO_LATENCY.get(), false, 1, 30));
        // At the floor in front of the crate: thrown at the crate itself it bounces back to the thrower.
        Use grenade = action(s, "grenade", ThrownModule.HARD_RESET.get(), false, 1, 60);
        uses.add(new Use("grenade", 60, () -> {
            s.player.setXRot(60);
            grenade.start.run();
        }));
        uses.add(action(s, "cherry pick", ThrownModule.CHERRY_PICKS.get(), false, 1, 30));
        uses.add(action(s, "javelin", ThrownModule.THROW_EXCEPTION.get(), false, 24, 40));
        uses.add(action(s, "zip bomb", ThrownModule.ZIP_BOMB.get(), false, 1, 50));
        uses.add(again(s, action(s, "spark", Wands.SPARK_WAND.get(), false, 4, 40)));
        uses.add(action(s, "thunderstrike", Wands.SPARK_WAND.get(), true, 40, 50));
        uses.add(action(s, "ember", Staffs.EMBER_WAND.get(), false, 4, 30));
        uses.add(action(s, "meteor", Staffs.EMBER_WAND.get(), true, 40, 60));
        uses.add(action(s, "frost", Wands.FROST_WAND.get(), false, 4, 30));
        uses.add(action(s, "ice wave", Wands.FROST_WAND.get(), true, 40, 60));
        uses.add(action(s, "black hole", Tomes.BOOK_OF_GARBAGE_COLLECTION.get(), true, 1, 90));
        uses.add(action(s, "beam", Tomes.BOOK_OF_FULL_ATTENTION.get(), true, 1, 60));
        uses.add(again(s, action(s, "rock", Staffs.HEAVY_LOAD.get(), false, 4, 40)));
        uses.add(action(s, "heavy load", Staffs.HEAVY_LOAD.get(), true, 30, 50));
        uses.add(again(s, action(s, "night", Tomes.DARK_MODE.get(), false, 4, 40)));
        uses.add(action(s, "moon", Tomes.DARK_MODE.get(), true, 1, 60));
        uses.add(action(s, "meteor shower", SpellModule.SCROLL_OF_METEOR_SHOWER.get(), false, 1, 80));
        uses.add(action(s, "interrupt", SpellModule.SCROLL_OF_INTERRUPT.get(), false, 1, 30));
        for (String gun : new String[] {"token_stream", "full_stop"}) {
            uses.add(again(s, new Use(gun, 40, () -> {
                s.player.setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create(gun));
                ArtificeBridge.fireForTest(s.player, s.player.getLookAngle());
            })));
        }
        helper.onEachTick(s::tick);
        int t = 5;
        List<String> still = new ArrayList<>();
        for (Use use : uses) {
            UUID[] crate = {null};
            Vec3[] home = {null};
            helper.runAtTickTime(t, () -> {
                crate[0] = Toys.crate(s.level, AT.offset(0, 1, 3), OWNER);
                s.player.teleportTo(AT.getX() + 0.5, AT.getY() + 1, AT.getZ() + 0.5);
                s.player.getCooldowns().removeCooldown(s.player.getMainHandItem().getItem());
            });
            helper.runAtTickTime(t + 8, () -> {
                home[0] = SableBridge.position(s.level, crate[0]);
                s.player.lookAt(EntityAnchorArgument.Anchor.EYES, home[0]);
                use.start.run();
            });
            double[] far = {0};
            for (int i = 1; i < use.ticks; i++) {
                helper.runAtTickTime(t + 8 + i, () -> {
                    Vec3 now = crate[0] == null ? null : SableBridge.position(s.level, crate[0]);
                    if (now != null) far[0] = Math.max(far[0], now.distanceTo(home[0]));
                });
            }
            helper.runAtTickTime(t + 8 + use.ticks, () -> {
                KillClaude.LOGGER.info("[loose] {} moves a crate {} blocks", use.name, String.format("%.2f", far[0]));
                if (far[0] < 0.25) still.add(use.name);
                PhysicsRegistry.remove(s.level, OWNER);
                SableBridge.removeInside(s.level, new AABB(AT).inflate(30));
                s.player.getInventory().clearContent();
            });
            t += use.ticks + 12;
        }
        helper.runAtTickTime(t, () -> {
            s.check(still.isEmpty(), "a crate stands still for " + still);
            s.done();
        });
    }

    /** What High Noon's mirrors and switches hang on ({@code combat/StruckBlocks}): a swing and a bullet each count once, a swing the other way doesn't. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "struck_blocks", timeoutTicks = 200)
    public static void aWeaponHitsABlock(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        BlockPos block = AT.offset(0, 2, 3);
        int[] hits = {0};
        s.level.setBlockAndUpdate(block, Blocks.GOLD_BLOCK.defaultBlockState());
        StruckBlocks.put(s.level, block, by -> hits[0]++);
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> {
            s.player.teleportTo(AT.getX() + 0.5, AT.getY() + 1, AT.getZ() + 0.5);
            s.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(block));
            LooseHits.swing(s.player, 3.5, 100, LooseHits.BLADE);
            s.check(hits[0] == 1, "a swing counted " + hits[0] + " times");
            s.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(block.offset(0, 0, -6)));
            LooseHits.swing(s.player, 3.5, 100, LooseHits.BLADE);
            s.check(hits[0] == 1, "a swing the other way counted");
            s.player.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(block));
            s.player.setItemInHand(InteractionHand.MAIN_HAND, GunBuilds.create("full_stop"));
            ArtificeBridge.readyForTest(s.player);
            s.check(ArtificeBridge.fireForTest(s.player, s.player.getLookAngle()), "the gun didn't fire");
        });
        helper.runAtTickTime(45, () -> {
            StruckBlocks.remove(s.level, block);
            s.level.removeBlock(block, false);
            s.check(hits[0] == 2, "a swing and a bullet counted " + hits[0] + " times");
            s.done();
        });
    }

    private static Use action(Stage s, String name, Item item, boolean secondary, int hold, int ticks) {
        return new Use(name, ticks, () -> {
            ItemStack stack = new ItemStack(item);
            s.player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            ActionItem action = (ActionItem) item;
            action.press(s.player, stack, secondary);
            for (int i = 1; i <= hold; i++) action.heldTick(s.player, stack, secondary ? 0 : i, secondary ? i : 0);
            action.release(s.player, stack, secondary, hold);
        });
    }

    /** Four shots, a quarter of a second apart: one light shot only nudges a crate. */
    private static Use again(Stage s, Use use) {
        return new Use(use.name, use.ticks, () -> {
            for (int i = 0; i < 4; i++) {
                s.helper.runAfterDelay(1 + i * 5, () -> {
                    s.player.getCooldowns().removeCooldown(s.player.getMainHandItem().getItem());
                    use.start.run();
                });
            }
        });
    }
}
