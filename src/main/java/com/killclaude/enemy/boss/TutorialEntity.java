package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.ProjectileColor;
import com.killclaude.combat.keg.KegEntity;
import com.killclaude.combat.keg.KegTarget;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyProjectileEntity;
import com.killclaude.enemy.EnemyProjectiles;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.ProjectilePatterns;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Tutorial, layer 1's finale (docs/BOSSES.md §15). In rounds 1 and 2 a boss the party freed comes to help and players bring it
 * down with them; round 3 is theirs alone, double jump and hit. It tells players how to dodge, then lies about it, then says nothing.
 */
public class TutorialEntity extends FinalBossEntity implements KegTarget {
    public static final double HP_PER_ROUND = 160;

    enum Attack { STAMP, POINTER, QUESTIONS, CHARGE, ORDER, KEYS, SPIN }

    /** What counts when the bell of an order rings. The first four are also what its screen can say. */
    public enum Order {
        JUMP, STILL, BEHIND, FRONT, GROUND, MOVE;

        /** What to do if this is a lie. */
        Order not() {
            return switch (this) {
                case JUMP -> GROUND;
                case STILL -> MOVE;
                case BEHIND -> FRONT;
                case FRONT -> BEHIND;
                case GROUND -> JUMP;
                case MOVE -> STILL;
            };
        }
    }

    /** The floor it fights on, in world coordinates. */
    public interface Arena {
        /** Middle of the floor, at foot height. */
        Vec3 centre();

        /** How far from the middle its own middle may go. */
        double radius();

        /** Middles of the four piers, at foot height: three across and five high. */
        List<Vec3> piers();

        /** Puts what a friend needs on the floor, or takes it away: rails, or a plate at {@code at}. */
        void show(Friend friend, Vec3 at, boolean there);

        /** To everybody. */
        void say(Component line);

        /** Where the Keeper goes once they are out, or null to stay. */
        @Nullable Vec3 keeperGoes();
    }

