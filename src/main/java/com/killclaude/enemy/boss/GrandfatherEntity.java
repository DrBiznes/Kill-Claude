package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.enemy.ProjectilePatterns;
import com.killclaude.rooms.content.onboarding.built.clock.ClockHandEntity;
import com.killclaude.sound.KcSounds;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Grandfather, boss of The Clock Tower (docs/layers/onboarding/CLOCK_TOWER.md). He knows exactly when the hand comes round and hops over it. A
 * bell makes it leap, and that he doesn't expect. In the second round he hears a leap that comes from far away; in the last there are two
 * hands, and he can only hop over one of them.
 */
public class GrandfatherEntity extends BossEntity implements FloorMarks, ClockHandEntity.Swept {
    public static final double HP_PER_ROUND = 120;
    private static final int STUN_TICKS = 120, ROUND_PAUSE = 50;
    /** Ticks he is busy with a hop, and until he can do the next. */
    public static final int HOP = 12, WINDED = 26;
    /** How far a leap may have come in the second round, in degrees, before he hears it. */
    public static final double HEARS = 100;
    private static final double WALK = 0.14;
    private static final float CHIME_DAMAGE = 3, PENDULUM_DAMAGE = 4, CUCKOO_DAMAGE = 2.4f, REACH = 6;

    private enum Attack {
        CHIME("chime", 20), PENDULUM("pendulum", 18), CUCKOO("cuckoo", 14);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** The dial he walks on. In the world. */
    public interface Arena {
        Vec3 centre();

        double radius();

        void begin(int round);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(GrandfatherEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    private int attackIn = 40, restFor, actions, hopped = -100;

    public GrandfatherEntity(EntityType<? extends GrandfatherEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    /** Without a dial under him, in the lab, he fights where he stands. */
    private Arena arena() {
        if (arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            arena = new Arena() {
                @Override
                public Vec3 centre() {
                    return here;
                }

                @Override
                public double radius() {
                    return 9;
                }

                @Override
                public void begin(int round) {}
            };
        }
        return arena;
    }

    @Override
    protected void startRound(int round) {
        actions = 0;
        arena().begin(round);
        next(ROUND_PAUSE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING) return;
        enter(EnemyState.STUNNED);
    }

    // ---- The hands ------------------------------------------------------------------------------------

    /** Whether he hops over what comes now. For the robot too. */
    public boolean ready(double came) {
        return tickCount - hopped >= WINDED && (round() == 3 || round() == 2 && came > HEARS);
    }

    @Override
    public boolean onHand(ClockHandEntity hand, boolean leap, @Nullable ServerPlayer by) {
        EnemyState state = getEnemyState();
        if (isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING || state == EnemyState.STUNNED) return true;
        if (!leap || ready(hand.came())) {
            hopped = tickCount;
            triggerAnim("hop", "hop");
            playEnemySound(SoundEvents.WOOD_STEP, 1.6f, 0.6f);
            return true;
        }
        if (level() instanceof ServerLevel server) server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DARK_OAK_PLANKS.defaultBlockState()), getX(), getY() + 0.6, getZ(), 60, 1, 0.4, 1, 0.15);
        playEnemySound(SoundEvents.BELL_BLOCK, 2f, 0.6f);
        playEnemySound(SoundEvents.ANVIL_LAND, 1.2f, 0.7f);
        forceDown();
        return true;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<>(this, "hop", 0, state -> PlayState.STOP).triggerableAnim("hop", RawAnimation.begin().thenPlay("hop")));
    }

    // ---- What he does ---------------------------------------------------------------------------------

    private void next(int in) {
        attackIn = in;
        enter(EnemyState.MOVE);
    }

    private void rest(int ticks) {
        restFor = ticks;
        enter(EnemyState.RECOVER);
    }

    private Attack attackKind() {
        return Attack.values()[Mth.clamp(entityData.get(DATA_ATTACK), 0, 2)];
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }

    @Override
    protected String attackName() {
        return attackKind().anim;
    }

