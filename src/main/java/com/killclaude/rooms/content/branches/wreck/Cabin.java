package com.killclaude.rooms.content.branches.wreck;

import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The captain's cabin. A glass sea chest with a key in it stands on the red side, and the door is on the red side too. Only with the green side down
 * does the chest fall far enough to burst, and only with the red side down does anybody get to the door. Server thread only.
 */
public final class Cabin {
    /** Port, bottom and stern corner of the chest. */
    private static final int U = -10, V = -Hull.HIGH, Z = 27;
    /** Where the key ends up: in the corner under it, on the green side. */
    private static final int KEY_U = Hull.WIDE, KEY_V = -Hull.HIGH;
    static final String KEY = "cabin_key", OPEN = "cabin_open";
    /** The grate of the way out. */
    static final int DOOR_Z = 38;
    private static final double REACH = 4.5;

    private final Ship ship;
    private boolean burst, lying;

    static void build(Hull hull) {
        hull.box(U, V, Z, U + 1, V, Z + 1, Blocks.BARREL);
        hull.box(U, V + 1, Z, U + 1, V + 1, Z + 1, Blocks.GLASS);
        hull.set(U, V + 1, Z, Blocks.GLASS.defaultBlockState());
    }

    Cabin(Ship ship) {
        this.ship = ship;
        if (ship.live.facts().has(Wreck.ID, OPEN)) ship.live.openDoor("cabin_out");
        if (ship.live.facts().has(Wreck.ID, KEY)) {
            burst = true;
            gone();
        } else {
            show(U + 1, V + 2);
        }
        ship.onRoll(this::rolled);
        ship.live.after(2, this::tick);
    }

    /** The key, as big as a hand. */
    private void show(int u, int v) {
        ship.live.hide("wreck_key");
        ship.live.show("wreck_key", new ItemStack(Items.TRIAL_KEY), ship.at(u, v, Z), 1.2f);
    }

    private void gone() {
        for (int u = U; u <= U + 1; u++) for (int v = V; v <= V + 1; v++) for (int z = Z; z <= Z + 1; z++) ship.set(u, v, z, Sculpt.AIR);
    }

    public boolean hasKey() {
        return ship.live.facts().has(Wreck.ID, KEY);
    }

    /** Where the key lies, or null. */
    public @Nullable Vec3 key() {
        return lying ? ship.at(KEY_U, KEY_V, Z) : null;
    }

    private void rolled(Side from, Side to) {
        if (hasKey()) return;
        if (lying) show(KEY_U, KEY_V);
        else if (!burst) {
            show(U + 1, V + 2);
            if (to == Side.STARBOARD) {
                ship.hold(70);
                ship.live.after(Ship.TURNS, this::fall);
            }
        }
    }

    private void fall() {
        if (burst) return;
        burst = true;
        BlockPos from = BlockPos.containing(ship.at(U + 1, V, Z));
        ship.live.sound(from, SoundEvents.CHAIN_BREAK, 2f, 0.6f);
        gone();
        ship.live.hide("wreck_key");
        for (int v = V; v <= V + 1; v++) for (int z = Z; z <= Z + 1; z++) {
            BlockPos at = ship.live.site.world(BlockPos.containing(ship.at(U + 1, v, z)));
            FallingBlockEntity piece = FallingBlockEntity.fall(ship.live.level, at, (v == V ? Blocks.BARREL : Blocks.GLASS).defaultBlockState());
            piece.disableDrop();
            piece.addTag(Ship.TAG);
            if (v == V && z == Z) watch(piece);
        }
    }

    private void watch(FallingBlockEntity piece) {
        if (!piece.isRemoved()) {
            ship.live.after(1, () -> watch(piece));
            return;
        }
        lying = true;
        Vec3 at = ship.at(KEY_U, KEY_V, Z);
        BlockPos block = BlockPos.containing(at);
        ship.crash(at, 90);
        ship.live.sound(block, SoundEvents.GLASS_BREAK, 2.4f, 0.7f);
        ship.live.sound(block, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1f, 0.8f);
        show(KEY_U, KEY_V);
    }

    private void tick() {
        if (ship.live.facts().has(Wreck.ID, OPEN)) return;
        ship.live.after(2, this::tick);
        if (lying && !hasKey()) {
            Vec3 key = ship.live.site.world(ship.at(KEY_U, KEY_V, Z));
            for (ServerPlayer player : ship.aboard()) {
                if (player.isSpectator() || player.position().distanceTo(key) > 2.2) continue;
                ship.live.facts().mark(Wreck.ID, KEY);
                lying = false;
                ship.live.hide("wreck_key");
                ship.live.level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.TRIAL_KEY)), key.x, key.y, key.z, 12, 0.2, 0.2, 0.2, 0.08);
                ship.live.sound(BlockPos.containing(ship.at(KEY_U, KEY_V, Z)), SoundEvents.TRIAL_SPAWNER_EJECT_ITEM, 1.4f, 1.2f);
                for (ServerPlayer friend : ship.aboard()) friend.displayClientMessage(Component.translatable("killclaude.wreck.key"), true);
                break;
            }
        }
        if (!hasKey() || ship.side() != Side.PORT) return;
        Vec3 door = ship.live.site.world(ship.at(-Hull.WIDE + 1, 0, DOOR_Z));
        if (ship.aboard().stream().noneMatch(p -> !p.isSpectator() && p.position().distanceTo(door) < REACH)) return;
        ship.live.facts().mark(Wreck.ID, OPEN);
        ship.live.sound(BlockPos.containing(ship.at(-Hull.WIDE + 1, 0, DOOR_Z)), SoundEvents.VAULT_INSERT_ITEM, 1.6f, 1f);
        ship.live.openDoor("cabin_out");
    }
}