    private static final int STAMP_TELEGRAPH = 18, POINTER_TELEGRAPH = 16, QUESTIONS_TELEGRAPH = 18, CHARGE_TELEGRAPH = 22;
    private static final float STAMP_DAMAGE = 5f, POINTER_DAMAGE = 5f, QUESTION_DAMAGE = 3f, CHARGE_DAMAGE = 5f;
    private static final double STAMP_REACH = 5.5, POINTER_REACH = 18, POINTER_HALF = 1, CHARGE_HALF = 1.7, CHARGE_SPEED = 0.8;
    private static final int ATTACK_TICKS = 12, RECOVER_TICKS = 16, SKID_TICKS = 24, STUN_TICKS = 140, TOPPLE_TICKS = 12, ROUND_PAUSE = 50;
    private static final int[] REST = {32, 26, 20};
    private static final double[] WALK = {0.15, 0.18, 0.21};
    /** Centre to centre, when it stands against a pier, and how far off one it can pass and still hit it. */
    private static final double PIER_STOP = 3.3, PIER_CATCH = 2.3;
    /** Above the floor: the top of its head. */
    private static final double HEAD = 5.2;
    /** Feet this high and off the ground: a single jump doesn't get there. */
    private static final double AIRBORNE = 1.5;
    /** What was fired or thrown up there still counts when it lands this much later. */
    private static final int AIRBORNE_GRACE = 12;
    private static final double GUST = 1.2;
    /** Speed for each block of the way: air drag leaves about ten times this before the way down, so 0.1 would be all of it. */
    private static final double GUST_CARRY = 0.065;
    private static final int ORDER_TELEGRAPH = 66, BELL = 22, ORDER_JUDGED = 7, KEYS_TELEGRAPH = 14, SPIN_TELEGRAPH = 20, SPIN_ATTACK = 110;
    private static final float ORDER_DAMAGE = 5f;
    /** Between the last bell and the verdict, somebody who walks gets further than this. */
    private static final double MOVED = 0.45;
    private static final int KEY_EVERY = 9, MAX_KEYS = 6;
    /** Its spin: degrees a tick, ticks between volleys, and where they go, in degrees from its front. The rest is the gap. */
    private static final int SPIN_SPEED = 4, SPRAY_EVERY = 8, MARK_EVERY = 45;
    private static final int[] SPRAY = {0, 50, -50, 100, -100};
    /** Its own mark back in its face: this long it stands there, seeing stars. */
    private static final int DIZZY_TICKS = 60;
    private static final int HELLO = 110;
    /** The lights on its head. */
    public static final int LAMPS = 3;

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(TutorialEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_LAMPS_OUT = SynchedEntityData.defineId(TutorialEntity.class, EntityDataSerializers.BYTE);

    /** What its screen says: 0 nothing, an {@link Order} and one, or -1 for a screen that stays blank. */
    private static final EntityDataAccessor<Byte> DATA_SAYS = SynchedEntityData.defineId(TutorialEntity.class, EntityDataSerializers.BYTE);

    private static final EntityDataAccessor<Boolean> DATA_DIZZY = SynchedEntityData.defineId(TutorialEntity.class, EntityDataSerializers.BOOLEAN);

    private static final RawAnimation ANIM_DIZZY = RawAnimation.begin().thenLoop("dizzy");

    private @Nullable Arena arena;
    /** For rounds 1 and 2. */
    private List<Friend> friends = List.of(Friend.STATIONMASTER, Friend.HIGH_STRIKER);
    private @Nullable FriendEntity friend;
    /** The other one, who only comes to cheer. */
    private @Nullable FriendEntity guest;
    /** Whose things are on the floor, and where. */
    private @Nullable Friend shown;
    private Vec3 shownAt = Vec3.ZERO;
    private int attackIn = ROUND_PAUSE;
    private int explainAt;
    private final Set<UUID> struck = new HashSet<>();
    private int spin = 1;
    /** Attacks chosen this round. Two of three are ones that only it has. */
    private int turns;
    private int shows;
    private Order order = Order.JUMP;
    private Order lastOrder = Order.STILL;
    private int dizzy;
    /** Where everybody was when the bell rang, and who was off the ground since. */
    private final Map<UUID, Vec3> atBell = new HashMap<>();
    private final Set<UUID> leapt = new HashSet<>();
    private final List<KeyCapEntity> keys = new ArrayList<>();
    private int lampAt;
    private final Map<UUID, Double> peaks = new HashMap<>(), heights = new HashMap<>();
    /** When each player was last too high for a single jump. */
    private final Map<UUID, Integer> airborneAt = new HashMap<>();

    public TutorialEntity(EntityType<? extends TutorialEntity> type, Level level) {
        super(type, level);
    }

    /** @param freed bosses the party freed, in that order. Of one, it has to do with that one twice */
    public void setArena(Arena arena, List<Friend> freed) {
        clearFloor();
        this.arena = arena;
        if (!freed.isEmpty()) this.friends = List.of(freed.getFirst(), freed.get(Math.min(1, freed.size() - 1)));
    }

    Arena arena() {
        if (this.arena == null) setArena(new Bare(new Vec3(getX(), floorBelow(), getZ())), List.of());
        return this.arena;
    }

    /** Spawned without a room. The edge stops it as a pier would. */
    private record Bare(Vec3 centre) implements Arena {
        @Override
        public double radius() {
            return 12;
        }

        @Override
        public List<Vec3> piers() {
            return List.of();
        }

        @Override
        public void show(Friend friend, Vec3 at, boolean there) {}

        @Override
        public void say(Component line) {}

        @Override
        public @Nullable Vec3 keeperGoes() {
            return null;
        }
    }

    // ---------------------------------------------------------------- its friends, who are ours

    /** Who helps in this round. Null in round 3. */
    public @Nullable Friend helper() {
        return round() >= ROUNDS ? null : this.friends.get(round() - 1);
    }

    /**
     * Who helps right now. Nobody while a light on its head still burns: in every round those go first, and only then does it turn
     * to what the branches taught (james, playtest of 2026-12-28).
     */
    public @Nullable Friend helping() {
        return lampsOut() < LAMPS ? null : helper();
    }

    /** The helper itself, once it is there. */
    public @Nullable FriendEntity friend() {
        return this.friend;
    }

    /** Works on both sides. */
    public int lampsOut() {
        return this.entityData.get(DATA_LAMPS_OUT);
    }

    @Override
    public String hint() {
        Friend helper = helping();
        return helper != null ? "friend." + helper.key() : round() >= ROUNDS ? "lamps" : "lamps_first";
    }

    /** Has the right one beside it, and its things on the floor, whichever way the fight got where it is. */
    private void tickFriends() {
        Friend want = switch (getEnemyState()) {
            case SPAWNING, IDLE, BREAKING, FREED, DYING -> null;
            default -> helping();
        };
        if (this.friend != null && (this.friend.isRemoved() || this.friend.who() != want)) {
            if (isFreed()) return;
            this.friend.leave();
            this.friend = null;
        }
        if (want == null) {
            clearFloor();
            return;
        }
        if (this.friend == null) this.friend = call(want, 0, false);
        if (this.friend == null) return;
        Vec3 at = this.friend.spot();
        if (this.shown == want && (want != Friend.HIGH_STRIKER || at.equals(this.shownAt))) return;
        clearFloor();
        if (want != Friend.HIGH_STRIKER && want != Friend.STATIONMASTER) return;
        arena().show(want, at, true);
        this.shown = want;
        this.shownAt = at;
    }

    private void clearFloor() {
        if (this.shown != null && this.arena != null) this.arena.show(this.shown, this.shownAt, false);
        this.shown = null;
    }

    private @Nullable FriendEntity call(Friend who, int number, boolean cheers) {
        if (!(level() instanceof ServerLevel server)) return null;
        FriendEntity called = EnemyEntities.TUTORIAL_FRIEND.get().create(server);
        if (called == null) return null;
        called.come(this, who, number, cheers);
        getTags().forEach(called::addTag);
        server.addFreshEntity(called);
        return called;
    }

    /** Something can knock it over just now: it is on its feet. */
    boolean canFall() {
        return switch (getEnemyState()) {
            case MOVE, TELEGRAPH, ATTACK, RECOVER -> true;
            default -> false;
        };
    }

    /** A friend did it. */
    void knockedDown() {
        if (canFall()) topple();
    }

    /** Only while the Party Popper helps: any other keg does nothing to it. */
    @Override
    public boolean drawsKegs() {
        return canFall() && helping() == Friend.PARTY_POPPER;
    }

    @Override
    public void onKeg(Vec3 at, @Nullable ServerPlayer by) {
        if (!drawsKegs()) return;
        if (this.friend != null) this.friend.thrown();
        topple();
    }

    /** What it walks round and runs into: the piers, and a friend who stands on the floor. */
    private List<Vec3> obstacles() {
        if (this.friend == null || !this.friend.blocks()) return arena().piers();
        List<Vec3> all = new ArrayList<>(arena().piers());
        all.add(this.friend.position());
        return all;
    }

    /** The High Striker's plate throws players up, most of the way to its bell. @return true if somebody rang that */
    private boolean watchHead() {
        double floor = arena().centre().y;
        Vec3 plate = this.friend != null && this.friend.isReady() ? this.friend.spot() : null;
        if (plate != null && tickCount % 3 == 0 && level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CLOUD, plate.x + (this.random.nextDouble() - 0.5) * 1.6, plate.y + 0.2, plate.z + (this.random.nextDouble() - 0.5) * 1.6, 0, 0, 1, 0, 0.5);
        }
        for (Player player : level().players()) {
            if (!isValidTarget(player) || distanceToSqr(player) > 50 * 50) continue;
            UUID id = player.getUUID();
            double y = player.getY(), before = this.heights.getOrDefault(id, y), peak = Math.max(y, this.peaks.getOrDefault(id, y));
            this.heights.put(id, y);
            this.peaks.put(id, player.onGround() ? y : peak);
            if (plate != null && Math.hypot(player.getX() - plate.x, player.getZ() - plate.z) <= GUST && y <= floor + 1 && y >= floor - 1) {
                // Most of the way to it, wherever it stands. The rest is steering.
                Vec3 way = position().subtract(player.position()).multiply(1, 0, 1);
                player.setDeltaMovement(way.scale(Math.min(1, 12 / Math.max(way.length(), 0.01)) * GUST_CARRY).add(0, 1.25, 0));
                player.hurtMarked = true;
                player.resetFallDistance();
                level().playSound(null, player.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1f, 0.8f);
            }
            boolean over = Math.hypot(player.getX() - getX(), player.getZ() - getZ()) <= 2.4;
            if (over && y > floor + HEAD - 1) player.resetFallDistance();
            if (!over || y >= before - 0.05 || peak < floor + HEAD + 0.6 || y > floor + HEAD + 0.6 || before < floor + HEAD - 0.6) continue;
            this.peaks.put(id, y);
            Vec3 out = dirOfYaw(getYRot());
            player.setDeltaMovement(out.x * 0.4, 0.6, out.z * 0.4);
            player.hurtMarked = true;
            playEnemySound(SoundEvents.BELL_BLOCK, 2.5f, 1f);
            playEnemySound(SoundEvents.BELL_RESONATE, 1.6f, 1.2f);
            if (this.friend != null) this.friend.thrown();
            topple();
            return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        this.turns = 0;
        this.shows = 0;
        this.entityData.set(DATA_LAMPS_OUT, (byte) 0);
        this.explainAt = tickCount + 30;
        next(ROUND_PAUSE);
    }

    private void next(int attackIn) {
        this.attackIn = attackIn;
        enter(EnemyState.MOVE);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive()) return;
        arena();
        tickFriends();
        this.entityData.set(DATA_DIZZY, this.dizzy > 0);
        trample();
        for (Player player : level().players()) if (isAirborne(player, AIRBORNE)) this.airborneAt.put(player.getUUID(), tickCount);
        if (this.explainAt > 0 && tickCount >= this.explainAt) {
            this.explainAt = 0;
            if (!isFreed()) arena().say(Component.translatable("killclaude.boss.tutorial." + hint()));
        }
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        if (canFall() && helping() == Friend.HIGH_STRIKER && watchHead()) return;
        switch (state) {
            case IDLE -> {
                if (this.target != null) startRound(round());
            }
            case MOVE -> {
                if (this.target == null) return;
                walk(this.target);
                if (ticks >= this.attackIn) choose(this.target);
            }
            case TELEGRAPH -> {
                if ((attackKind() == Attack.QUESTIONS || attackKind() == Attack.SPIN) && ticks % 3 == 0) flicker();
                if (attackKind() == Attack.ORDER && ticks % BELL == 1) playEnemySound(SoundEvents.NOTE_BLOCK_BELL.value(), 2.5f, 0.8f + ticks / BELL * 0.2f);
                if (attackKind() == Attack.CHARGE && ticks % 6 == 1) playEnemySound(SoundEvents.RAVAGER_STEP, 1f, 0.8f + ticks * 0.02f);
                if (ticks < telegraphDuration()) return;
                this.struck.clear();
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackShown());
            }
            case ATTACK -> tickAttack(ticks);
            case RECOVER -> {
                if (this.dizzy > 0) {
                    stars();
                    return;
                }
                if (ticks >= (attackKind() == Attack.CHARGE ? SKID_TICKS : RECOVER_TICKS)) next(REST[round() - 1]);
            }
            case YANKED -> {
                if (ticks >= TOPPLE_TICKS) crash();
            }
            case STUNNED -> {
                if (ticks < STUN_TICKS) return;
                // Alone with it, they are all there is, so they come back on. With a friend they stay out for the round.
                if (round() >= ROUNDS) this.entityData.set(DATA_LAMPS_OUT, (byte) 0);
                next(REST[round() - 1]);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    /** At you and round the piers; below the pier you are on it waits. */
    private void walk(Player player) {
        Vec3 to = player.position().subtract(position()).multiply(1, 0, 1);
        double left = to.length();
        if (left < 0.01) return;
        turnTo(yawOf(to.x, to.z), 8);
        boolean above = player.getY() > arena().centre().y + 3;
        // Somebody in the air over the floor: it stops and looks up, so they can aim at it.
        if (left < 3.2 || above && !player.onGround()) return;
        if (above && left < PIER_STOP + 1.5) return;
        step(Posts.skirt(position(), to.scale(1 / left), obstacles(), PIER_STOP).scale(Math.min(WALK[round() - 1], left - 3)));
    }

    /** One step on the floor, kept inside the room. */
    private void step(Vec3 by) {
        Vec3 centre = arena().centre(), at = position().add(by).subtract(centre);
        double keep = Math.min(1, arena().radius() / Math.max(Math.hypot(at.x, at.z), 0.01));
        setPos(centre.x + at.x * keep, centre.y, centre.z + at.z * keep);
    }

    private void choose(Player player) {
        // While its lights burn there is always a Space on the floor to get up to them from.
        if (lampsOut() < LAMPS && this.shows > 0 && !spaceIsDown()) {
            this.turns++;
            begin(Attack.KEYS, player);
            return;
        }
        if (this.turns++ % 3 < 2) {
            begin(signature(this.shows++), player);
            return;
        }
        double away = Math.hypot(player.getX() - getX(), player.getZ() - getZ());
        boolean above = player.getY() > arena().centre().y + 3;
        // The Hall Monitor stands there with its sign up for a reason.
        if (helping() == Friend.HALL_MONITOR) begin(Attack.CHARGE, player);
        else if (away < STAMP_REACH && !above && this.random.nextInt(4) > 0) begin(Attack.STAMP, player);
        else if (above || this.random.nextBoolean()) begin(Attack.QUESTIONS, player);
        else begin(Attack.POINTER, player);
    }

    /** Every round starts with an order, because each has a rule of its own for them. Then the other two take turns, the other way round in round 2. */
    private Attack signature(int show) {
        return switch ((show + (show % 3 > 0 && round() == 2 ? 3 - 2 * (show % 3) : 0)) % 3) {
            case 0 -> Attack.ORDER;
            case 1 -> Attack.KEYS;
            default -> Attack.SPIN;
        };
    }

    private void begin(Attack kind, Player player) {
        this.entityData.set(DATA_ATTACK, (byte) kind.ordinal());
        double dx = player.getX() - getX(), dz = player.getZ() - getZ();
        float yaw = dx * dx + dz * dz < 0.01 ? getYRot() : yawOf(dx, dz);
        double length = switch (kind) {
            case STAMP -> STAMP_REACH;
            case POINTER -> POINTER_REACH;
            case QUESTIONS, ORDER, KEYS, SPIN -> 0;
            case CHARGE -> ahead(dirOfYaw(yaw)).distance() + 1.7;
        };
        if (kind == Attack.ORDER) yaw += order();
        lockTelegraph(yaw, (float) length, arena().centre().y + 0.02);
        faceYaw(yaw);
        enter(EnemyState.TELEGRAPH);
        String name = kind.name().toLowerCase(Locale.ROOT);
        triggerAction("telegraph_" + telegraphPose());
        playEnemySound(switch (kind) {
            case STAMP -> SoundEvents.PISTON_CONTRACT;
            case POINTER -> SoundEvents.CROSSBOW_LOADING_END.value();
            case QUESTIONS, SPIN -> SoundEvents.NOTE_BLOCK_BIT.value();
            case CHARGE -> SoundEvents.RAVAGER_AMBIENT;
            case ORDER -> SoundEvents.NOTE_BLOCK_PLING.value();
            case KEYS -> SoundEvents.PISTON_EXTEND;
        }, 1.4f, 0.9f);
        // The truth, then the opposite, then nothing.
        if (round() >= ROUNDS) return;
        Component line = Component.translatable("killclaude.boss.tutorial." + (round() == 1 ? "tip." : "lie.") + name);
        for (Player each : level().players()) if (isValidTarget(each) && distanceToSqr(each) < 60 * 60) each.displayClientMessage(line, true);
    }

    private Posts.End ahead(Vec3 dir) {
        return Posts.ahead(position(), dir, arena().centre(), arena().radius(), obstacles(), PIER_STOP, PIER_CATCH);
    }

    private void tickAttack(int ticks) {
        switch (attackKind()) {
            case STAMP -> {
                if (ticks == 2) stamp();
            }
            case POINTER -> {
                if (ticks >= 2 && ticks <= 5) stab();
                if (ticks == 2) playEnemySound(SoundEvents.TRIDENT_THROW.value(), 1.6f, 0.7f);
            }
            case QUESTIONS -> {
                if (ticks == 2 || ticks == 10) ask(ticks == 10);
            }
            case CHARGE -> {
                charge();
                return;
            }
            case ORDER -> {
                judge(ticks);
                return;
            }
            case KEYS -> {
                if (ticks % KEY_EVERY == 1) dropKey(ticks / KEY_EVERY);
                if (ticks < KEY_EVERY * keysToDrop()) return;
            }
            case SPIN -> {
                faceYaw(getYRot() + this.spin * SPIN_SPEED);
                if (ticks % SPRAY_EVERY == 0) spray();
                if (ticks % MARK_EVERY == 20) mark();
                if (ticks < SPIN_ATTACK) return;
            }
        }
        if (ticks >= ATTACK_TICKS) enter(EnemyState.RECOVER);
    }

    private void stamp() {
        if (!(level() instanceof ServerLevel server)) return;
        playEnemySound(SoundEvents.MACE_SMASH_GROUND, 1.6f, 0.7f);
        for (int i = 0; i < 40; i++) {
            Vec3 way = dirOfYaw(i * 9);
            server.sendParticles(ParticleTypes.CLOUD, getX() + way.x * 1.8, getY() + 0.15, getZ() + way.z * 1.8, 0, way.x, 0.02, way.z, 0.45);
        }
        for (Player player : level().players()) {
            Vec3 to = player.position().subtract(position());
            double away = Math.hypot(to.x, to.z);
            if (!isValidTarget(player) || away > STAMP_REACH || Math.abs(to.y) > 1.6) continue;
            strike(player, KcIds.ATK_TUTORIAL_STAMP, STAMP_DAMAGE, new Vec3(to.x / Math.max(away, 0.1) * 0.6, 0.45, to.z / Math.max(away, 0.1) * 0.6));
        }
    }

    private void stab() {
        Vec3 dir = dirOfYaw(aimYaw());
        for (Player player : level().players()) {
            Vec3 to = player.position().subtract(position());
            double ahead = to.x * dir.x + to.z * dir.z, side = to.x * dir.z - to.z * dir.x;
            if (!isValidTarget(player) || ahead < -0.5 || ahead > POINTER_REACH + 0.3 || Math.abs(side) > POINTER_HALF + 0.3 || to.y > 3 || to.y < -2) continue;
            if (this.struck.add(player.getUUID())) strike(player, KcIds.ATK_TUTORIAL_POINTER, POINTER_DAMAGE, dir.scale(0.8).add(0, 0.35, 0));
        }
    }

    // ---- Do as I say

    /**
     * Picks what counts, and what its screen says about it: the truth, the opposite, or nothing.
     *
     * @return how far to turn away from whoever it is after, so that the right side of it is never where they are already
     */
    private float order() {
        Order says;
        do says = Order.values()[this.random.nextInt(4)];
        while (says == this.lastOrder);
        this.lastOrder = says;
        // Nothing else to dodge while it wants something: standing still would not be fair.
        for (EnemyProjectileEntity shot : level().getEntitiesOfClass(EnemyProjectileEntity.class, getBoundingBox().inflate(30))) if (shot.owner() == this) shot.discard();
        level().getEntitiesOfClass(MarkEntity.class, getBoundingBox().inflate(30)).forEach(Entity::discard);
        this.order = round() == 2 ? says.not() : says;
        this.entityData.set(DATA_SAYS, (byte) (round() >= ROUNDS ? -1 : says.ordinal() + 1));
        int side = this.random.nextBoolean() ? 1 : -1;
        return switch (this.order) {
            case BEHIND -> 50 * side;
            case FRONT -> 130 * side;
            default -> 0;
        };
    }

    /** What its screen says, null if nothing. Works on both sides. */
    public @Nullable Order says() {
        int says = this.entityData.get(DATA_SAYS);
        return says <= 0 ? null : Order.values()[says - 1];
    }

    /** Its screen is on and stays blank. */
    public boolean saysNothing() {
        return this.entityData.get(DATA_SAYS) < 0;
    }

    public boolean isDizzy() {
        return this.dizzy > 0;
    }

    /** How far into its telegraph it is. */
    public int telegraphTicks() {
        return this.stateTicks;
    }

    /** What really counts, for the robot and for tests. Null unless an order stands. */
    public @Nullable Order orderNow() {
        EnemyState state = getEnemyState();
        return attackKind() == Attack.ORDER && (state == EnemyState.TELEGRAPH || state == EnemyState.ATTACK) ? this.order : null;
    }

    /** On this floor or on something that stands on it. */
    private boolean isHere(Player player) {
        return isValidTarget(player) && Math.abs(player.getY() - getY()) < 12 && Math.hypot(player.getX() - getX(), player.getZ() - getZ()) < 40;
    }

    /** From the last bell on it watches for a moment, so that nobody has to be exact to the tick. */
    private void judge(int ticks) {
        if (ticks == 1) {
            this.atBell.clear();
            this.leapt.clear();
            playEnemySound(SoundEvents.BELL_BLOCK, 3f, 1.2f);
        }
        List<Player> here = new ArrayList<>();
        for (Player player : level().players()) if (isHere(player)) here.add(player);
        for (Player player : here) {
            this.atBell.putIfAbsent(player.getUUID(), player.position());
            if (!player.onGround()) this.leapt.add(player.getUUID());
        }
        if (ticks < ORDER_JUDGED) return;
        boolean all = !here.isEmpty();
        for (Player player : here) {
            boolean right = obeyed(player);
            all &= right;
            Vec3 at = player.position();
            if (right) {
                level().playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.8f);
                continue;
            }
            Vec3 out = at.subtract(position()).multiply(1, 0, 1).normalize();
            strike(player, KcIds.ATK_TUTORIAL_ORDER, ORDER_DAMAGE, out.scale(0.5).add(0, 0.35, 0));
            if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 1, at.z, 30, 0.3, 0.6, 0.3, 0.3);
            level().playSound(null, at.x, at.y, at.z, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.HOSTILE, 1.5f, 0.6f);
        }
        this.entityData.set(DATA_SAYS, (byte) 0);
        enter(EnemyState.RECOVER);
        // Nobody left to correct: it doesn't know what to do with itself.
        if (all) this.dizzy = DIZZY_TICKS;
    }

