package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.enemy.boss.CollectorArmEntity.Thing;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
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
import org.joml.Vector3f;

/**
 * The Collector, The Cache's final boss (docs/BOSSES.md §42). It sits sunk in the middle of the floor, and its arms come up round it,
 * each with something it took. Once every hand is empty it heaves itself up to see what is wrong, and is open. From round 2 its arms
 * move about, in round 3 it fetches back what they let go.
 */
public class CollectorEntity extends FinalBossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 100;
    private static final double ARM_HEALTH = 34;

    /** How deep it sits in the floor while it is shut. */
    public static final double SUNK = 2.6;
    private static final int STUN_TICKS = 150, HEAVE = 14;
    /** Places for an arm round the middle, and how far out. */
    private static final int PLACES = 8;
    private static final double OUT = 11;

    private static final List<List<Thing>> HANDS = List.of(
            List.of(Thing.ANCHOR, Thing.BELL, Thing.HOSE),
            List.of(Thing.ANCHOR, Thing.HOSE, Thing.BELL, Thing.IDOL),
            List.of(Thing.ANCHOR, Thing.BELL, Thing.IDOL, Thing.ANCHOR, Thing.HOSE));
    /** Ticks between two arms that set about something. */
    private static final int[] BETWEEN = {38, 32, 26};
    /** In round 3 a thing is fetched after this long, and for the last part of it a hand is seen feeling for it. */
    static final int FETCHED_AFTER = 240, FEELS_FROM = 150;
    private static final double FETCHED_WITH = 0.6, BACK_WITH = 0.5;

    private static final int MINE_TELEGRAPH = 30, MINE_EVERY = 260;
    private static final float MINE_RADIUS = 7, MINE_DAMAGE = 5;
    private static final double PULL_FROM = 18, PULL_GROUND = 0.045, PULL_AIR = 0.015;

    private static final EntityDataAccessor<Vector3f> DATA_MIDDLE = SynchedEntityData.defineId(CollectorEntity.class, EntityDataSerializers.VECTOR3);

    private @Nullable ExamYard yard;
    private boolean begun;
    private double toughness = 1;
    private final List<CollectorArmEntity> arms = new ArrayList<>();
    private int nextArm, nextMine;
    private @Nullable Thing only;
    /** Somebody has made an arm let go: from then on nobody needs to be told. */
    private boolean told;

    public CollectorEntity(EntityType<? extends CollectorEntity> type, Level level) {
        super(type, level);
    }

    public void setYard(ExamYard yard) {
        this.yard = yard;
    }

    private ExamYard yard() {
        if (yard == null) yard = ExamYard.none(new Vec3(getX(), floorBelow(), getZ()));
        return yard;
    }

    @Override
    public void prepare(double healthScale, int round) {
        super.prepare(healthScale, round);
        toughness = healthScale;
    }

    // ---------------------------------------------------------------- its arms

    static Vec3 place(int place) {
        double angle = Math.toRadians(22.5 + 360.0 * place / PLACES);
        return new Vec3(Math.cos(angle) * OUT, 0, Math.sin(angle) * OUT);
    }

    private void raiseArms() {
        arms.forEach(CollectorArmEntity::discard);
        arms.clear();
        if (!(level() instanceof ServerLevel server)) return;
        List<Thing> hands = HANDS.get(round() - 1);
        int first = random.nextInt(PLACES);
        for (int i = 0; i < hands.size(); i++) {
            CollectorArmEntity arm = EnemyEntities.COLLECTOR_ARM.get().create(server);
            if (arm == null) return;
            getTags().forEach(arm::addTag);
            arm.grow(this, hands.get(i), ARM_HEALTH * toughness, 10 + 14 * i);
            arm.moveInto(first + i * PLACES / hands.size());
            arms.add(arm);
            server.addFreshEntity(arm);
        }
        nextArm = 90;
        nextMine = 200;
    }

    /** A free place, close to somebody but not under them. */
    int freePlace() {
        List<ServerPlayer> foes = foes();
        Vec3 near = foes.isEmpty() ? middle() : foes.get(random.nextInt(foes.size())).position();
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < PLACES; i++) {
            int place = i;
            Vec3 at = middle().add(place(place));
            if (arms.stream().noneMatch(arm -> arm.place() == place) && foes.stream().noneMatch(foe -> foe.position().subtract(at).horizontalDistance() < 3)) free.add(place);
        }
        if (free.isEmpty()) return -1;
        free.sort(Comparator.comparingDouble(place -> middle().add(place(place)).distanceToSqr(near)));
        return free.get(random.nextInt(Math.min(3, free.size())));
    }

    boolean movesArms() {
        return round() > 1;
    }

    /** It wants its things back, and it isn't being beaten just now. */
    boolean fetches() {
        return round() == ROUNDS && (getEnemyState() == EnemyState.MOVE || getEnemyState() == EnemyState.TELEGRAPH || getEnemyState() == EnemyState.ATTACK);
    }

    void letGo(CollectorArmEntity by) {
        told = true;
        arms.forEach(arm -> arm.ask(false));
        playEnemySound(SoundEvents.ELDER_GUARDIAN_HURT_LAND, 2f, 0.7f);
    }

    private boolean emptied() {
        return !arms.isEmpty() && arms.stream().allMatch(CollectorArmEntity::isEmpty);
    }

    private void tickArms() {
        if (--nextArm > 0) return;
        List<ServerPlayer> foes = foes();
        if (foes.isEmpty() || arms.stream().filter(CollectorArmEntity::isBusy).count() >= (foes.size() > 2 ? 3 : 2)) return;
        List<CollectorArmEntity> ready = new ArrayList<>(arms.stream().filter(arm -> arm.isReady() && (only == null || arm.thing() == only)).toList());
        Collections.shuffle(ready, new java.util.Random(random.nextLong()));
        ready.sort(Comparator.comparingInt(CollectorArmEntity::turns));
        for (CollectorArmEntity arm : ready) {
            ServerPlayer near = foes.stream().min(Comparator.comparingDouble(arm::distanceToSqr)).orElseThrow();
            if (!arm.begin(near)) continue;
            nextArm = BETWEEN[round() - 1];
            return;
        }
        nextArm = 10;
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        raiseArms();
        enter(EnemyState.MOVE);
    }

    @Override
    public void forceDown() {
        switch (getEnemyState()) {
            case IDLE, MOVE, TELEGRAPH, ATTACK -> {
                arms.forEach(arm -> {
                    if (!arm.isEmpty()) arm.letGo();
                });
                enter(EnemyState.YANKED);
            }
            default -> {}
        }
    }

    @Override
    public void tick() {
        super.tick();
        pull();
        if (level().isClientSide || !isAlive()) return;
        if (!begun) {
            begun = true;
            entityData.set(DATA_MIDDLE, yard().middle().toVector3f());
        }
        EnemyState state = getEnemyState();
        boolean out = state == EnemyState.YANKED || state == EnemyState.STUNNED || state == EnemyState.BREAKING || state == EnemyState.FREED || state == EnemyState.SPAWNING && tickCount < 20;
        double to = middle().y - (out ? 0 : SUNK);
        setPos(middle().x, Mth.approach((float) getY(), (float) to, state == EnemyState.YANKED ? 0.3f : 0.12f), middle().z);
        // Nobody stands in the helmet.
        if (!out && tickCount % 10 == 0) shove(0);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) startRound(round());
            }
            case MOVE -> {
                look();
                if (emptied()) {
                    playEnemySound(SoundEvents.ELDER_GUARDIAN_AMBIENT_LAND, 2.5f, 0.6f);
                    enter(EnemyState.YANKED);
                    return;
                }
                tickArms();
                if (round() > 1 && --nextMine <= 0) mine();
            }
            case TELEGRAPH -> {
                tickArms();
                if (ticks % 4 == 0) drawnIn();
                if (ticks < MINE_TELEGRAPH) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + MINE);
            }
            case ATTACK -> {
                if (ticks == 2) slap();
                if (ticks >= 16) enter(EnemyState.MOVE);
            }
            case YANKED -> {
                if (ticks < HEAVE) return;
                shove(0);
                enter(EnemyState.STUNNED);
            }
            case STUNNED -> {
                if (ticks < STUN_TICKS) return;
                List<CollectorArmEntity> back = new ArrayList<>(arms);
                Collections.shuffle(back, new java.util.Random(random.nextLong()));
                back.stream().limit(2).forEach(arm -> arm.comeBack(BACK_WITH));
                nextArm = 60;
                enter(EnemyState.MOVE);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private void look() {
        if (target != null) turnTo(yawOf(target.getX() - getX(), target.getZ() - getZ()), 4);
        // The words stand over the arms until the first one has let go.
        if (!told && stateTicks == 60) arms.forEach(arm -> arm.ask(true));
    }

    double fetchedWith() {
        return FETCHED_WITH;
    }

    // ---------------------------------------------------------------- mine!

    private void mine() {
        nextMine = MINE_EVERY;
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + MINE);
        playEnemySound(SoundEvents.BREEZE_INHALE, 3f, 0.5f);
    }

    /** Players move themselves, so each client draws in its own. */
    private void pull() {
        if (!level().isClientSide || getEnemyState() != EnemyState.TELEGRAPH) return;
        for (Player player : level().players()) {
            Vec3 in = middle().subtract(player.position()).multiply(1, 0, 1);
            if (!player.isLocalPlayer() || player.isSpectator() || player.getAbilities().flying || in.length() > PULL_FROM || in.length() < 1.5) continue;
            player.addDeltaMovement(in.normalize().scale(player.onGround() ? PULL_GROUND : PULL_AIR));
        }
    }

    private void drawnIn() {
        if (!(level() instanceof ServerLevel server)) return;
        for (int i = 0; i < 24; i++) {
            Vec3 dir = dirOfYaw(random.nextFloat() * 360), at = middle().add(dir.scale(5 + random.nextDouble() * 12));
            server.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.2, at.z, 0, -dir.x, 0, -dir.z, 0.4);
        }
    }

    private void slap() {
        for (Player player : level().players()) {
            Vec3 to = player.position().subtract(middle());
            if (!isValidTarget(player) || to.horizontalDistance() > MINE_RADIUS || to.y < -1 || to.y > 3) continue;
            Vec3 flat = to.multiply(1, 0, 1);
            strike(player, "mine", MINE_DAMAGE, (flat.length() < 0.1 ? new Vec3(1, 0, 0) : flat.normalize()).scale(1.1).add(0, 0.4, 0));
        }
        playEnemySound(SoundEvents.GENERIC_EXPLODE.value(), 1.4f, 0.7f);
        planks(middle(), 90, 3);
    }

    /** @param what the last part of the attack's id */
    void strike(Player player, String what, float damage, Vec3 push) {
        Combat.api().damage(DamageEvent.of(this, player, KcIds.id("collector_" + what), DamageEvent.Kind.AREA, damage).knockback(push));
    }

    /** Where an arm is about to come up. Light, so that it is seen on a dark floor too. */
    void bubbles(Vec3 at) {
        if (!(level() instanceof ServerLevel server)) return;
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BIRCH_PLANKS.defaultBlockState()), at.x, at.y + 0.1, at.z, 16, 0.7, 0.2, 0.7, 0.15);
        server.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.2, at.z, 6, 0.6, 0.1, 0.6, 0.06);
    }

    void planks(Vec3 at, int many, double wide) {
        if (level() instanceof ServerLevel server) server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DARK_OAK_PLANKS.defaultBlockState()), at.x, at.y + 0.1, at.z, many, wide, 0.2, wide, 0.15);
    }

    // ---------------------------------------------------------------- free

    @Override
    protected void tickFreed(int ticks) {
        if (ticks == 1) {
            arms.forEach(CollectorArmEntity::discard);
            arms.clear();
            yard().done();
        }
        // Everything back onto the floor, for whoever lost it.
        if (ticks < 80 && ticks % 4 == 0 && level() instanceof ServerLevel server) {
            Vec3 at = middle().add(dirOfYaw(ticks * 37).scale(4 + ticks % 9));
            server.sendParticles(ParticleTypes.WAX_ON, at.x, at.y + 0.6, at.z, 14, 0.6, 0.5, 0.6, 2);
            if (ticks % 8 == 0) level().playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, getSoundSource(), 1.4f, 0.8f + ticks / 100f);
        }
        super.tickFreed(ticks);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) arms.forEach(CollectorArmEntity::discard);
        super.remove(reason);
    }

    @Override
    public Vec3 middle() {
        return new Vec3(entityData.get(DATA_MIDDLE));
    }

    @Override
    protected @Nullable Vec3 keeperGoes() {
        return yard().keeperGoes();
    }

    @Override
    public int firstHintAfter() {
        return 1200;
    }

    /** For tests: whose turn it always is. Null for all. */
    public void letOnly(@Nullable Thing thing) {
        this.only = thing;
    }

    /** For tests and the robot. */
    public List<CollectorArmEntity> arms() {
        return List.copyOf(arms);
    }

    // ---------------------------------------------------------------- what clients see

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        return List.of(Mark.disc(middle(), MINE_RADIUS, telegraphProgress(partialTick), FloorMarks.flashes(MINE_TELEGRAPH - clientTelegraphTicks(partialTick)), 0));
    }

    private static final String MINE = "mine";

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MIDDLE, new Vector3f());
    }

    @Override
    protected String attackName() {
        return MINE;
    }

    @Override
    public int telegraphDuration() {
        return MINE_TELEGRAPH;
    }
}
