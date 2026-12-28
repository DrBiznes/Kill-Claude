package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.sound.KcSounds;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Figurehead, boss of The Wreck (docs/layers/cache/README.md §7a). A carved lady with a gray steel anchor on a chain round her waist. While it
 * is dug into the floor she stands through any roll. She pulls it out for her two big attacks: roll the ship then, and she goes over with the anchor on top of
 * her. In the last round she catches the mast on her way, and wants one more roll or a few good hits.
 */
public class FigureheadEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 140;
    /** What it takes to knock her off the mast. */
    private static final float GRIP = 45;
    private static final int STUN_TICKS = 120, HANGS = 150, ROUND_PAUSE = 60, ANCHOR_OUT = 7;
    private static final double GLIDE = 0.13, RUSH = 0.9;
    private static final float SWING_DAMAGE = 4, WAVE_DAMAGE = 4, SPLINTER_DAMAGE = 2.4f, REACH = 8;
    private static final RawAnimation ANIM_HANG = RawAnimation.begin().thenLoop("hang");

    private enum Attack {
        SWING("swing", 20), WAVE("wave", 20), SPLINTERS("splinters", 14);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** The hold she fights in. Everything in the world. */
    public interface Arena {
        /** The middle of the floor as the ship lies now. */
        Vec3 centre();

        double halfX();

        double halfZ();

        /** What she catches hold of, as the ship lies now. */
        Vec3 bar();

        /** A round begins. */
        void begin(int round);

        /** How long until the ship can be rolled again: the winches are free while she hangs. */
        void slack();
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(FigureheadEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_HANGS = SynchedEntityData.defineId(FigureheadEntity.class, EntityDataSerializers.BOOLEAN);

    private @Nullable Arena arena;
    private int attackIn = 50, restFor, actions;
    private Vec3 rushTo = Vec3.ZERO;
    private float grip;
    private int hangs;
    private final Set<UUID> struck = new HashSet<>();

    public FigureheadEntity(EntityType<? extends FigureheadEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    /** Without a ship round her, in the lab, she fights where she stands. */
    private Arena arena() {
        if (arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            arena = new Arena() {
                @Override
                public Vec3 centre() {
                    return here;
                }

                @Override
                public double halfX() {
                    return 10;
                }

                @Override
                public double halfZ() {
                    return 14;
                }

                @Override
                public Vec3 bar() {
                    return here.add(0, 10, 0);
                }

                @Override
                public void begin(int round) {}

                @Override
                public void slack() {}
            };
        }
        return arena;
    }

    // ---- Rounds ---------------------------------------------------------------------------------------

    @Override
    protected void startRound(int round) {
        actions = 0;
        hang(false);
        arena().begin(round);
        next(ROUND_PAUSE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING) return;
        hang(false);
        enter(EnemyState.STUNNED);
    }

    public boolean hanging() {
        return entityData.get(DATA_HANGS);
    }

    private void hang(boolean on) {
        entityData.set(DATA_HANGS, on);
        hangs = 0;
        grip = GRIP;
    }

    /** Whether nothing holds her to the floor just now. */
    public boolean anchorOut() {
        if (attackKind() == Attack.SPLINTERS) return false;
        return switch (getEnemyState()) {
            case TELEGRAPH -> stateTicks >= ANCHOR_OUT;
            case ATTACK -> true;
            // Until it is back in the floor.
            case RECOVER -> stateTicks < 14;
            default -> false;
        };
    }

    /** @param at the same spot of the ship as it lies now, in the world */
    public void onRoll(Vec3 at) {
        boolean out = anchorOut(), held = hanging();
        Vec3 to = inside(at);
        setPos(to.x, arena().centre().y, to.z);
        EnemyState state = getEnemyState();
        if (isFreed() || state == EnemyState.SPAWNING || state == EnemyState.BREAKING || state == EnemyState.STUNNED) return;
        if (held) {
            fall();
        } else if (!out) {
            // It takes more than that.
            playEnemySound(SoundEvents.ANVIL_PLACE, 1.6f, 0.6f);
            next(24);
        } else if (round() == ROUNDS) {
            grab();
        } else {
            fall();
        }
    }

    private void grab() {
        hang(true);
        Vec3 bar = arena().bar();
        setPos(bar.x, bar.y - 5, bar.z);
        enter(EnemyState.RECOVER);
        restFor = HANGS;
        arena().slack();
        playEnemySound(SoundEvents.CHAIN_PLACE, 2f, 0.6f);
        playEnemySound(SoundEvents.LADDER_STEP, 2f, 0.5f);
    }

    /** Over she goes, and the anchor after her. */
    private void fall() {
        setPos(getX(), arena().centre().y, getZ());
        if (level() instanceof ServerLevel server) server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_PLANKS.defaultBlockState()), getX(), getY() + 0.4, getZ(), 70, 1.4, 0.3, 1.4, 0.15);
        playEnemySound(SoundEvents.ANVIL_LAND, 1.6f, 0.6f);
        playEnemySound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1.2f, 0.6f);
        forceDown();
    }

    /** On the mast every hit counts against her grip. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (hanging() && !level().isClientSide && source.getEntity() != null && !(source.getDirectEntity() instanceof com.killclaude.combat.PlayerAlly)) {
            grip -= amount;
            playEnemySound(SoundEvents.WOOD_HIT, 1.4f, 0.8f);
            if (grip <= 0) fall();
            return false;
        }
        return super.hurt(source, amount);
    }

    // ---- What she does --------------------------------------------------------------------------------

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
        return List.of("swing", "wave", "splinters");
    }

    @Override
    protected boolean attackAnimLoops() {
        return attackKind() == Attack.WAVE;
    }

    @Override
    protected @Nullable RawAnimation stateAnimation(EnemyState state) {
        return hanging() ? ANIM_HANG : super.stateAnimation(state);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        if (hanging()) {
            hangs++;
            if (hangs < HANGS) return;
            // Nobody came. She lets herself down.
            hang(false);
            setPos(getX(), arena().centre().y, getZ());
            next(30);
            return;
        }
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                if (target == null) return;
                stalk(target);
                if (ticks >= attackIn) begin(choose(target), target);
            }
            case TELEGRAPH -> {
                if (ticks == ANCHOR_OUT && attackKind() != Attack.SPLINTERS) playEnemySound(SoundEvents.CHAIN_BREAK, 1.8f, 0.6f);
                if (ticks < telegraphDuration()) return;
                enterAttack();
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case SWING -> {
                        if (ticks == 2) swing();
                        if (ticks >= 11) rest(26);
                    }
                    case WAVE -> wave(ticks);
                    case SPLINTERS -> {
                        if (ticks == 1) splinters();
                        if (ticks >= 8) rest(16);
                    }
                }
            }
            case RECOVER -> {
                if (ticks >= restFor) next(new int[] {40, 34, 28}[round() - 1]);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) next(30);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private void enterAttack() {
        setEnemyState(EnemyState.ATTACK);
        triggerAction("attack_" + attackKind().anim);
        struck.clear();
    }

    /** After her guest, up to where the anchor reaches. */
    private void stalk(Player guest) {
        Vec3 to = guest.position().subtract(position()).multiply(1, 0, 1);
        if (to.length() > 5) {
            Vec3 at = inside(position().add(to.normalize().scale(GLIDE)));
            setPos(at.x, arena().centre().y, at.z);
        }
        if (to.length() > 0.1) turnTo(yawOf(to.x, to.z), 7);
    }

    private Vec3 inside(Vec3 at) {
        Vec3 c = arena().centre();
        return new Vec3(Mth.clamp(at.x, c.x - arena().halfX(), c.x + arena().halfX()), at.y, Mth.clamp(at.z, c.z - arena().halfZ(), c.z + arena().halfZ()));
    }

    /** Two out of three pull the anchor out. */
    private Attack choose(Player guest) {
        Attack out = new Attack[] {Attack.SWING, Attack.SPLINTERS, Attack.WAVE}[actions++ % 3];
        double far = guest.position().subtract(position()).horizontalDistance();
        if (out == Attack.SWING && far > REACH + 2) return Attack.WAVE;
        return out == Attack.WAVE && far < 4 ? Attack.SWING : out;
    }

    private void begin(Attack attack, Player guest) {
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        Vec3 to = guest.position().subtract(position());
        float yaw = yawOf(to.x, to.z);
        faceYaw(yaw);
        float length = REACH;
        if (attack == Attack.WAVE) {
            Vec3 dir = dirOfYaw(yaw), end = position();
            for (double gone = 0; gone < to.horizontalDistance() + 6; gone += 0.5) {
                Vec3 step = end.add(dir.scale(0.5));
                if (!inside(step).closerThan(step, 0.01)) break;
                end = step;
            }
            rushTo = end;
            length = (float) end.subtract(position()).horizontalDistance() + 1.5f;
        } else if (attack == Attack.SPLINTERS) {
            length = 14;
        }
        lockTelegraph(yaw, length, arena().centre().y);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attack.anim);
        playEnemySound((switch (attack) {
            case SWING -> KcSounds.WARN_SLAM;
            case WAVE -> KcSounds.WARN_LINE;
            case SPLINTERS -> KcSounds.WARN_THROW;
        }).value(), 1.5f, 1f);
    }

    /** Half a circle in front of her. */
    private void swing() {
        playEnemySound(SoundEvents.PLAYER_ATTACK_SWEEP, 2f, 0.5f);
        playEnemySound(SoundEvents.ANVIL_LAND, 0.8f, 0.7f);
        Vec3 dir = dirOfYaw(aimYaw());
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(REACH, 0.5, REACH), this::canHit)) {
            Vec3 to = player.position().subtract(position()).multiply(1, 0, 1);
            if (to.length() > REACH + 0.3 || to.dot(dir) < 0) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("figurehead_swing"), DamageEvent.Kind.MELEE, SWING_DAMAGE).knockback(to.normalize().scale(0.9).add(0, 0.35, 0)));
        }
    }

    private void wave(int ticks) {
        boolean there = rush(new Vec3(rushTo.x, getY(), rushTo.z), RUSH);
        if (ticks % 4 == 0) playEnemySound(SoundEvents.CHAIN_STEP, 1.6f, 0.6f);
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.35, 0, 0.35), this::canHit)) {
            if (!struck.add(player.getUUID())) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("figurehead_wave"), DamageEvent.Kind.MELEE, WAVE_DAMAGE).knockback(dirOfYaw(aimYaw()).scale(0.9).add(0, 0.35, 0)));
        }
        if (there || ticks >= 60) rest(28);
    }

    private void splinters() {
        if (!(level() instanceof ServerLevel server)) return;
        for (int i = -2; i <= 2; i++) {
            Vec3 dir = dirOfYaw(aimYaw() + i * 15);
            EnemyProjectiles.spawn(server, this, new Vec3(getX() + dir.x * 1.4, getY() + 1.1, getZ() + dir.z * 1.4), dir, 15, ProjectileColor.ORANGE, SPLINTER_DAMAGE, KcIds.id("figurehead_splinters"), 60, false);
        }
        playEnemySound(SoundEvents.WOOD_BREAK, 2f, 0.7f);
    }

    // ---- Warnings and what is synced ------------------------------------------------------------------

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack kind = attackKind();
        float progress = telegraphProgress(partialTick), yaw = aimYaw(), length = telegraphLength();
        boolean flash = FloorMarks.flashes(kind.telegraph - clientTelegraphTicks(partialTick));
        Vec3 here = new Vec3(getX(), telegraphFloorY(), getZ());
        return switch (kind) {
            case SWING -> List.of(Mark.fan(here, yaw, length, 90, progress, flash));
            case WAVE -> List.of(Mark.line(here, yaw, length, 1.5f, progress, flash, 0));
            case SPLINTERS -> java.util.stream.IntStream.rangeClosed(-2, 2).mapToObj(i -> Mark.line(here, yaw + i * 15, length, 0.3f, progress, flash, 0)).toList();
        };
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
        builder.define(DATA_HANGS, false);
    }
}
