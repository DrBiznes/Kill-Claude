package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Dockhand, Load Test's boss (docs/BOSSES.md §9): a crane on a rail that throws crates. A crate pushed onto a lit
 * plate is slid under the press, it can't help reaching for it, and the press comes down.
 */
public class DockhandEntity extends BossEntity {
    public static final double HP_PER_ROUND = 130;
    /** From its feet to the top of the trolley, where the chain starts. */
    public static final double TOP = 3.25;

    private static final int DROP_TELEGRAPH = 20;      // 1.0 s
    private static final int SWING_TELEGRAPH = 18;     // 0.9 s
    private static final int SNATCH_TELEGRAPH = 24;    // 1.2 s
    private static final float DROP_DAMAGE = 4f, SWING_DAMAGE = 5f;
    private static final double DROP_RADIUS = 2.2;
    /** Out to each side of the hoist, and how high above the floor its feet pass in the middle. */
    private static final double SWING = 10, SWING_LOW = 1.1, SWING_WIDTH = 1.8;
    private static final int SWING_TICKS = 16, DROP_TICKS = 10, SNATCH_TICKS = 10, FLIGHT_TICKS = 14;
    private static final int RECOVER_TICKS = 20, STUN_TICKS = 140, ROUND_PAUSE = 50;
    /** In round 3 the lit plate moves on after this long. */
    private static final int PLATE_TICKS = 240;
    private static final double HANG = 6, REACH = 2.3, OVER_CRATE = 1.75, PLATE = 1.5;
    /** Hanging over the crate before the press comes, and from then until it hits. */
    private static final int GRAB_TICKS = 24, PRESS_TICKS = 7;

    enum Attack { DROP, SWING, SNATCH }

    private static final Attack[][] PATTERN = {
            {Attack.DROP, Attack.SWING},
            {Attack.DROP, Attack.SWING, Attack.SWING},
            {Attack.SNATCH, Attack.DROP, Attack.SWING, Attack.SWING}};

    public enum Plate { OFF, LIT, HELD }

    /** The room it fights in, in world coordinates. */
    public interface Arena {
        /** On the floor under the press. */
        Vec3 middle();

        /** Height of the rail, which runs along z over the middle. */
        double railY();

        /** How far along the rail it goes from the middle. */
        double railReach();

        /** Half the width of the floor. */
        double floorReach();

        /** Middles of the plates, in order round the press. */
        List<Vec3> plates();

        void setPlate(int plate, Plate look);

        /** The crates in the room and where they are. */
        Map<String, Vec3> crates();

        /** A crate that is out of play, or null if all of them are about. */
        @Nullable String spare();

        /** Puts a crate out of play. */
        void take(String crate);

        /** Puts it back in play here. @return false if there was no room for it */
        boolean put(String crate, Vec3 at);

        /** Sets its speed, in blocks a second. */
        void push(String crate, Vec3 velocity);

