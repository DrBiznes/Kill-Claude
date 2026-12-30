package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.belt.BeltBlock;
import com.killclaude.enemy.EnemyState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Bit Bucket, a boss of The Sand Works (docs/layers/sandbox/SAND_WORKS.md): a sand pail as big as a shed, stuck in the middle of its
 * room, that swallows whatever the belts bring. Sand feeds it. A toy brick jams it, and only that opens it. Its horn always
 * turns the belts the way it likes, so they have to be turned round for every load.
 */
public class BitBucketEntity extends BossEntity {
    public static final double HP_PER_ROUND = 150;

    private static final int STUN_TICKS = 140, ROUND_PAUSE = 50;
    /** Bricks it takes, by round. */
    private static final int[] BRICKS = {1, 2, 2};
    /** A load hangs this long before it drops onto its belt, and the horn sounds at the start of it. */
    private static final int HANGS = 34, FALLS = 8;
    /** Between one load and the next. */
    private static final int LOAD_PAUSE = 30;
    /** In the last round the horn sounds a second time, this long after the load has dropped. */
    private static final int SECOND_HORN = 18;
    /** What comes this close to its middle is swallowed. */
    private static final double MOUTH = 3.2;
    private static final double SPIN_REACH = 6.5, BELCH_REACH = 9;
    private static final float SPIN_DAMAGE = 7f, BELCH_DAMAGE = 6f, BITE_DAMAGE = 5f;
    private static final int[] BETWEEN = {55, 45, 38};
    private static final float CARGO_SIZE = 1.5f;
    private static final DustParticleOptions BRICK_RING = new DustParticleOptions(new Vector3f(0.95f, 0.25f, 0.2f), 1.1f), SAND_RING = new DustParticleOptions(new Vector3f(1f, 0.85f, 0.4f), 1.1f);

    private enum Attack {
        SPIN("stomp", 18), THROW("mortar", 20), BELCH("ring", 24);

        /** Whose animations of the stand-in model it borrows. */
        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /**
     * The room it fights in, in world coordinates.
     *
     * @param centre where it stands
     * @param drops  where loads come down, on the belts
     * @param horn   turns the belts: toward it, or away
     */
    public record Arena(Vec3 centre, List<Vec3> drops, Horn horn) {}

    public interface Horn {
        void turn(boolean inward);
    }

    /** Something on its way to a belt, along it, or nowhere. */
    private static final class Load {
        final boolean brick;
        final Entity shown;
        Vec3 at;
        int age;