    private boolean obeyed(Player player) {
        Vec3 was = this.atBell.getOrDefault(player.getUUID(), player.position()), by = player.position().subtract(was);
        boolean leapt = this.leapt.contains(player.getUUID()), moved = leapt || Math.hypot(by.x, by.z) > MOVED;
        return switch (this.order) {
            case JUMP -> leapt;
            case GROUND -> !leapt;
            case STILL -> !moved;
            case MOVE -> moved;
            case BEHIND -> isBehind(player, 90);
            case FRONT -> !isBehind(player, 90);
        };
    }

    // ---- Falling keys

    private int keysToDrop() {
        return Math.min(MAX_KEYS, 3 + round() / 2 + (int) level().players().stream().filter(this::isHere).count() / 2);
    }

    /** The first is Space, which is worth having. Then one after another onto the players, and one somewhere near. */
    private void dropKey(int number) {
        if (number >= keysToDrop() || !(level() instanceof ServerLevel server)) return;
        this.keys.removeIf(Entity::isRemoved);
        if (this.keys.size() >= MAX_KEYS) this.keys.removeFirst().shatter();
        List<? extends Player> here = level().players().stream().filter(this::isHere).toList();
        Vec3 at = null;
        for (int tries = 0; tries < 12 && at == null; tries++) {
            boolean aimed = tries == 0 && number > 0 && !here.isEmpty();
            Vec3 way = dirOfYaw(this.random.nextFloat() * 360).scale(4 + this.random.nextDouble() * 4);
            Vec3 spot = aimed ? here.get(number % here.size()).position() : position().add(way);
            if (roomForKey(spot)) at = new Vec3(spot.x, arena().centre().y, spot.z);
        }
        KeyCapEntity key = at == null ? null : EnemyEntities.TUTORIAL_KEY.get().create(server);
        if (key == null) return;
        key.drop(this, number == 0 ? KeyCapEntity.SPACE : this.random.nextInt(KeyCapEntity.SPACE), at);
        getTags().forEach(key::addTag);
        server.addFreshEntity(key);
        this.keys.add(key);
    }

