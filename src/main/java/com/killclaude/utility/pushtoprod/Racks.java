package com.killclaude.utility.pushtoprod;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.items.fx.ItemFx;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.utility.UtilityPower;
import com.killclaude.utility.launchpad.Prop;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The racks of Push to Prod (docs/UTILITIES.md). One hangs over the marked spot while the warning runs, drops, hits what is under
 * it and is then a loose body for a few seconds. The body holds down no plate, so it solves no puzzle. Memory only. Server thread only.
 */
public final class Racks {
    private Racks() {}

    /** How far one can mark, and how far under a marked point the floor may be. */
    public static final double MARK = 24, FLOOR_UNDER = 12;
    /** Ticks it hangs, ticks it falls, ticks it then stays. */
    public static final int WARNING = 24, FALL = 8, STAYS = 120;
    /** Damage as written for layer 1. */
    public static final double DAMAGE = 30;
    /** It is two blocks wide, two tall and one deep. The fall is at most this far. */
    public static final int TALL = 2, HIGHEST = 10;
    /** How far past the rack itself the hit reaches. */
    public static final double REACH = 1.0;
    /** Heavy enough to drag and throw with the Tool, light enough to push by walking into it. */
    public static final double MASS = 2.5;
    public static final String NAME = "kc_utility_rack";
    private static final String OWNER = "utility/push_to_prod";
    /** While it settles its own landing hurts nobody a second time. */
    private static final int SETTLING = 10;
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(0.95f, 0.2f, 0.18f), 1.3f);

    private static final class Rack {
        UUID owner;
        ResourceKey<Level> dimension;
        @Nullable Run run;
        List<BlockPos> cells;
        /** The middle of its underside where it lands. */
        Vec3 at;
        int height, age;
        Direction front;
        final List<Display.BlockDisplay> props = new ArrayList<>();
        @Nullable UUID body;
    }

    private static final List<Rack> RACKS = new ArrayList<>();
    private static int made;

    static void register() {
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        // Sable saves bodies with the world: they go before it is written.
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> clear(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> RACKS.clear());
    }

    static void clear(MinecraftServer server) {
        for (Rack rack : List.copyOf(RACKS)) remove(server, rack);
    }

    /** The bodies of this player's racks that have landed, for tests. */
    public static List<UUID> bodies(ServerPlayer player) {
        return RACKS.stream().filter(rack -> rack.owner.equals(player.getUUID()) && rack.body != null).map(rack -> rack.body).toList();
    }

    public static int count(ServerPlayer player) {
        return (int) RACKS.stream().filter(rack -> rack.owner.equals(player.getUUID())).count();
    }

    /** The spot looked at, on the floor: an enemy's feet, or where the look meets the world. Null for thin air. */
    static @Nullable Vec3 aim(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle(), end = eye.add(look.scale(MARK));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 wall = hit.getType() == HitResult.Type.MISS ? end : SableBridge.toWorld(level, hit.getLocation());
        EntityHitResult on = ProjectileUtil.getEntityHitResult(level, player, eye, wall, new AABB(eye, wall).inflate(1),
                e -> KitTargeting.isValidTarget(player, e), 0.4f);
        Vec3 point;
        if (on != null) point = on.getEntity().position().add(0, 0.2, 0);
        else if (hit.getType() == HitResult.Type.MISS) return null;
        else point = wall.subtract(look.scale(0.1)).add(0, hit.getDirection() == Direction.UP ? 0.15 : 0, 0);
        BlockHitResult floor = level.clip(new ClipContext(point, point.add(0, -FLOOR_UNDER, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return floor.getType() == HitResult.Type.MISS || SableBridge.bodyAt(level, floor.getBlockPos()) != null ? null : floor.getLocation();
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        // The room bake's invisible lights are put back after.
        return !level.isOutsideBuildHeight(pos) && (state.isAir() || state.is(Blocks.LIGHT));
    }

    /**
     * Hangs one over the spot, two blocks wide across the way the player faces.
     *
     * @return false if there is no room for a rack and a fall there
     */
    static boolean mark(ServerPlayer player, Vec3 spot) {
        ServerLevel level = player.serverLevel();
        BlockPos base = BlockPos.containing(spot.x, spot.y + 0.01, spot.z);
        Direction front = player.getDirection().getOpposite(), wide = player.getDirection().getClockWise();
        // The second half goes to the side the mark is nearer to.
        if (spot.subtract(Vec3.atCenterOf(base)).dot(Vec3.atLowerCornerOf(wide.getNormal())) < 0) wide = wide.getOpposite();
        BlockPos other = base.relative(wide);
        int clear = 0;
        while (clear < HIGHEST + TALL && free(level, base.above(clear)) && free(level, other.above(clear))) clear++;
        // Under the ceiling: with less than one block to fall there is no crash.
        if (clear < TALL + 1) return false;
        Rack rack = new Rack();
        rack.owner = player.getUUID();
        rack.dimension = level.dimension();
        rack.run = RunManager.current();
        rack.front = front;
        rack.cells = new ArrayList<>();
        for (int y = 0; y < TALL; y++) {
            rack.cells.add(base.above(y));
            rack.cells.add(other.above(y));
        }
        rack.at = new Vec3((base.getX() + other.getX()) / 2.0 + 0.5, base.getY(), (base.getZ() + other.getZ()) / 2.0 + 0.5);
        rack.height = clear - TALL;
        for (BlockPos cell : rack.cells) {
            rack.props.add(Prop.show(level, look(rack), Vec3.atBottomCenterOf(cell).add(0, rack.height, 0), 1, 1, 1, 0xCE3E3A));
        }
        RACKS.add(rack);
        KitFx.sound(level, rack.at, SoundEvents.NOTE_BLOCK_PLING.value(), 1.5f, 0.7f);
        return true;
    }

    private static BlockState look(Rack rack) {
        // A face with lights on it, and no block entity to open or spill.
        return Blocks.OBSERVER.defaultBlockState().setValue(DirectionalBlock.FACING, rack.front);
    }

    private static void tick(MinecraftServer server) {
        // What a crash left behind comes back with the world, and nobody here knows it.
        if (server.getTickCount() % 100 == 0) {
            List<UUID> ours = RACKS.stream().filter(rack -> rack.body != null).map(rack -> rack.body).toList();
            for (ServerLevel level : server.getAllLevels()) {
                if (CombatZones.isCombatZone(level)) SableBridge.removeStrays(level, NAME, ours);
            }
        }
        for (Rack rack : List.copyOf(RACKS)) {
            ServerLevel level = server.getLevel(rack.dimension);
            ServerPlayer owner = server.getPlayerList().getPlayer(rack.owner);
            rack.age++;
            if (level == null || owner == null || owner.level() != level || RunManager.current() != rack.run || rack.age > WARNING + FALL + STAYS) {
                remove(server, rack);
            } else if (rack.age < WARNING) {
                warn(level, rack);
            } else if (rack.age < WARNING + FALL) {
                double left = 1 - Math.pow((rack.age - WARNING + 1) / (double) FALL, 2);
                for (int i = 0; i < rack.props.size(); i++) {
                    Vec3 to = Vec3.atBottomCenterOf(rack.cells.get(i)).add(0, rack.height * left, 0);
                    rack.props.get(i).teleportTo(to.x, to.y, to.z);
                }
            } else if (rack.age == WARNING + FALL) {
                crash(level, owner, rack);
            } else {
                if (rack.body != null && rack.age == WARNING + FALL + SETTLING) SableBridge.harmless(rack.body, false);
                if (rack.body == null || !SableBridge.exists(level, rack.body)) remove(server, rack);
            }
        }
    }

    private static void warn(ServerLevel level, Rack rack) {
        if (rack.age % 2 != 0) return;
        // A ring the size of the hit, and a second one that closes in on the middle as the time runs out.
        double full = 1 + REACH, closing = full * (1 - rack.age / (double) WARNING);
        for (double radius : new double[] {full, closing}) {
            for (int i = 0; i < 20; i++) {
                double a = i * Math.PI / 10;
                level.sendParticles(RED, rack.at.x + Math.cos(a) * radius, rack.at.y + 0.1, rack.at.z + Math.sin(a) * radius, 1, 0, 0, 0, 0);
            }
        }
        if (rack.age % 6 == 0) KitFx.sound(level, rack.at, SoundEvents.NOTE_BLOCK_PLING.value(), 1.5f, 0.8f + rack.age / (float) WARNING);
    }

    private static void crash(ServerLevel level, ServerPlayer owner, Rack rack) {
        rack.props.forEach(Display.BlockDisplay::discard);
        rack.props.clear();
        AABB footprint = AABB.encapsulatingFullBlocks(rack.cells.get(0), rack.cells.get(1));
        AABB hit = new AABB(footprint.minX - REACH, footprint.minY - 0.5, footprint.minZ - REACH, footprint.maxX + REACH, footprint.minY + TALL + 1, footprint.maxZ + REACH);
        double damage = UtilityPower.damage(DAMAGE);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, hit, e -> KitTargeting.isValidTarget(owner, e))) {
            Vec3 out = e.position().subtract(rack.at).multiply(1, 0, 1);
            out = out.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : out.normalize();
            boolean boss = e instanceof BossEntity;
            // Flattened and thrown clear of where the rack comes to stand. A boss only takes the damage.
            Combat.api().damage(DamageEvent.of(owner, e, KcIds.id("push_to_prod"), DamageEvent.Kind.AREA, damage)
                    .knockback(boss ? Vec3.ZERO : out.scale(0.5)).hitStop(6).proc(0.5, 0));
            if (!boss && e.isAlive()) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3), owner);
        }
        // A player in the way is moved out, unhurt.
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, footprint.inflate(0.3), p -> !p.isSpectator())) {
            Vec3 out = player.position().subtract(rack.at).multiply(1, 0, 1);
            out = out.lengthSqr() < 1e-4 ? Vec3.atLowerCornerOf(rack.front.getNormal()) : out.normalize();
            player.push(out.x * 0.6, 0.3, out.z * 0.6);
            player.hurtMarked = true;
        }
        Push.blast(level, rack.at.add(0, 0.5, 0), 3.5, 8, owner);
        solidify(level, rack);
        KitFx.sound(level, rack.at, SoundEvents.ANVIL_LAND, 1.4f, 0.6f);
        KitFx.sound(level, rack.at, SoundEvents.GENERIC_EXPLODE.value(), 0.9f, 1.3f);
        ItemFx.shockwave(level, rack.at.add(0, 0.1, 0), 1 + REACH + 1, 0.8);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.IRON_BLOCK.defaultBlockState()), rack.at.x, rack.at.y + 0.3, rack.at.z, 40, 1, 0.3, 1, 0.1);
    }

    /** The blocks are in the world for no longer than it takes to make them into a body. */
    private static void solidify(ServerLevel level, Rack rack) {
        if (!rack.cells.stream().allMatch(cell -> free(level, cell))) return;
        List<BlockState> before = rack.cells.stream().map(level::getBlockState).toList();
        int quiet = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
        for (BlockPos cell : rack.cells) level.setBlock(cell, look(rack), quiet);
        rack.body = SableBridge.assemble(level, rack.cells, rack.cells.get(0), NAME);
        for (int i = 0; i < rack.cells.size(); i++) level.setBlock(rack.cells.get(i), before.get(i), quiet);
        if (rack.body == null) return;
        PhysicsRegistry.track(level, OWNER + "/" + made++, rack.body);
        SableBridge.setMass(level, rack.body, MASS);
        SableBridge.pressNothing(rack.body, true);
        SableBridge.harmless(rack.body, true);
    }

    private static void remove(MinecraftServer server, Rack rack) {
        RACKS.remove(rack);
        rack.props.forEach(Display.BlockDisplay::discard);
        ServerLevel level = server.getLevel(rack.dimension);
        if (rack.body == null || level == null) return;
        Vec3 at = SableBridge.position(level, rack.body);
        if (at != null) {
            level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 24, 0.7, 0.7, 0.7, 0.03);
            KitFx.sound(level, at, SoundEvents.BEACON_DEACTIVATE, 0.8f, 1.6f);
        }
        SableBridge.remove(level, List.of(rack.body));
        SableBridge.pressNothing(rack.body, false);
        SableBridge.harmless(rack.body, false);
    }
}
