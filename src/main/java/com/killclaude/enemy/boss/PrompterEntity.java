package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.enemy.ProjectilePatterns;
import com.killclaude.sound.KcSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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
 * The Prompter, boss of The Playhouse (docs/layers/onboarding/PLAYHOUSE.md). It never walks: it sinks into one trapdoor and rises out of another.
 * It always shouts at the middle of the stage, and with scenery right in front of it the shout comes back. From the second round on it
 * comes up where nothing stands, so the scenery has to fall while it takes its breath; in the last it takes two shouts in a row.
 */
public class PrompterEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 120;
    private static final int STUN_TICKS = 120, ROUND_PAUSE = 40, DIVE = 10;
    private static final double SHOUT = 15, SHOUT_HALF = 40;
    private static final float SHOUT_DAMAGE = 5, LINES_DAMAGE = 2.4f, STAMP_DAMAGE = 3;

    private enum Attack {
        SHOUT("shout", 32), LINES("lines", 16), STAMP("stamp", 18);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** The stage. Everything is in the world; the trapdoors are 0 to 3. */
    public interface Arena {
        Vec3 middle();

        Vec3 trap(int side);

        /** Whether scenery stands between this trapdoor and the middle. */
        boolean covered(int side);

        void blow(int side);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(PrompterEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    /** The trapdoor it stands in, how many shouts in a row came back, and how often it has looked for a better place. */
    private int side = 1, echoes, moved, actions, attackIn = 40;
    private boolean shoutNext;

    public PrompterEntity(EntityType<? extends PrompterEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    /** Without a stage, in the lab, it stays where it is. */
    private Arena arena() {
        if (arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ()), ahead = here.add(dirOfYaw(getYRot()).scale(9));
            arena = new Arena() {
                @Override
                public Vec3 middle() {
                    return ahead;
                }

                @Override
                public Vec3 trap(int side) {
                    return here;
                }

                @Override
                public boolean covered(int side) {
                    return false;
                }

                @Override
                public void blow(int side) {}
            };
        }
        return arena;
    }

    /** The trapdoor it is in. For the robot. */
    public int side() {
        return side;
    }

    /** Whether it takes its breath now. For the robot. */
    public boolean breathes() {
        return getEnemyState() == EnemyState.TELEGRAPH && attackKind() == Attack.SHOUT;
    }

    @Override
    protected void startRound(int round) {
        actions = echoes = moved = 0;
        shoutNext = false;
        next(ROUND_PAUSE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING) return;
        echoes = 0;
        shoutNext = false;
        enter(EnemyState.STUNNED);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new AnimationController<>(this, "dive", 0, state -> PlayState.STOP).triggerableAnim("sink", RawAnimation.begin().thenPlayAndHold("sink"))
                .triggerableAnim("rise", RawAnimation.begin().thenPlay("rise")));
    }

    // ---- What it does ---------------------------------------------------------------------------------

    private void next(int in) {
        attackIn = in;
        enter(EnemyState.MOVE);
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
        return List.of("shout", "lines", "stamp");
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                if (target == null) return;
                look(target.position(), 8);
                if (ticks >= attackIn) choose(target);
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
            }
            case ATTACK -> {
                if (ticks == (attackKind() == Attack.SHOUT ? 1 : 2)) {
                    switch (attackKind()) {
                        case SHOUT -> shout();
                        case LINES -> lines();
                        case STAMP -> stamp();
                    }
                }
                if (ticks < (attackKind() == Attack.SHOUT ? 16 : 10) || getEnemyState() != EnemyState.ATTACK) return;
                if (attackKind() == Attack.SHOUT) dive();
                else next(new int[] {30, 24, 20}[round() - 1]);
            }
            case RECOVER -> {
                if (ticks == DIVE) {
                    side = place();
                    Vec3 to = arena().trap(side);
                    teleportTo(to.x, to.y, to.z);
                    look(arena().middle(), 360);
                    triggerAnim("dive", "rise");
                    dust();
                }
                if (ticks >= DIVE * 2 + 4) next(shoutNext ? 4 : 22);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) dive();
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private void look(Vec3 at, float degrees) {
        turnTo(yawOf(at.x - getX(), at.z - getZ()), degrees);
    }

    /** Every third thing it does is a shout. */
    private void choose(Player guest) {
        if (!shoutNext && ++actions % 3 != 0) {
            begin(actions % 3 == 1 ? Attack.LINES : Attack.STAMP, guest.position());
            return;
        }
        // It has learned: with scenery in its face it goes elsewhere first. Not for ever.
        if (round() > 1 && arena().covered(side) && moved < 2) {
            moved++;
            shoutNext = true;
            dive();
            return;
        }
        moved = 0;
        shoutNext = false;
        begin(Attack.SHOUT, arena().middle());
    }

    private void dive() {
        enter(EnemyState.RECOVER);
        triggerAnim("dive", "sink");
        playEnemySound(SoundEvents.WOODEN_TRAPDOOR_OPEN, 1.6f, 0.7f);
        dust();
    }

    private void dust() {
        if (level() instanceof ServerLevel server) server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState()), getX(), getY() + 0.1, getZ(), 30, 1, 0.1, 1, 0.1);
    }

    /** Another trapdoor than this one, and from the second round on one without scenery, if there is any. */
    private int place() {
        List<Integer> free = new ArrayList<>(), others = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            if (i == side) continue;
            others.add(i);
            if (!arena().covered(i)) free.add(i);
        }
        List<Integer> from = round() > 1 && !free.isEmpty() ? free : others;
        return from.get(getRandom().nextInt(from.size()));
    }

    private void begin(Attack attack, Vec3 at) {
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        Vec3 to = at.subtract(position());
        float yaw = yawOf(to.x, to.z);
        faceYaw(yaw);
        lockTelegraph(yaw, attack == Attack.SHOUT ? (float) SHOUT : 14, arena().middle().y);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attack.anim);
        playEnemySound((switch (attack) {
            case SHOUT -> KcSounds.WARN_BLAST;
            case LINES -> KcSounds.WARN_THROW;
            case STAMP -> KcSounds.WARN_SLAM;
        }).value(), 1.5f, 1f);
    }

    /** Into the whole fan, but not through anything. Scenery right in front of it throws it back. */
    private void shout() {
        if (!(level() instanceof ServerLevel server)) return;
        playEnemySound(SoundEvents.RAVAGER_ROAR, 2f, 1.3f);
        playEnemySound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), 2f, 0.6f);
        Vec3 dir = dirOfYaw(aimYaw()), mouth = position().add(dir.scale(1.4)).add(0, 1.8, 0);
        boolean back = arena().covered(side);
        for (int i = 1; i <= (back ? 2 : 6); i++) {
            Vec3 at = mouth.add(dir.scale(i * 2));
            server.sendParticles(ParticleTypes.SONIC_BOOM, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(SHOUT, 3, SHOUT), this::canHit)) {
            Vec3 to = player.position().subtract(position()).multiply(1, 0, 1);
            if (to.length() > SHOUT || Math.abs(Mth.wrapDegrees(yawOf(to.x, to.z) - aimYaw())) > SHOUT_HALF || !hasLineOfSight(player)) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("prompter_shout"), DamageEvent.Kind.AREA, SHOUT_DAMAGE).knockback(to.normalize().scale(1.3).add(0, 0.4, 0)));
        }
        if (!back) {
            echoes = 0;
            return;
        }
        playEnemySound(SoundEvents.BELL_RESONATE, 2f, 1.2f);
        if (round() < 3) {
            forceDown();
            return;
        }
        arena().blow(side);
        if (++echoes >= 2) forceDown();
        else shoutNext = true;
    }

    /** Three pages. */
    private void lines() {
        if (!(level() instanceof ServerLevel server)) return;
        for (int i = -1; i <= 1; i++) {
            Vec3 dir = dirOfYaw(aimYaw() + i * 16);
            EnemyProjectiles.spawn(server, this, new Vec3(getX() + dir.x * 2.2, getY() + 1.2, getZ() + dir.z * 2.2), dir, 14, ProjectileColor.ORANGE, LINES_DAMAGE, KcIds.id("prompter_lines"), 60, false);
        }
        playEnemySound(SoundEvents.BOOK_PAGE_TURN, 2f, 0.8f);
    }

    private void stamp() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 from = position().add(0, 0.2, 0);
        for (Vec3 way : ProjectilePatterns.ring(20, getYRot())) EnemyProjectiles.spawn(server, this, from.add(way.scale(1.6)), way, 8, ProjectileColor.BLUE, STAMP_DAMAGE, KcIds.id("prompter_stamp"), 45, true);
        playEnemySound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 2f, 0.5f);
    }

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack kind = attackKind();
        float progress = telegraphProgress(partialTick), yaw = aimYaw(), length = telegraphLength();
        boolean flash = FloorMarks.flashes(kind.telegraph - clientTelegraphTicks(partialTick));
        Vec3 here = new Vec3(getX(), telegraphFloorY(), getZ());
        return switch (kind) {
            case SHOUT -> List.of(Mark.fan(here, yaw, length, (float) SHOUT_HALF, progress, flash));
            case LINES -> java.util.stream.IntStream.rangeClosed(-1, 1).mapToObj(i -> Mark.line(here, yaw + i * 16, length, 0.3f, progress, flash, 0)).toList();
            case STAMP -> List.of(Mark.ring(here, 1.4f, 3.4f, progress, flash));
        };
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }
}