    @Override
    protected List<String> attackNames() {
        return List.of("chime", "pendulum", "cuckoo");
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                if (target == null) return;
                stalk(target);
                if (ticks >= attackIn && tickCount - hopped > HOP) begin(choose(target), target);
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
            }
            case ATTACK -> {
                if (ticks == (attackKind() == Attack.CUCKOO ? 1 : 2)) {
                    switch (attackKind()) {
                        case CHIME -> chime();
                        case PENDULUM -> pendulum();
                        case CUCKOO -> cuckoo();
                    }
                }
                if (ticks >= 10) rest(18);
            }
            case RECOVER -> {
                if (ticks >= restFor) next(new int[] {44, 36, 30}[round() - 1]);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) next(30);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** Slowly after his guest, but never onto the middle of the dial, where no hand reaches him. */
    private void stalk(Player guest) {
        Vec3 to = guest.position().subtract(position()).multiply(1, 0, 1), c = arena().centre();
        if (to.length() > 3.5) {
            Vec3 off = position().add(to.normalize().scale(WALK)).subtract(c).multiply(1, 0, 1);
            double far = Mth.clamp(off.length(), 4, arena().radius() - 1.6);
            Vec3 at = c.add((off.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : off.normalize()).scale(far));
            // Round the middle if his guest is on the far side.
            if (at.distanceToSqr(position()) < 1e-4) at = c.add(off.normalize().yRot(0.03f).scale(far));
            setPos(at.x, c.y, at.z);
        }
        if (to.length() > 0.1) turnTo(yawOf(to.x, to.z), 6);
    }

    private Attack choose(Player guest) {
        Attack out = Attack.values()[actions++ % 3];
        return out == Attack.PENDULUM && guest.position().subtract(position()).horizontalDistance() > REACH + 1 ? Attack.CUCKOO : out;
    }

    private void begin(Attack attack, Player guest) {
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        Vec3 to = guest.position().subtract(position());
        float yaw = yawOf(to.x, to.z);
        faceYaw(yaw);
        lockTelegraph(yaw, attack == Attack.CUCKOO ? 14 : REACH, arena().centre().y);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attack.anim);
        playEnemySound((switch (attack) {
            case CHIME -> KcSounds.WARN_BLAST;
            case PENDULUM -> KcSounds.WARN_SLAM;
            case CUCKOO -> KcSounds.WARN_THROW;
        }).value(), 1.5f, 1f);
    }

    private void chime() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 from = position().add(0, 0.2, 0);
        for (Vec3 way : ProjectilePatterns.ring(20, getYRot())) EnemyProjectiles.spawn(server, this, from.add(way.scale(1.3)), way, 8, ProjectileColor.BLUE, CHIME_DAMAGE, KcIds.id("grandfather_chime"), 45, true);
        playEnemySound(SoundEvents.BELL_BLOCK, 2f, 0.5f);
    }

    /** Half a circle in front of him. */
    private void pendulum() {
        playEnemySound(SoundEvents.PLAYER_ATTACK_SWEEP, 2f, 0.6f);
        Vec3 dir = dirOfYaw(aimYaw());
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(REACH, 0.5, REACH), this::canHit)) {
            Vec3 to = player.position().subtract(position()).multiply(1, 0, 1);
            if (to.length() > REACH + 0.3 || to.dot(dir) < 0) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("grandfather_pendulum"), DamageEvent.Kind.MELEE, PENDULUM_DAMAGE).knockback(to.normalize().scale(0.8).add(0, 0.35, 0)));
        }
    }

    private void cuckoo() {
        if (!(level() instanceof ServerLevel server)) return;
        for (int i = -1; i <= 1; i++) {
            Vec3 dir = dirOfYaw(aimYaw() + i * 18);
            EnemyProjectiles.spawn(server, this, new Vec3(getX() + dir.x * 1.3, getY() + 1.1, getZ() + dir.z * 1.3), dir, 14, ProjectileColor.ORANGE, CUCKOO_DAMAGE, KcIds.id("grandfather_cuckoo"), 60, false);
        }
        playEnemySound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 2f, 1.4f);
    }

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack kind = attackKind();
        float progress = telegraphProgress(partialTick), yaw = aimYaw(), length = telegraphLength();
        boolean flash = FloorMarks.flashes(kind.telegraph - clientTelegraphTicks(partialTick));
        Vec3 here = new Vec3(getX(), telegraphFloorY(), getZ());
        return switch (kind) {
            case CHIME -> List.of(Mark.ring(here, 1, 3, progress, flash));
            case PENDULUM -> List.of(Mark.fan(here, yaw, length, 90, progress, flash));
            case CUCKOO -> java.util.stream.IntStream.rangeClosed(-1, 1).mapToObj(i -> Mark.line(here, yaw + i * 18, length, 0.3f, progress, flash, 0)).toList();
        };
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }
}
