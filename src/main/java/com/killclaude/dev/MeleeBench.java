package com.killclaude.dev;

import com.killclaude.combat.arsenal.ActionServer;
import com.killclaude.combat.arsenal.ArsenalInputPayload;
import com.killclaude.combat.melee.MeleeModule;
import com.killclaude.dev.ItemGameTests.Stage;
import com.killclaude.enemy.EnemyEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * A floor, a player with one melee weapon in hand who never crits and cannot die, and enemies that stand, for the tests of one weapon
 * ({@code dev/melee}). The player looks along +z. Call {@link #tick} every tick and {@link #done} at the end.
 */
public final class MeleeBench {
    private final GameTestHelper helper;
    private final Stage stage;
    private final List<LivingEntity> made = new ArrayList<>();

    /** @param spot which floor: tests of one batch each take another number */
    public MeleeBench(GameTestHelper helper, String weapon, int spot) {
        this.helper = helper;
        this.stage = new Stage(helper, new BlockPos(16 + spot * 64, 160, -10));
        stage.cannotDie();
        stage.sheetNoCrit();
        stage.player.getInventory().clearContent();
        stage.player.getInventory().setItem(0, new ItemStack(MeleeModule.byId(weapon).get()));
        stage.player.getInventory().selected = 0;
        stage.tick();
    }

    public ServerPlayer player() {
        return stage.player;
    }

    /** A Token with a thousand health that does nothing, {@code x} to the player's left and {@code z} ahead. */
    public LivingEntity enemy(double x, double z) {
        LivingEntity e = stage.enemy(BuiltInRegistries.ENTITY_TYPE.getKey(EnemyEntities.TOKEN.get()), new Vec3(x, 1, z));
        e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        e.setHealth(1000);
        made.add(e);
        return e;
    }

    public void tick() {
        stage.tick();
    }

    public void press(boolean secondary) {
        ActionServer.onInput(new ArsenalInputPayload(secondary, true), stage.player);
    }

    public void release(boolean secondary) {
        ActionServer.onInput(new ArsenalInputPayload(secondary, false), stage.player);
    }

    /** Puts the weapon away, which must end whatever its skill is doing. */
    public void putAway() {
        stage.player.getInventory().selected = 1;
    }

    public double lost(LivingEntity target) {
        return target.getMaxHealth() - target.getHealth();
    }

    public void lost(LivingEntity target, double want, String what) {
        stage.near(lost(target), want, what);
    }

    public void check(boolean ok, String message) {
        stage.check(ok, message);
    }

    public void done() {
        made.forEach(LivingEntity::discard);
        helper.succeed();
    }
}