    private boolean spaceIsDown() {
        return this.keys.stream().anyMatch(key -> !key.isRemoved() && key.legend().equals("SPACE"));
    }

    /** Not on what a friend needs, not in a pier, and not on another key. */
    private boolean roomForKey(Vec3 at) {
        Vec3 centre = arena().centre();
        double out = Math.hypot(at.x - centre.x, at.z - centre.z);
        if (out > arena().radius() - 1 || Math.hypot(at.x - getX(), at.z - getZ()) < 3) return false;
        if (this.friend != null) {
            Vec3 stands = this.friend.position(), spot = this.friend.spot();
            if (Math.hypot(at.x - stands.x, at.z - stands.z) < 3.5 || Math.hypot(at.x - spot.x, at.z - spot.z) < 3.5) return false;
            if (this.friend.who() == Friend.STATIONMASTER && Math.abs(at.z - centre.z) < 3) return false;
            for (KegEntity keg : this.friend.kegs()) if (Math.hypot(at.x - keg.getX(), at.z - keg.getZ()) < 2.5) return false;
        }
        return arena().piers().stream().allMatch(p -> Math.hypot(at.x - p.x, at.z - p.z) > 3.6)
                && this.keys.stream().allMatch(k -> k.isRemoved() || Math.hypot(at.x - k.getX(), at.z - k.getZ()) > KeyCapEntity.SIZE + 0.9);
    }

