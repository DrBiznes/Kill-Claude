package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.physics.page.Turning;
import com.killclaude.sound.KcSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Stapler, boss of The Page Turner (docs/layers/fine_print/PAGE_TURNER.md §3). It fights on an open book with one leaf that turns.
 *
 * <p>Its bite drives a staple through whatever it lands on. In the leaf it is stuck for 3 s. Turn the page then, and it goes over with it
 * and lies on its back for 6 s. If it isn't stuck, the page throws it like anybody else and it lands on its feet.
 *
 * <ul>
 *   <li>Round 1: it hunts whoever is nearest.</li>
 *   <li>Round 2: its staples stay in the paper as low posts, and change sides with the page.</li>
 *   <li>Round 3: it turns the page itself.</li>
 * </ul>
 */
public class StaplerEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 150;

    private static final int STUN_TICKS = 120, STUCK_TICKS = 60, ROUND_PAUSE = 50;
    private static final float BITE_DAMAGE = 5, STRIP_DAMAGE = 2.4f, CLACK_DAMAGE = 2.4f;
    private static final float BITE_RADIUS = 2.4f, STRIP_REACH = 16, CLACK_REACH = 8;
    /** How fast its leap goes, and how far it can go in one. */
    private static final int LEAP_TICKS = 6;
    private static final double LEAP = 14;
    /** Degrees between two of the five staples of a strip. */
    private static final float SPREAD = 17;

    enum Attack {
        BITE("bite", 20),
        STRIP("strip", 16),
        CLACK("clack", 20),
        TAB("tab", 40);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What it needs of its book. World coordinates. */
    public interface Arena {
        /** Whether this is on the leaf, so that a staple goes through it. */
        boolean onLeaf(Vec3 at);

        /** The height of the paper here. */
        double floor(Vec3 at);

        /** The nearest place to this one it can stand. */
        Vec3 inside(Vec3 at);

        /** Its own turn of the page. */
        void turn();

        /** Leaves a staple in the paper. */
        void staple(Vec3 at);

        /** Takes all of them out. */
        void clear();
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(StaplerEntity.class, EntityDataSerializers.BYTE);

    private @Nullable Arena arena;
    private int attackIn = 40, restFor, actions;
    private Vec3 from = Vec3.ZERO, spot = Vec3.ZERO;
    /** In the air over a turning page: from where, to where, and for how long already. -1 is not at all. */
    private Vec3 thrownFrom = Vec3.ZERO, thrownTo = Vec3.ZERO;
    private int flown = -1;
    private boolean overWithIt;

    public StaplerEntity(EntityType<? extends StaplerEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
    }

    /** Outside its book the floor is all one leaf that nobody can turn, and it falls over by itself. */
    private Arena arena() {
        if (arena == null) {
            double floor = floorBelow();
            arena = new Arena() {
                @Override
                public boolean onLeaf(Vec3 at) {
                    return true;
                }

                @Override
                public double floor(Vec3 at) {
                    return floor;
                }

                @Override
                public Vec3 inside(Vec3 at) {
                    return new Vec3(at.x, floor, at.z);
                }

                @Override
                public void turn() {}

                @Override
                public void staple(Vec3 at) {}

                @Override
                public void clear() {}
            };
            alone = true;
        }
        return arena;
    }

    private boolean alone;

    /** Its teeth are in the leaf: the moment to turn the page. */
    public boolean stuck() {
        return getEnemyState() == EnemyState.OPEN;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
    }

    @Override
    protected void startRound(int round) {
        actions = 0;
        arena().clear();
        next(ROUND_PAUSE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING) return;
        open();
    }

    private void open() {
        playEnemySound(SoundEvents.ANVIL_LAND, 1.4f, 0.8f);
        playEnemySound(SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 1.2f, 0.7f);
        enter(EnemyState.STUNNED);
    }

    private void next(int in) {
        attackIn = in;
        enter(EnemyState.MOVE);
    }

    private void rest(int ticks) {
        restFor = ticks;
        enter(EnemyState.RECOVER);
    }

    /** The page throws everybody on it. Called as it does. {@code landing} is where the leaf would put it. */
    public void thrown(Vec3 landing, boolean onLeaf) {
        if (getEnemyState() == EnemyState.BREAKING || isFreed()) return;
        thrownFrom = position();
        thrownTo = arena().inside(landing);
        flown = 0;
        overWithIt = onLeaf && stuck();
        if (isDown()) return;
        enter(EnemyState.YANKED);
        playEnemySound(overWithIt ? SoundEvents.ITEM_BREAK : SoundEvents.GOAT_LONG_JUMP, 1.4f, 0.7f);
    }

    /** One tick of that flight, by the same curve players fly on. */
    private void fly() {
        flown++;
        double share = Turning.across(flown), base = thrownFrom.y + (thrownTo.y - thrownFrom.y) * share;
        setPos(thrownFrom.x + (thrownTo.x - thrownFrom.x) * share, base + Turning.height(flown), thrownFrom.z + (thrownTo.z - thrownFrom.z) * share);
        if (flown < Turning.TICKS) return;
        flown = -1;
        Vec3 down = arena().inside(position());
        setPos(down.x, arena().floor(down), down.z);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.POOF, getX(), getY(), getZ(), 24, 1.4, 0.1, 1.4, 0.05);
        if (isDown()) return;
        if (overWithIt) {
            open();
        } else {
            // On its feet, and pleased with itself.
            playEnemySound(SoundEvents.WOODEN_TRAPDOOR_CLOSE, 1.4f, 1.3f);
            rest(16);
        }
    }

    private Attack attackKind() {
        int i = entityData.get(DATA_ATTACK) & 0xFF;
        Attack[] all = Attack.values();
        return i < all.length ? all[i] : Attack.BITE;
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        if (flown >= 0) {
            fly();
            return;
        }
        switch (state) {
            case IDLE -> {
                settle();
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                settle();
                if (target == null) return;
                Vec3 to = target.position().subtract(position()).multiply(1, 0, 1);
                turnTo(yawOf(to.x, to.z), 8);
                // It scuttles, and keeps the distance it leaps best from.
                if (to.length() > 6.5) walk(to.normalize().scale(0.15 + 0.02 * round()));
                if (ticks >= attackIn) begin(choose(target), target);
            }
            case TELEGRAPH -> {
                settle();
                if (ticks < telegraphDuration()) return;
                from = position();
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
            }
            case ATTACK -> attack(ticks);
            case OPEN -> {
                settle();
                if (ticks % 12 == 0) playEnemySound(SoundEvents.CHAIN_PLACE, 1f, 0.8f + ticks * 0.005f);
                if (ticks < STUCK_TICKS) return;
                if (alone) open();
                else {
                    playEnemySound(SoundEvents.ITEM_PICKUP, 1.4f, 0.5f);
                    rest(16);
                }
            }
            case YANKED -> rest(10);
            case RECOVER -> {
                settle();
                if (ticks >= restFor) next(new int[] {34, 28, 22}[round() - 1]);
            }
            case STUNNED -> {
                settle();
                if (ticks >= STUN_TICKS) next(30);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** On the paper, whichever page is under it now. */
    private void settle() {
        double floor = arena().floor(position());
        if (Math.abs(floor - getY()) > 0.01) setPos(getX(), getY() + Math.max(-0.4, Math.min(0.4, floor - getY())), getZ());
    }

    private void walk(Vec3 step) {
        Vec3 to = arena().inside(position().add(step));
        setPos(to.x, getY(), to.z);
        if (tickCount % 8 == 0) playEnemySound(SoundEvents.CHAIN_STEP, 0.8f, 0.7f);
    }

    private Attack choose(Player player) {
        actions++;
        if (round() == ROUNDS && actions % 4 == 0) return Attack.TAB;
        // Every other time it bites, since that is what opens it.
        if (actions % 2 == 1) return Attack.BITE;
        return distanceTo(player) < 6 ? Attack.CLACK : Attack.STRIP;
    }

    private void begin(Attack attack, Player player) {
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        Vec3 to = player.position().subtract(position()).multiply(1, 0, 1);
        faceYaw(yawOf(to.x, to.z));
        Vec3 land = arena().inside(position().add(to.length() > LEAP ? to.normalize().scale(LEAP) : to));
        spot = new Vec3(land.x, arena().floor(land), land.z);
        // For the bite this is how far off its disc lies.
        float length = switch (attack) {
            case BITE -> (float) Math.hypot(spot.x - getX(), spot.z - getZ());
            case STRIP -> STRIP_REACH;
            case CLACK, TAB -> CLACK_REACH;
        };
        lockTelegraph(getYRot(), length, attack == Attack.BITE ? spot.y : arena().floor(position()));
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attack.anim);
        playEnemySound((switch (attack) {
            case BITE -> KcSounds.WARN_SLAM;
            case STRIP -> KcSounds.WARN_LINE;
            case CLACK, TAB -> KcSounds.WARN_THROW;
        }).value(), 1.5f, 1f);
    }

    private void attack(int ticks) {
        switch (attackKind()) {
            case BITE -> {
                double share = Math.min(1, ticks / (double) LEAP_TICKS);
                Vec3 at = from.lerp(spot, share);
                setPos(at.x, at.y + 2.2 * Math.sin(Math.PI * share), at.z);
                if (ticks == LEAP_TICKS) doBite();
                if (ticks < LEAP_TICKS + 4) return;
                if (arena().onLeaf(position())) {
                    enter(EnemyState.OPEN);
                    playEnemySound(SoundEvents.CHAIN_PLACE, 1.6f, 0.5f);
                } else {
                    rest(18);
                }
            }
            case STRIP -> {
                if (ticks == 2) doStrip();
                if (ticks >= 12) rest(18);
            }
            case CLACK -> {
                if (ticks == 2 || ticks == 8) doClack();
                if (ticks >= 14) rest(20);
            }
            case TAB -> {
                if (ticks == 1) {
                    playEnemySound(SoundEvents.WOODEN_BUTTON_CLICK_ON, 2f, 0.6f);
                    arena().turn();
                }
                if (ticks >= 30) rest(10);
            }
        }
    }

    private void doBite() {
        playEnemySound(SoundEvents.EVOKER_FANGS_ATTACK, 1.6f, 0.8f);
        playEnemySound(SoundEvents.ANVIL_PLACE, 0.8f, 1.6f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.2, getZ(), 30, 1.2, 0.1, 1.2, 0.3);
        for (Player player : level().players()) {
            if (!canHit(player)) continue;
            Vec3 off = player.position().subtract(spot);
            if (off.horizontalDistance() > BITE_RADIUS || Math.abs(off.y) > 2) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("stapler_bite"), DamageEvent.Kind.MELEE, BITE_DAMAGE).knockback(away(off).scale(0.7).add(0, 0.35, 0)));
        }
        shove(0.3);
        if (round() >= 2) arena().staple(spot);
    }

    private static Vec3 away(Vec3 off) {
        Vec3 flat = off.multiply(1, 0, 1);
        return flat.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : flat.normalize();
    }

    /** Five staples in a fan. There is room between them. */
    private void doStrip() {
        playEnemySound(SoundEvents.CROSSBOW_SHOOT, 1.6f, 0.7f);
        playEnemySound(SoundEvents.CHAIN_BREAK, 1.6f, 1.2f);
        List<Player> hit = new ArrayList<>();
        for (int i = -2; i <= 2; i++) {
            Vec3 way = dirOfYaw(aimYaw() + i * SPREAD);
            for (Player player : level().players()) {
                if (!canHit(player) || hit.contains(player)) continue;
                Vec3 rel = player.position().subtract(position());
                double ahead = rel.x * way.x + rel.z * way.z, aside = Math.abs(rel.x * way.z - rel.z * way.x);
                if (ahead < 0 || ahead > STRIP_REACH || aside > 0.7 || Math.abs(rel.y) > 1.6) continue;
                hit.add(player);
                Combat.api().damage(DamageEvent.of(this, player, KcIds.id("stapler_strip"), DamageEvent.Kind.RANGED, STRIP_DAMAGE).knockback(way.scale(0.4).add(0, 0.2, 0)));
            }
            if (level() instanceof ServerLevel server) {
                for (double far = 2; far <= STRIP_REACH; far += 1) server.sendParticles(ParticleTypes.CRIT, getX() + way.x * far, getY() + 0.5, getZ() + way.z * far, 1, 0.05, 0.05, 0.05, 0);
            }
            if (round() >= 2 && i % 2 == 0) arena().staple(position().add(way.scale(8 + Math.abs(i))));
        }
    }

    /** It slams shut, and whoever is on the paper feels it. In the air nobody does. */
    private void doClack() {
        playEnemySound(SoundEvents.IRON_TRAPDOOR_CLOSE, 2f, 0.6f);
        playEnemySound(SoundEvents.MACE_SMASH_GROUND, 1f, 1.4f);
        for (Player player : level().players()) {
            if (!canHit(player) || !player.onGround()) continue;
            Vec3 off = player.position().subtract(position());
            if (off.horizontalDistance() > CLACK_REACH || Math.abs(off.y) > 1.6) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("stapler_clack"), DamageEvent.Kind.AREA, CLACK_DAMAGE).noCrit().knockback(away(off).scale(0.4).add(0, 0.25, 0)));
        }
        if (level() instanceof ServerLevel server) {
            for (int i = 0; i < 32; i++) {
                Vec3 at = position().add(dirOfYaw(i * 11.25f).scale(CLACK_REACH - 0.5));
                server.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.2, at.z, 1, 0, 0, 0, 0.02);
            }
        }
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
        return List.of("bite", "strip", "clack", "tab");
    }

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack kind = attackKind();
        float ticks = clientTelegraphTicks(partialTick), progress = telegraphProgress(partialTick);
        boolean flash = FloorMarks.flashes(kind.telegraph - ticks);
        Vec3 here = new Vec3(getX(), telegraphFloorY(), getZ());
        return switch (kind) {
            case BITE -> List.of(Mark.disc(here.add(dirOfYaw(aimYaw()).scale(telegraphLength())), BITE_RADIUS, progress, flash, 0f));
            case STRIP -> {
                List<Mark> out = new ArrayList<>();
                for (int i = -2; i <= 2; i++) out.add(Mark.line(here, aimYaw() + i * SPREAD, STRIP_REACH, 0.6f, progress, flash, 0f));
                yield out;
            }
            case CLACK -> List.of(Mark.disc(here, CLACK_REACH, progress, flash, 0f));
            // The page itself shows where everybody lands.
            case TAB -> List.of();
        };
    }
}