        Load(boolean brick, Entity shown, Vec3 at) {
            this.brick = brick;
            this.shown = shown;
            this.at = at;
        }
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(BitBucketEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    private final SandHeaps heaps = new SandHeaps(this, KcIds.id("bit_bucket_sand"));
    private final List<Vec3> dropOrder = new ArrayList<>();
    private @Nullable Load load;
    private int loadIn = 40;
    private int loads;
    private int bricks;
    private boolean fed;
    private int attackIn = 40;
    private int bitAt = -100;

    public BitBucketEntity(EntityType<? extends BitBucketEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    /** Spawned without a room, nothing is brought to it. */
    private Arena arena() {
        if (arena == null) arena = new Arena(new Vec3(getX(), floorBelow(), getZ()), List.of(), inward -> {});
        return arena;
    }

    /** What is on its way to it: true for a brick, null for nothing. */
    public @Nullable Boolean coming() {
        return load == null ? null : load.brick;
    }

    /** How many bricks are stuck in it. */
    public int bricks() {
        return bricks;
    }

    // ---------------------------------------------------------------- opened

    @Override
    public void forceDown() {
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK, RECOVER -> {
                playEnemySound(SoundEvents.ANVIL_LAND, 1.4f, 0.8f);
                playEnemySound(SoundEvents.IRON_GOLEM_DAMAGE, 1.6f, 0.6f);
                bricks = 0;
                dropLoad();
                shove(0);
                enter(EnemyState.STUNNED);
            }
            default -> {}
        }
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        bricks = 0;
        loads = 0;
        loadIn = ROUND_PAUSE;
        fed = false;
        next(ROUND_PAUSE);
    }

    private void next(int in) {
        attackIn = in;
        enter(EnemyState.MOVE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        boolean over = !isAlive() || isFreed() || getEnemyState() == EnemyState.BREAKING;
        if (over) {
            heaps.clear();
            dropLoad();
            return;
        }
        heaps.tick(server);
        if (!isDown() && getEnemyState() != EnemyState.SPAWNING && target != null) tickLoad(server);
        if (bricks > 0 && tickCount % 6 == 0) server.sendParticles(ParticleTypes.SMOKE, getX(), getY(1), getZ(), 4, 0.5, 0.1, 0.5, 0.02);
    }

    @Override
    public void remove(RemovalReason reason) {
        dropLoad();
        super.remove(reason);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(40);
            }
            case MOVE -> {
                if (target == null) return;
                turnTo(yawOf(target.getX() - getX(), target.getZ() - getZ()), 5);
                bite();
                if (fed) {
                    fed = false;
                    begin(Attack.BELCH);
                } else if (ticks >= attackIn) {
                    begin(foes().stream().anyMatch(p -> flat(p) < SPIN_REACH) ? Attack.SPIN : Attack.THROW);
                }
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
                switch (attackKind()) {
                    case SPIN -> sweep(SPIN_REACH, SPIN_DAMAGE, "bit_bucket_spin", 1.1);
                    case BELCH -> sweep(BELCH_REACH, BELCH_DAMAGE, "bit_bucket_belch", 0.8);
                    case THROW -> toss();
                }
            }
            case ATTACK -> {
                if (ticks >= 14) next(BETWEEN[round() - 1]);
            }
            case STUNNED -> {
                if (ticks % 4 == 0 && level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY(1), getZ(), 2, 0.4, 0.1, 0.4, 0.02);
                if (ticks < STUN_TICKS) return;
                loadIn = LOAD_PAUSE;
                next(30);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private void begin(Attack kind) {
        entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        lockTelegraph(getYRot(), kind == Attack.SPIN ? (float) SPIN_REACH : kind == Attack.BELCH ? (float) BELCH_REACH : 0, arena().centre.y);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.anim);
        playEnemySound(switch (kind) {
            case SPIN -> SoundEvents.ARMOR_EQUIP_IRON.value();
            case THROW -> SoundEvents.SAND_BREAK;
            case BELCH -> SoundEvents.PLAYER_BURP;
        }, 1.8f, 0.6f);
    }

    private double flat(Entity e) {
        return Math.hypot(e.getX() - getX(), e.getZ() - getZ());
    }

    /** Everybody within reach whose feet are near the floor. */
    private void sweep(double reach, float damage, String cause, double push) {
        if (!(level() instanceof ServerLevel server)) return;
        for (int i = 0; i < 40; i++) {
            double a = i * Math.PI / 20;
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), getX() + Math.cos(a) * reach * 0.8, arena().centre.y + 0.3, getZ() + Math.sin(a) * reach * 0.8, 4, 0.5, 0.2, 0.5, 0.1);
        }
        playEnemySound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.6f, 0.5f);
        for (ServerPlayer player : foes()) {
            if (flat(player) > reach || player.getY() - arena().centre.y > 2.5) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id(cause), DamageEvent.Kind.MELEE, damage).knockback(away(player).scale(push).add(0, 0.35, 0)));
        }
    }

    private Vec3 away(Entity e) {
        Vec3 out = e.position().subtract(position()).multiply(1, 0, 1);
        return out.lengthSqr() < 0.01 ? dirOfYaw(getYRot()) : out.normalize();
    }

    /** A heap at every player's feet, and more round them. */
    private void toss() {
        int each = round() + 1;
        for (ServerPlayer player : foes()) {
            Vec3 feet = new Vec3(player.getX(), arena().centre.y, player.getZ());
            heaps.drop(feet, 0);
            double turn = random.nextDouble() * Math.PI * 2;
            for (int i = 0; i < each; i++) {
                double a = turn + i * Math.PI * 2 / each, r = 4 + random.nextDouble() * 2;
                Vec3 at = feet.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                // Not in a wall.
                if (level().getBlockState(BlockPos.containing(at.x, at.y + 0.5, at.z)).isAir()) heaps.drop(at, 4 + i * 3);
            }
        }
        playEnemySound(SoundEvents.SAND_PLACE, 2f, 0.6f);
    }

    /** Whoever lets a belt bring them to its mouth is spat out again. */
    private void bite() {
        if (tickCount - bitAt < 20) return;
        for (ServerPlayer player : foes()) {
            if (flat(player) > MOUTH - 0.6 || BeltBlock.carries(level(), player.position()) == Vec3.ZERO && flat(player) > 2.2) continue;
            bitAt = tickCount;
            playEnemySound(SoundEvents.GENERIC_EAT, 1.8f, 0.6f);
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("bit_bucket_bite"), DamageEvent.Kind.MELEE, BITE_DAMAGE).knockback(away(player).scale(1.1).add(0, 0.4, 0)));
        }
    }

    // ---------------------------------------------------------------- what the belts bring

    private void tickLoad(ServerLevel server) {
        if (load == null) {
            if (arena().drops.isEmpty() || --loadIn > 0) return;
            hang(server);
            return;
        }
        load.age++;
        int fallen = load.age - HANGS;
        DustParticleOptions color = load.brick ? BRICK_RING : SAND_RING;
        if (fallen < 0) {
            if (load.age % 3 == 0) ring(server, load.at, color);
            return;
        }
        if (fallen <= FALLS) {
            show(load, 6.0 * (FALLS - fallen) / FALLS);
            if (fallen == FALLS) server.playSound(null, load.at.x, load.at.y, load.at.z, load.brick ? SoundEvents.STONE_PLACE : SoundEvents.SAND_PLACE, getSoundSource(), 1.8f, 0.7f);
            return;
        }
        if (round() == ROUNDS && fallen == FALLS + SECOND_HORN) horn(!load.brick);
        Vec3 carried = BeltBlock.carries(server, load.at);
        load.at = load.at.add(carried);
        show(load, 0);
        if (load.age % 4 == 0) ring(server, load.at, color);
        Vec3 to = load.at.subtract(position());
        if (Math.hypot(to.x, to.z) <= MOUTH) {
            swallow(server, load.brick);
        } else if (carried == Vec3.ZERO) {
            // Off the end of its belt.
            BlockState block = block(load.brick);
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block), load.at.x, load.at.y + 0.6, load.at.z, 50, 0.5, 0.4, 0.5, 0.1);
            server.playSound(null, load.at.x, load.at.y, load.at.z, SoundEvents.DECORATED_POT_SHATTER, getSoundSource(), 1.2f, 0.8f);
            dropLoad();
        }
    }

    private void hang(ServerLevel server) {
        if (dropOrder.isEmpty()) {
            dropOrder.addAll(arena().drops);
            Collections.shuffle(dropOrder, new java.util.Random(random.nextLong()));
        }
        Vec3 at = dropOrder.removeLast();
        // Always a brick first, then sand, in turns: the one that is missed comes again.
        boolean brick = loads++ % 2 == 0;
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:block_display");
        tag.put("block_state", NbtUtils.writeBlockState(block(brick)));
        tag.putInt("teleport_duration", 2);
        tag.putFloat("view_range", 3f);
        CompoundTag light = new CompoundTag();
        light.putInt("sky", 15);
        light.putInt("block", 15);
        tag.put("brightness", light);
        // An outline in its color, seen through everything: which of the two it is has to be plain from anywhere in the room.
        tag.putBoolean("Glowing", true);
        tag.putInt("glow_color_override", brick ? 0xF24033 : 0xFFD966);
        Entity shown = EntityType.loadEntityRecursive(tag, server, e -> e);
        if (shown == null) return;
        ((com.killclaude.mixin.DisplayAccess) shown).killclaude$setTransformation(new com.mojang.math.Transformation(new Vector3f(-CARGO_SIZE / 2, 0, -CARGO_SIZE / 2), null, new Vector3f(CARGO_SIZE), null));
        shown.addTag(com.killclaude.rooms.level.Site.RUN_TAG);
        load = new Load(brick, shown, at);
        shown.moveTo(at.x, at.y + 6, at.z);
        server.addFreshEntity(shown);
        server.playSound(null, at.x, at.y + 6, at.z, SoundEvents.CHAIN_PLACE, getSoundSource(), 1.8f, 0.7f);
        horn(!brick);
    }

    private static BlockState block(boolean brick) {
        return (brick ? Blocks.RED_GLAZED_TERRACOTTA : Blocks.SAND).defaultBlockState();
    }

    private static void show(Load load, double up) {
        load.shown.setPos(load.at.x, load.at.y + up, load.at.z);
    }

    private static void ring(ServerLevel server, Vec3 at, DustParticleOptions color) {
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            server.sendParticles(color, at.x + Math.cos(a) * 1.4, at.y + 0.15, at.z + Math.sin(a) * 1.4, 1, 0, 0, 0, 0);
        }
    }

    /** Sand it wants, bricks it doesn't. */
    private void horn(boolean inward) {
        arena().horn.turn(inward);
        playEnemySound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 2f, inward ? 1.3f : 0.8f);
    }

    private void swallow(ServerLevel server, boolean brick) {
        dropLoad();
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block(brick)), getX(), getY(1), getZ(), 40, 0.6, 0.3, 0.6, 0.15);
        playEnemySound(SoundEvents.GENERIC_EAT, 2f, 0.5f);
        if (!brick) {
            // It washes a brick down.
            bricks = 0;
            fed = true;
            return;
        }
        playEnemySound(SoundEvents.ANVIL_PLACE, 1f, 1.3f);
        if (++bricks >= BRICKS[round() - 1]) forceDown();
    }

    private void dropLoad() {
        if (load == null) return;
        load.shown.discard();
        load = null;
        loadIn = LOAD_PAUSE;
    }

    // ---------------------------------------------------------------- synced, animated

    private Attack attackKind() {
        return Attack.values()[entityData.get(DATA_ATTACK)];
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }

    @Override
    protected String attackName() {
        return "stomp";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("stomp", "mortar", "ring");
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }

    @Override
    public TelegraphShape telegraphShape() {
        return attackKind() == Attack.THROW ? TelegraphShape.RING : TelegraphShape.FAN;
    }

    /** All the way round. */
    @Override
    public float telegraphHalfWidth() {
        return 180;
    }
}
