package com.killclaude.playground;

import com.killclaude.run.Locator;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Locator-bar test marks for the playground: stand-in teammates (armour stands with a head) and
 * objective marks on lodestones. Every mark id starts with {@link #PREFIX}, so Clear and Rebuild
 * remove exactly these.
 */
final class PlaygroundMarkers {
    private PlaygroundMarkers() {}

    static final String PREFIX = "playground/";
    private static final String TEAMMATE_A = PREFIX + "teammate_a";
    private static final String TEAMMATE_B = PREFIX + "teammate_b";

    private static final int Y = Playground.GROUND_Y;
    /** In the physics yard: level with you, off to the right of the plaza. */
    static final Vec3 TEAMMATE_A_SPOT = new Vec3(-56.5, Y + 1, -54.5);
    /** On top of the lift tower: well above you, to test the up arrow. */
    static final Vec3 TEAMMATE_B_SPOT = new Vec3(Yards.LIFT_MIN.getX() + 1.5, Yards.LIFT_MIN.getY() + com.killclaude.physics.PlatformProps.LIFT_RISE + 1,
            Yards.LIFT_MIN.getZ() - 1.5);
    /** Far side of the arena. */
    static final BlockPos GUARDIAN_SPOT = new BlockPos(0, Y + 1, 22);
    /** Far corner of the platform yard. */
    static final BlockPos CHEST_SPOT = new BlockPos(17, Y + 1, 63);
    /** High above the plaza's north edge: the up arrow, and a marker behind you from the spawn. */
    static final BlockPos EXIT_SPOT = new BlockPos(0, Y + 24, -56);

    /** Spawns (or respawns) both stand-in teammates. */
    static int teammates(ServerLevel level) {
        teammate(level, TEAMMATE_A, TEAMMATE_A_SPOT, "A");
        teammate(level, TEAMMATE_B, TEAMMATE_B_SPOT, "B");
        return 2;
    }

    private static void teammate(ServerLevel level, String id, Vec3 at, String letter) {
        removeEntity(level, Locator.get(id));
        ArmorStand stand = EntityType.ARMOR_STAND.create(level);
        if (stand == null) return;
        stand.moveTo(at.x, at.y, at.z, 180f, 0f);
        stand.setCustomName(Component.translatable("killclaude.playground.dummy_teammate", letter));
        stand.setCustomNameVisible(true);
        stand.setInvulnerable(true);
        stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.PLAYER_HEAD));
        level.addFreshEntity(stand);
        Locator.put(id, new Locator.Mark(Locator.Kind.TEAMMATE, level.dimension(), at, stand.getUUID(), UUID.randomUUID(), false));
    }

    /** Flips teammate A between up and downed; returns the new state, or null if there is no teammate A. */
    @Nullable
    static Boolean toggleDowned() {
        Locator.Mark mark = Locator.get(TEAMMATE_A);
        if (mark == null) return null;
        Locator.put(TEAMMATE_A, mark.withDowned(!mark.downed()));
        return !mark.downed();
    }

    static void objective(ServerLevel level, String name, Locator.Kind kind, BlockPos at) {
        level.setBlock(at, Blocks.LODESTONE.defaultBlockState(), Block.UPDATE_ALL);
        Locator.put(PREFIX + name, Locator.Mark.goal(kind, level.dimension(), Vec3.atBottomCenterOf(at.above()),
                Component.translatable("killclaude.playground.btn.loc_" + name), 0xFFFFFF));
    }

    private static final String ICONS = PREFIX + "icon_";

    /** Four marks in a row ahead of the viewer, to compare their icons. Takes away the last four: the bar shows only so many. */
    static void icons(ServerLevel level, Vec3 from, float yaw, List<Locator.Kind> kinds, List<String> names) {
        Locator.removeAll(ICONS);
        Vec3 ahead = Vec3.directionFromRotation(0, yaw), right = Vec3.directionFromRotation(0, yaw + 90);
        for (int i = 0; i < kinds.size(); i++) {
            Vec3 at = from.add(ahead.scale(16)).add(right.scale((i - (kinds.size() - 1) / 2.0) * 6));
            Locator.put(ICONS + i, Locator.Mark.goal(kinds.get(i), level.dimension(), at, Component.translatable(names.get(i)), 0xFFFFFF));
        }
    }

    /** Removes every playground mark, its armour stand and its lodestone. */
    static int clear(ServerLevel level) {
        removeEntity(level, Locator.get(TEAMMATE_A));
        removeEntity(level, Locator.get(TEAMMATE_B));
        for (BlockPos pos : new BlockPos[] {GUARDIAN_SPOT, CHEST_SPOT, EXIT_SPOT}) {
            if (level.getBlockState(pos).is(Blocks.LODESTONE)) level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        return Locator.removeAll(PREFIX);
    }

    private static void removeEntity(ServerLevel level, @Nullable Locator.Mark mark) {
        if (mark == null || mark.entity() == null) return;
        var entity = level.getEntity(mark.entity());
        if (entity != null) entity.discard();
    }
}