    /** It is heavy and doesn't look where it is going. */
    private void trample() {
        for (KeyCapEntity key : this.keys) if (key.isDown() && Math.hypot(key.getX() - getX(), key.getZ() - getZ()) < 2.5) key.shatter();
    }

    /** A keg clears its way for the next one. */
    void shatterKeys(Vec3 at, double reach) {
        for (KeyCapEntity key : this.keys) if (key.isDown() && Math.hypot(key.getX() - at.x, key.getZ() - at.z) < reach) key.shatter();
    }

    private void clearKeys() {
        this.keys.forEach(KeyCapEntity::shatter);
        this.keys.clear();
    }

    // ---- The spin's exclamation mark

    private void mark() {
        if (this.target == null || !(level() instanceof ServerLevel server)) return;
        MarkEntity mark = EnemyEntities.TUTORIAL_MARK.get().create(server);
        if (mark == null) return;
        Vec3 to = this.target.position().subtract(position()).multiply(1, 0, 1).normalize();
        mark.send(this, position().add(to.scale(2.2)).add(0, 1.2, 0), this.target);
        getTags().forEach(mark::addTag);
        server.addFreshEntity(mark);
        playEnemySound(SoundEvents.NOTE_BLOCK_CHIME.value(), 2f, 1f);
    }

