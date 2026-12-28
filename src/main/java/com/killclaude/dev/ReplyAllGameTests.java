package com.killclaude.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.reply.ReplyModule;
import com.killclaude.combat.reply.ReplyTuning;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyProjectileEntity;
import com.killclaude.enemy.EnemyProjectiles;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Reply All (docs/m1b/arsenal.md §4b). */
@GameTestHolder(KillClaude.MODID)
public final class ReplyAllGameTests {
    private ReplyAllGameTests() {}

    private static final BlockPos AT = new BlockPos(16, 102, -10);

    /** A shot in front goes to its sender, with copies to the others. One behind is left alone by a plain swing, and caught by the round one. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "reply_all", timeoutTicks = 160)
    public static void shotsGoBack(GameTestHelper helper) {
        Stage s = new Stage(helper, AT);
        s.sheetNoCrit();
        s.player.getInventory().setItem(0, new ItemStack(ReplyModule.REPLY_ALL.get()));
        s.player.getInventory().selected = 0;
        LivingEntity sender = sturdy(s.enemy(KcIds.id("spinner"), new Vec3(0, 1, 9))), other = sturdy(s.enemy(KcIds.id("spinner"), new Vec3(5, 1, 9)));
        EnemyProjectileEntity[] behind = new EnemyProjectileEntity[1];
        helper.onEachTick(s::tick);
        helper.runAtTickTime(5, () -> {
            shot(s, sender, new Vec3(0, 2, 3));
            behind[0] = shot(s, other, new Vec3(0, 2, -3.5));
            behind[0].setDeltaMovement(Vec3.ZERO);
            press(s, false);
        });
        helper.runAtTickTime(40, () -> {
            s.near(500 - sender.getHealth(), ReplyTuning.REPLY_DAMAGE, "the sender");
            s.near(500 - other.getHealth(), ReplyTuning.COPY_DAMAGE, "the other one");
            s.check(behind[0].isAlive(), "a plain swing caught what is behind");
            press(s, true);
        });
        helper.runAtTickTime(75, () -> {
            s.check(behind[0].isRemoved(), "the round swing missed what is behind");
            s.near(500 - other.getHealth(), ReplyTuning.COPY_DAMAGE + ReplyTuning.REPLY_DAMAGE, "its sender");
            s.near(500 - sender.getHealth(), ReplyTuning.COPY_DAMAGE + ReplyTuning.REPLY_DAMAGE, "the copy of the second");
            sender.discard();
            // Nobody left who fired it: the nearest gets it.
            shot(s, sender, new Vec3(0, 2, 2.5));
            press(s, false);
        });
        helper.runAtTickTime(110, () -> {
            s.near(500 - other.getHealth(), ReplyTuning.COPY_DAMAGE + 2 * ReplyTuning.REPLY_DAMAGE, "a shot without a sender");
            other.discard();
            s.done();
        });
    }

    private static EnemyProjectileEntity shot(Stage s, LivingEntity owner, Vec3 offset) {
        return EnemyProjectiles.spawn(s.level, owner, Vec3.atLowerCornerOf(s.base).add(0.5, 0, 0.5).add(offset), new Vec3(0, 0, -1), 6, ProjectileColor.ORANGE, 2, KcIds.id("test"), 200);
    }

    private static void press(Stage s, boolean secondary) {
        ActionServer.onInput(new ArsenalInputPayload(secondary, true), s.player);
        ActionServer.onInput(new ArsenalInputPayload(secondary, false), s.player);
    }

    private static LivingEntity sturdy(LivingEntity e) {
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        e.setHealth(500);
        return e;
    }
}