        /** Brings the press down once. */
        void press();
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(DockhandEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_LOADED = SynchedEntityData.defineId(DockhandEntity.class, EntityDataSerializers.BOOLEAN);
    /** Where the telegraph is painted: the start of a swing, or where a crate lands. */
    private static final EntityDataAccessor<Vector3f> DATA_SPOT = SynchedEntityData.defineId(DockhandEntity.class, EntityDataSerializers.VECTOR3);
    /** The rail: x, height, and 1 if there is one. */
    private static final EntityDataAccessor<Vector3f> DATA_RAIL = SynchedEntityData.defineId(DockhandEntity.class, EntityDataSerializers.VECTOR3);

    private @Nullable Arena arena;
    private int attackIn = 40;
    private int actions;
    private int plateTurn;
    private int plateFor;
    private final Set<Integer> lit = new HashSet<>();
    private final Set<Integer> held = new HashSet<>();
    private final Set<UUID> struck = new HashSet<>();
    /** The crate in its claw, the one it wants, and the one it is lured with. */
    private @Nullable String loaded, wanted, bait;
    private int pressAt;

    /** A crate on its way down: from the claw to a mark in {@link #FLIGHT_TICKS}. */
    private @Nullable String flying;
    private Vec3 flightFrom = Vec3.ZERO, flightTo = Vec3.ZERO;
    private int flight;

    public DockhandEntity(EntityType<? extends DockhandEntity> type, Level level) {
        super(type, level);
    }

    public void setArena(Arena arena) {
        this.arena = arena;
        this.entityData.set(DATA_RAIL, new Vector3f((float) arena.middle().x, (float) arena.railY(), 1));
    }

    /** Spawned without a room it has no plates and no crates, so it only swings. */
    private Arena arena() {
        if (this.arena == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            setArena(new Arena() {
                @Override
                public Vec3 middle() {
                    return here;
                }

                @Override
                public double railY() {
                    return here.y + 19;
                }

                @Override
                public double railReach() {
                    return 8;
                }

                @Override
                public double floorReach() {
                    return 14;
                }

                @Override
                public List<Vec3> plates() {
                    return List.of();
                }

                @Override
                public void setPlate(int plate, Plate look) {}

                @Override
                public Map<String, Vec3> crates() {
                    return Map.of();
                }

                @Override
                public @Nullable String spare() {
                    return null;
                }

                @Override
                public void take(String crate) {}

                @Override
                public boolean put(String crate, Vec3 at) {
                    return false;
                }

                @Override
                public void push(String crate, Vec3 velocity) {}

                @Override
                public void press() {}
            });
        }
        return this.arena;
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        this.actions = 0;
        lightPlates(round);
        next(ROUND_PAUSE);
    }

    private void next(int attackIn) {
        this.attackIn = attackIn;
        enter(EnemyState.MOVE);
    }

    /** All four, then two across from each other, then one. */
    private void lightPlates(int round) {
        this.lit.clear();
        this.held.clear();
        this.plateFor = 0;
        int count = arena().plates().size();
        for (int i = 0; i < count; i++) {
            boolean on = switch (round) {
                case 1 -> true;
                case 2 -> i % 2 == this.plateTurn % 2;
                default -> i == this.plateTurn % count;
            };
            if (on) this.lit.add(i);
            arena().setPlate(i, on ? Plate.LIT : Plate.OFF);
        }
    }

    private void darkPlates() {
        this.lit.clear();
        this.held.clear();
        for (int i = 0; i < arena().plates().size(); i++) arena().setPlate(i, Plate.OFF);
    }

    /** The plates someone could still put a crate on, for the robot and for tests. */
    public List<Vec3> litPlates() {
        return this.lit.stream().filter(i -> !this.held.contains(i)).map(i -> arena().plates().get(i)).toList();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && this.flying != null) fly();
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        if (offering(state) && watchPlates()) return;
        switch (state) {
            case IDLE -> {
                if (this.target != null) startRound(round());
            }
            case MOVE -> {
                if (this.target == null) return;
                Vec3 middle = arena().middle();
                double along = Mth.clamp(this.target.getZ() - middle.z, -arena().railReach(), arena().railReach());
                glide(new Vec3(middle.x, middle.y + HANG, middle.z + along), 0.4);
                turnTo(yawOf(this.target.getX() - getX(), this.target.getZ() - getZ()), 7);
                if (ticks >= this.attackIn) begin(this.target);
            }
            case TELEGRAPH -> {
                switch (attackKind()) {
                    case SWING -> glide(swingAt(-1), 1.1);
                    case SNATCH -> {
                        Vec3 at = this.wanted == null ? null : arena().crates().get(this.wanted);
                        if (at == null) {
                            enter(EnemyState.RECOVER);
                            return;
                        }
                        if (ticks < SNATCH_TELEGRAPH - 6) glide(new Vec3(at.x, arena().middle().y + OVER_CRATE, at.z), 0.9);
                    }
                    case DROP -> {}
                }
                if (ticks < telegraphDuration()) return;
                this.struck.clear();
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().name().toLowerCase(Locale.ROOT));
            }
            case ATTACK -> tickAttack(ticks);
            case RECOVER -> {
                if (attackKind() == Attack.SWING) glide(underHoist(), 0.5);
                if (ticks >= RECOVER_TICKS) next(new int[] {30, 18, 10}[round() - 1]);
            }
            case OPEN -> reachForBait(ticks);
            case STUNNED -> {
                rush(arena().middle(), 0.9);
                if (ticks >= STUN_TICKS) startRound(round());
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private boolean offering(EnemyState state) {
        return switch (state) {
            case MOVE, TELEGRAPH, ATTACK, RECOVER -> !this.lit.isEmpty();
            default -> false;
        };
    }

    /** @return true if the last crate it takes is in place */
    private boolean watchPlates() {
        if (round() >= ROUNDS && ++this.plateFor > PLATE_TICKS) {
            this.plateTurn++;
            lightPlates(round());
            playEnemySound(SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, 1.4f, 1.2f);
        }
        Map<String, Vec3> crates = arena().crates();
        for (int plate : this.lit) {
            if (this.held.contains(plate)) continue;
            String crate = on(plate, crates);
            if (crate == null) continue;
            this.held.add(plate);
            arena().setPlate(plate, Plate.HELD);
            playEnemySound(SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON, 1.8f, 0.6f);
            this.bait = crate;
            if (round() == 1 || this.held.size() == this.lit.size()) {
                lure();
                return true;
            }
        }
        return false;
    }

    private @Nullable String on(int plate, Map<String, Vec3> crates) {
        Vec3 at = arena().plates().get(plate);
        for (var crate : crates.entrySet()) {
            Vec3 way = crate.getValue().subtract(at);
            if (!crate.getKey().equals(this.flying) && Math.abs(way.x) <= PLATE && Math.abs(way.z) <= PLATE && way.y < 1.5) return crate.getKey();
        }
        return null;
    }

    private void lure() {
        this.pressAt = 0;
        unload();
        enter(EnemyState.OPEN);
        playEnemySound(SoundEvents.PISTON_EXTEND, 1.6f, 0.6f);
        playEnemySound(SoundEvents.NOTE_BLOCK_BIT.value(), 1.5f, 1.6f);
    }

    /** The plate slides the crate under the press; it rushes there and reaches down until the press hits it. */
    private void reachForBait(int ticks) {
        Vec3 middle = arena().middle();
        Vec3 crate = this.bait == null ? null : arena().crates().get(this.bait);
        if (crate != null) {
            Vec3 way = middle.subtract(crate).multiply(1, 0, 1);
            arena().push(this.bait, way.scale(Math.min(8, 8 / Math.max(way.length(), 0.01))));
        }
        boolean there = rush(middle.add(0, REACH, 0), 0.8);
        turnTo(0, 12);
        if (this.pressAt == 0 && there && ticks >= GRAB_TICKS) {
            this.pressAt = ticks + PRESS_TICKS;
            arena().press();
        }
        if (this.pressAt == 0 || ticks < this.pressAt) return;
        Map<String, Vec3> crates = arena().crates();
        for (int plate : this.held) {
            String spent = on(plate, crates);
            if (spent != null) smash(spent, crates.get(spent));
        }
        if (this.bait != null && crates.containsKey(this.bait)) smash(this.bait, crates.get(this.bait));
        this.bait = null;
        this.plateTurn++;
        darkPlates();
        enter(EnemyState.STUNNED);
        shove(0);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CLOUD, middle.x, middle.y + 0.3, middle.z, 30, 1.4, 0.3, 1.4, 0.05);
        playEnemySound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.8f, 0.7f);
    }