    /** Its own mark came back. The spin is over, and its back is where it is. */
    void answered() {
        EnemyState state = getEnemyState();
        if (state != EnemyState.ATTACK || this.dizzy > 0) return;
        playEnemySound(SoundEvents.ANVIL_LAND, 1.4f, 1.2f);
        enter(EnemyState.RECOVER);
        this.dizzy = DIZZY_TICKS;
    }

    /** One tick of seeing stars. */
    private void stars() {
        this.dizzy--;
        if (tickCount % 4 != 0 || !(level() instanceof ServerLevel server)) return;
        Vec3 round = dirOfYaw(tickCount * 17).scale(1.3);
        server.sendParticles(ParticleTypes.CRIT, getX() + round.x, getY() + HEAD + 0.5, getZ() + round.z, 3, 0.1, 0.1, 0.1, 0);
    }

    // ---- What everybody does

    /** One ring along the floor, or at the height of whoever stands on a pier. */
    private void ask(boolean between) {
        if (!(level() instanceof ServerLevel server)) return;
        double up = 0.3;
        if (this.target != null && this.target.onGround() && this.target.getY() > getY() + 2.5) up = this.target.getY() - getY() + 0.3;
        Vec3 from = position().add(0, up, 0);
        for (Vec3 way : ProjectilePatterns.ring(16, aimYaw() + (between ? 11.25f : 0))) {
            question(EnemyProjectiles.spawn(server, this, from.add(way.scale(1.9)), way, 7, ProjectileColor.BLUE, QUESTION_DAMAGE, KcIds.ATK_TUTORIAL_QUESTION, 60, true));
        }
        playEnemySound(SoundEvents.NOTE_BLOCK_BIT.value(), 2f, between ? 1.6f : 1.2f);
    }

    private void charge() {
        Vec3 dir = dirOfYaw(aimYaw());
        Posts.End end = ahead(dir);
        double go = Math.min(CHARGE_SPEED, end.distance());
        for (Player player : level().players()) {
            if (!isValidTarget(player) || this.struck.contains(player.getUUID())) continue;
            Vec3 to = player.position().subtract(position());
            double ahead = to.x * dir.x + to.z * dir.z, side = to.x * dir.z - to.z * dir.x;
            if (ahead < -0.6 || ahead > go + 1.8 || Math.abs(side) > CHARGE_HALF || to.y > 4 || to.y < -2) continue;
            this.struck.add(player.getUUID());
            strike(player, KcIds.ATK_TUTORIAL_CHARGE, CHARGE_DAMAGE, new Vec3(dir.z, 0, -dir.x).scale(side < 0 ? -0.8 : 0.8).add(dir.scale(0.3)).add(0, 0.35, 0));
        }
        step(dir.scale(go));
        if (this.stateTicks % 4 == 0) playEnemySound(SoundEvents.RAVAGER_STEP, 1.2f, 1.1f);
        if (end.distance() > CHARGE_SPEED && this.stateTicks < 80) return;
        if (this.friend != null && this.friend.who() == Friend.HALL_MONITOR && end.post() != null && end.post().distanceTo(this.friend.position()) < 0.1) {
            this.friend.hitBy();
            crash();
            return;
        }
        // A pier only stops it: there is no sign on that.
        enter(EnemyState.RECOVER);
        if (end.post() == null) return;
        playEnemySound(SoundEvents.SHIELD_BLOCK, 1.4f, 0.6f);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SMOOTH_SANDSTONE.defaultBlockState()), end.post().x, end.post().y + 2, end.post().z, 40, 1.3, 1.4, 1.3, 0.2);
        }
    }

    private void strike(Player player, net.minecraft.resources.ResourceLocation attack, float damage, Vec3 knockback) {
        Combat.api().damage(DamageEvent.of(this, player, attack, DamageEvent.Kind.MELEE, damage).knockback(knockback));
    }

    private void flicker() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 screen = position().add(dirOfYaw(getYRot()).scale(1.2)).add(0, 4.3, 0);
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, screen.x, screen.y, screen.z, 6, 0.4, 0.3, 0.4, 0.1);
        playEnemySound(SoundEvents.NOTE_BLOCK_BIT.value(), 0.5f, 0.6f + this.random.nextFloat());
    }

    // ---------------------------------------------------------------- down

    private static void question(@Nullable EnemyProjectileEntity shot) {
        if (shot != null) shot.asQuestion();
    }

    /** Question marks to the front and to both sides as it turns, so they fly in a spiral with one gap: that one leads to its back. */
    private void spray() {
        if (!(level() instanceof ServerLevel server)) return;
        for (int side : SPRAY) {
            Vec3 way = dirOfYaw(getYRot() + side);
            question(EnemyProjectiles.spawn(server, this, position().add(0, 1, 0).add(way.scale(1.9)), way, 6, ProjectileColor.ORANGE, QUESTION_DAMAGE, KcIds.ATK_TUTORIAL_QUESTION, 50));
        }
        playEnemySound(SoundEvents.NOTE_BLOCK_BIT.value(), 1f, 1.4f);
    }

    /** Going over. */
    private void topple() {
        enter(EnemyState.YANKED);
        playEnemySound(SoundEvents.IRON_GOLEM_HURT, 1.6f, 0.7f);
    }

    /** On the floor. */
    private void crash() {
        this.peaks.clear();
        this.heights.clear();
        playEnemySound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 1.6f, 0.8f);
        playEnemySound(SoundEvents.BELL_BLOCK, 1.4f, 0.6f);
        shove(0);
        enter(EnemyState.STUNNED);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.3, getZ(), 30, 1.6, 0.3, 1.6, 0.05);
    }

    @Override
    protected void enter(EnemyState state) {
        super.enter(state);
        this.dizzy = 0;
        if (state != EnemyState.TELEGRAPH && state != EnemyState.ATTACK) this.entityData.set(DATA_SAYS, (byte) 0);
        if (state == EnemyState.BREAKING) clearKeys();
    }

    @Override
    public void forceDown() {
        if (canFall()) topple();
    }

    // ---------------------------------------------------------------- hit while it is shut

    @Override
    protected boolean knockedOpen(DamageSource source) {
        if (!(source.getEntity() instanceof Player player)) return false;
        if (lampsOut() >= LAMPS || !canFall() || !wasAirborne(player)) return false;
        if (tickCount < this.lampAt) return true;
        this.lampAt = tickCount + 12;
        int out = lampsOut() + 1;
        this.entityData.set(DATA_LAMPS_OUT, (byte) out);
        playEnemySound(SoundEvents.GLASS_BREAK, 1.8f, 0.8f + out * 0.15f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 5, getZ(), 30, 1, 0.3, 1, 0.3);
        if (out < LAMPS) return true;
        if (round() >= ROUNDS) {
            topple();
            return true;
        }
        // Blind for a moment, and that is when a friend dares to come in.
        playEnemySound(SoundEvents.BEACON_DEACTIVATE, 2f, 0.7f);
        enter(EnemyState.RECOVER);
        this.dizzy = DIZZY_TICKS;
        this.explainAt = tickCount + 20;
        return true;
    }

    private boolean wasAirborne(Player player) {
        Integer at = this.airborneAt.get(player.getUUID());
        return isAirborne(player, AIRBORNE) || at != null && tickCount - at <= AIRBORNE_GRACE;
    }

    /** Up there by a second jump, or carried: not standing on anything. */
    private boolean isAirborne(Player player, double height) {
        return !player.onGround() && player.getY() >= arena().centre().y + height;
    }

    public boolean isBehind(Player player, float within) {
        double dx = player.getX() - getX(), dz = player.getZ() - getZ();
        return Mth.degreesDifferenceAbs(yawOf(dx, dz), getYRot() + 180) <= within;
    }

    // ---------------------------------------------------------------- free

    /** Everybody who helped comes to see the Keeper climb out, and it says hello. */
    @Override
    protected void tickFreed(int ticks) {
        super.tickFreed(ticks);
        if (ticks == 40 && this.guest == null) {
            this.friend = call(this.friends.get(0), 0, true);
            this.guest = this.friends.get(1) == this.friends.get(0) ? this.friend : call(this.friends.get(1), 2, true);
        }
        if (ticks == HELLO) {
            for (Player player : level().players()) {
                if (!player.isSpectator() && distanceToSqr(player) < 80 * 80) player.sendSystemMessage(Component.translatable("killclaude.boss.tutorial.hello", player.getDisplayName()));
            }
        }
    }

    @Override
    protected Vec3 middle() {
        return arena().centre();
    }

    @Override
    protected @Nullable Vec3 keeperGoes() {
        return arena().keeperGoes();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy()) {
            this.keys.forEach(Entity::discard);
            if (this.friend != null) this.friend.discard();
            if (this.guest != null) this.guest.discard();
            clearFloor();
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------- synced, animated

    private Attack attackKind() {
        return Attack.values()[this.entityData.get(DATA_ATTACK)];
    }

    /** Its body shows what an order is about, which is all there is to go by once its screen stays blank. In round 2 it lies as well. */
    private String telegraphPose() {
        if (attackKind() != Attack.ORDER) return attackShown();
        return "order_" + (round() == 2 ? this.order.not() : this.order).name().toLowerCase(Locale.ROOT);
    }

    /** Dizzy, whatever else it is at. */
    @Override
    protected @Nullable RawAnimation stateAnimation(EnemyState state) {
        return this.entityData.get(DATA_DIZZY) ? ANIM_DIZZY : super.stateAnimation(state);
    }

    /** For the robot's pictures. */
    public String attackShown() {
        return attackKind().name().toLowerCase(Locale.ROOT);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
        builder.define(DATA_LAMPS_OUT, (byte) 0);
        builder.define(DATA_SAYS, (byte) 0);
        builder.define(DATA_DIZZY, false);
    }

    /** The pointer reaches much further than its body. */
    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling();
        return getEnemyState() == EnemyState.ATTACK && attackKind() == Attack.POINTER ? box.inflate(POINTER_REACH, 0, POINTER_REACH) : box.inflate(2, 3, 2);
    }

    @Override
    public int getUpTicks() {
        return 60;
    }

    @Override
    protected boolean usesMoveAnim() {
        return true;
    }

    @Override
    protected boolean attackAnimLoops(String attack) {
        return attack.equals("charge") || attack.equals("spin");
    }

    @Override
    protected String attackName() {
        return "stamp";
    }

    @Override
    protected List<String> attackNames() {
        return List.of("stamp", "pointer", "questions", "charge", "spin", "keys", "order", "order_jump", "order_still", "order_behind", "order_front");
    }

    @Override
    public int telegraphDuration() {
        return switch (attackKind()) {
            case STAMP -> STAMP_TELEGRAPH;
            case POINTER -> POINTER_TELEGRAPH;
            case QUESTIONS -> QUESTIONS_TELEGRAPH;
            case CHARGE -> CHARGE_TELEGRAPH;
            case ORDER -> ORDER_TELEGRAPH;
            case KEYS -> KEYS_TELEGRAPH;
            case SPIN -> SPIN_TELEGRAPH;
        };
    }

    @Override
    public TelegraphShape telegraphShape() {
        return switch (attackKind()) {
            case STAMP -> TelegraphShape.FAN;
            case POINTER, CHARGE -> TelegraphShape.LINE;
            case QUESTIONS, ORDER, KEYS, SPIN -> TelegraphShape.NONE;
        };
    }

    @Override
    public float telegraphHalfWidth() {
        return switch (attackKind()) {
            case STAMP -> 180;
            case POINTER -> (float) POINTER_HALF;
            default -> (float) CHARGE_HALF;
        };
    }
}