    private void smash(String crate, Vec3 at) {
        arena().take(crate);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SPRUCE_PLANKS.defaultBlockState()), at.x, at.y, at.z, 30, 0.4, 0.4, 0.4, 0.1);
        }
    }

    // ---------------------------------------------------------------- attacks

    private void begin(Player player) {
        Attack[] pattern = PATTERN[round() - 1];
        Attack kind = pattern[this.actions++ % pattern.length];
        this.wanted = null;
        if (kind == Attack.SNATCH && this.loaded == null) this.wanted = nearestToPlate();
        if (kind == Attack.SNATCH && this.wanted == null) kind = Attack.DROP;
        if (kind == Attack.DROP && !load()) kind = Attack.SWING;
        this.entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        Vec3 middle = arena().middle();
        switch (kind) {
            case DROP -> {
                Vec3 mark = markFor(player);
                this.entityData.set(DATA_SPOT, mark.toVector3f());
                lockTelegraph(yawOf(mark.x - getX(), mark.z - getZ()), (float) DROP_RADIUS, middle.y + 0.02);
                faceYaw(aimYaw());
            }
            case SWING -> {
                double reach = Math.max(0, arena().floorReach() - SWING - 1);
                Vec3 hoist = new Vec3(middle.x, middle.y, middle.z + Mth.clamp(getZ() - middle.z, -reach, reach));
                Vec3 way = new Vec3(player.getX() - hoist.x, 0, player.getZ() - hoist.z);
                way = way.lengthSqr() < 0.5 ? dirOfYaw(getYRot()) : way.normalize();
                // The line is the same from either end: it starts at the nearer one.
                if (way.dot(position().subtract(hoist)) > 0.5) way = way.scale(-1);
                this.entityData.set(DATA_SPOT, hoist.subtract(way.scale(SWING)).toVector3f());
                lockTelegraph(yawOf(way.x, way.z), (float) SWING * 2, middle.y + 0.02);
                faceYaw(aimYaw());
            }
            case SNATCH -> lockTelegraph(getYRot(), 0, middle.y);
        }
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + kind.name().toLowerCase(Locale.ROOT));
        playEnemySound(kind == Attack.SWING ? SoundEvents.CHAIN_PLACE : SoundEvents.PISTON_CONTRACT, 1.6f, kind == Attack.SNATCH ? 1.3f : 0.7f);
    }

    /** A crate that is out of play, or else the one furthest from everybody. @return false if there is none to be had */
    private boolean load() {
        if (this.loaded == null) this.loaded = arena().spare();
        if (this.loaded == null) {
            double most = 6;
            for (var crate : arena().crates().entrySet()) {
                Vec3 at = crate.getValue();
                double away = level().players().stream().filter(p -> !p.isSpectator()).mapToDouble(p -> p.position().distanceTo(at)).min().orElse(99);
                if (away <= most || plateNear(at, 2.5) != null) continue;
                most = away;
                this.loaded = crate.getKey();
            }
            if (this.loaded != null) smash(this.loaded, arena().crates().get(this.loaded));
        }
        this.entityData.set(DATA_LOADED, this.loaded != null);
        return this.loaded != null;
    }

    private void unload() {
        this.loaded = null;
        this.entityData.set(DATA_LOADED, false);
    }

    private @Nullable String nearestToPlate() {
        List<Vec3> plates = litPlates();
        return arena().crates().entrySet().stream()
                .min(Comparator.comparingDouble(c -> plates.stream().mapToDouble(p -> p.distanceTo(c.getValue())).min().orElse(99)))
                .map(Map.Entry::getKey).orElse(null);
    }

    private @Nullable Vec3 plateNear(Vec3 at, double within) {
        for (Vec3 plate : arena().plates()) if (Math.hypot(at.x - plate.x, at.z - plate.z) < within) return plate;
        return null;
    }

    /** At the player's feet, but never on a plate: the pushing is theirs to do. */
    private Vec3 markFor(Player player) {
        Vec3 middle = arena().middle();
        double reach = arena().floorReach() - 1.5;
        Vec3 mark = new Vec3(Mth.clamp(player.getX(), middle.x - reach, middle.x + reach), middle.y, Mth.clamp(player.getZ(), middle.z - reach, middle.z + reach));
        Vec3 plate = plateNear(mark, 2.8);
        if (plate == null) return mark;
        Vec3 out = mark.subtract(plate).multiply(1, 0, 1);
        out = out.lengthSqr() < 0.01 ? plate.subtract(middle).multiply(1, 0, 1).normalize() : out.normalize();
        return plate.add(out.scale(2.8));
    }

    private void tickAttack(int ticks) {
        switch (attackKind()) {
            case DROP -> {
                if (ticks == 1) letFly();
                if (ticks >= DROP_TICKS) enter(EnemyState.RECOVER);
            }
            case SWING -> {
                double t = Math.min(1, ticks / (double) SWING_TICKS);
                Vec3 at = swingAt(-Math.cos(t * Math.PI));
                setPos(at.x, at.y, at.z);
                sweep();
                if (ticks == 3) playEnemySound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.8f, 0.5f);
                if (ticks >= SWING_TICKS) enter(EnemyState.RECOVER);
            }
            case SNATCH -> {
                if (ticks == 2 && this.wanted != null) {
                    Vec3 crate = arena().crates().get(this.wanted);
                    if (crate != null && Math.hypot(crate.x - getX(), crate.z - getZ()) < 1.5) {
                        arena().take(this.wanted);
                        this.loaded = this.wanted;
                        this.entityData.set(DATA_LOADED, true);
                        playEnemySound(SoundEvents.PISTON_EXTEND, 1.4f, 1.5f);
                    }
                    this.wanted = null;
                }
                if (ticks >= SNATCH_TICKS) next(6);
            }
        }
    }

    private void letFly() {
        String crate = this.loaded;
        unload();
        Vec3 from = position().add(0, -0.4, 0);
        if (crate == null || this.flying != null || !arena().put(crate, from)) return;
        this.flying = crate;
        this.flightFrom = from;
        this.flightTo = new Vec3(this.entityData.get(DATA_SPOT)).add(0, 0.55, 0);
        this.flight = 0;
        playEnemySound(SoundEvents.CROSSBOW_SHOOT, 1.4f, 0.5f);
    }

    /** Along a low arc, wherever its own weight would have taken it. */
    private void fly() {
        // It has no place of its own until the physics have run once.
        if (this.flight++ == 0) return;
        Vec3 at = arena().crates().get(this.flying);
        if (at != null && this.flight <= FLIGHT_TICKS) {
            // Mostly at the arc's own speed: what we read here is a tick old, so chasing the point would overshoot.
            Vec3 here = onArc(this.flight - 1), next = onArc(this.flight);
            arena().push(this.flying, next.subtract(here).scale(20).add(here.subtract(at).scale(5)));
            return;
        }
        if (at != null) arena().push(this.flying, new Vec3(0, -2, 0));
        this.flying = null;
        if (at == null || !(level() instanceof ServerLevel server)) return;
        Vec3 mark = this.flightTo;
        server.sendParticles(ParticleTypes.CLOUD, mark.x, mark.y - 0.3, mark.z, 16, 0.8, 0.1, 0.8, 0.06);
        server.playSound(null, mark.x, mark.y, mark.z, SoundEvents.WOOD_PLACE, net.minecraft.sounds.SoundSource.HOSTILE, 1.8f, 0.5f);
        for (Player player : level().players()) {
            Vec3 to = player.position().subtract(mark);
            double away = Math.hypot(to.x, to.z);
            if (!isValidTarget(player) || away > DROP_RADIUS || to.y > 1.2 || to.y < -2) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.ATK_DOCKHAND_DROP, DamageEvent.Kind.MELEE, DROP_DAMAGE)
                    .knockback(new Vec3(to.x / Math.max(away, 0.1) * 0.4, 0.3, to.z / Math.max(away, 0.1) * 0.4)));
        }
    }

    private Vec3 onArc(int tick) {
        double t = (tick - 1) / (FLIGHT_TICKS - 1.0);
        return this.flightFrom.lerp(this.flightTo, t).add(0, Math.sin(t * Math.PI) * 1.2, 0);
    }

    /** On its chain, from -1 at the start of the line to 1 at the end. */
    private Vec3 swingAt(double along) {
        Vec3 hoist = hoist();
        double chain = arena().railY() - arena().middle().y - SWING_LOW;
        double angle = along * Math.asin(Math.min(0.95, SWING / chain));
        Vec3 dir = dirOfYaw(aimYaw());
        return new Vec3(hoist.x + dir.x * Math.sin(angle) * chain, arena().railY() - Math.cos(angle) * chain, hoist.z + dir.z * Math.sin(angle) * chain);
    }

    private Vec3 underHoist() {
        Vec3 hoist = hoist();
        return new Vec3(hoist.x, arena().middle().y + HANG, hoist.z);
    }

    private void sweep() {
        AABB claw = getBoundingBox().inflate(SWING_WIDTH - getBbWidth() / 2, 0, SWING_WIDTH - getBbWidth() / 2).expandTowards(0, -1.1, 0);
        Vec3 dir = dirOfYaw(aimYaw());
        for (Player player : level().getEntitiesOfClass(Player.class, claw)) {
            if (!isValidTarget(player) || !this.struck.add(player.getUUID())) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.ATK_DOCKHAND_SWING, DamageEvent.Kind.MELEE, SWING_DAMAGE).knockback(new Vec3(dir.x * 0.9, 0.4, dir.z * 0.9)));
        }
    }

    // ---------------------------------------------------------------- hit while it is shut

    /** A hit on the claw while it reaches for a crate makes it let go. */
    @Override
    protected boolean knockedOpen(DamageSource source) {
        if (!(source.getEntity() instanceof Player) || !isSnatching()) return false;
        this.wanted = null;
        enter(EnemyState.RECOVER);
        playEnemySound(SoundEvents.CHAIN_BREAK, 1.5f, 1.4f);
        return true;
    }

    public boolean isSnatching() {
        return attackKind() == Attack.SNATCH && this.wanted != null && (getEnemyState() == EnemyState.TELEGRAPH || getEnemyState() == EnemyState.ATTACK);
    }

    @Override
    public void forceDown() {
        if (!offering(getEnemyState())) return;
        this.bait = null;
        lure();
    }

    // ---------------------------------------------------------------- for the renderer

    /** Where its chain hangs from, or null if it isn't on one just now. Works on both sides. */
    public @Nullable Vec3 chainFrom(float partialTick) {
        Vector3f rail = this.entityData.get(DATA_RAIL);
        EnemyState state = getEnemyState();
        if (rail.z < 0.5f || state == EnemyState.STUNNED || state == EnemyState.BREAKING) return null;
        boolean swinging = attackKind() == Attack.SWING && (state == EnemyState.TELEGRAPH || state == EnemyState.ATTACK || state == EnemyState.RECOVER);
        return new Vec3(rail.x, rail.y, swinging ? hoist().z : Mth.lerp(partialTick, this.zo, getZ()));
    }

    private Vec3 hoist() {
        return new Vec3(this.entityData.get(DATA_SPOT)).add(dirOfYaw(aimYaw()).scale(SWING));
    }

    public boolean hasCrate() {
        return this.entityData.get(DATA_LOADED);
    }

    /** The chain is part of it. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(4, 0, 4).expandTowards(0, 14, 0);
    }

    // ---------------------------------------------------------------- synced, animated

    /** For the robot's pictures. */
    public String attackShown() {
        return attackKind().name().toLowerCase(Locale.ROOT);
    }

    private Attack attackKind() {
        return Attack.values()[this.entityData.get(DATA_ATTACK)];
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
        builder.define(DATA_LOADED, false);
        builder.define(DATA_SPOT, new Vector3f());
        builder.define(DATA_RAIL, new Vector3f());
    }

    @Override
    protected String attackName() {
        return "drop";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("drop", "swing", "snatch");
    }

    @Override
    public int telegraphDuration() {
        return switch (attackKind()) {
            case DROP -> DROP_TELEGRAPH;
            case SWING -> SWING_TELEGRAPH;
            case SNATCH -> SNATCH_TELEGRAPH;
        };
    }

    @Override
    public TelegraphShape telegraphShape() {
        return switch (attackKind()) {
            case DROP -> TelegraphShape.FAN;
            case SWING -> TelegraphShape.LINE;
            case SNATCH -> TelegraphShape.NONE;
        };
    }

    /** All the way round for a crate: a disc. */
    @Override
    public float telegraphHalfWidth() {
        return attackKind() == Attack.DROP ? 180 : (float) SWING_WIDTH;
    }

    @Override
    public Vec3 telegraphOrigin(float partialTick) {
        return new Vec3(this.entityData.get(DATA_SPOT));
    }
}
