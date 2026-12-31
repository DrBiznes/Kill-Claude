package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.sound.KcSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Express, The Frontier's final boss (its README §4): the locomotive, with a gray plough bolted to its front and its brakes
 * taken off. It is on rails, the rail is the turntable, and the turntable is the players'.
 *
 * <ul>
 *   <li>It only goes where the table points. Four levers stand at the rim, and throwing one turns the table to face it.</li>
 *   <li>One track ends at a buffer. A charge into the buffer buckles the plough and leaves the firebox door open for 8 s.
 *       A charge down any other track gains nothing, and it comes back sooner.</li>
 *   <li>Gold under a lever says where the buffer is. The shunter's lamp, and its glow under a lever, say where it goes next.</li>
 *   <li>Round 1: the table is still. The buffer goes to another track each time the engine has run into it.</li>
 *   <li>Round 2: it turns the table a quarter after every attack, its whistle throws the levers back, and the buffer rolls a
 *       track on between every two charges.</li>
 *   <li>Round 3: one buffer only dents it. It goes through, the spare stands at the lamp at once, and it comes straight back
 *       for a second charge: that crash opens it.</li>
 * </ul>
 * The rules, why, and what was checked: docs/layers/frontier/GAMES_AND_FINALE.md, "The Express".
 */
public class ExpressEntity extends FinalBossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 110;

    /** How far out the levers stand, and how far to the right of their track. */
    public static final int LEVER_OUT = 21, LEVER_ASIDE = 5;
    private static final int STUN_TICKS = 160;
    /** Where a track ends: the buffer stands here, and a shed's dark begins. */
    private static final double RIM = 23, GONE = 34;
    private static final double CHARGE_SPEED = 1.3, HALF_WIDE = 1.9;
    private static final float CHARGE_DAMAGE = 6, STEAM_DAMAGE = 4, CINDER_DAMAGE = 3;
    private static final float STEAM_LENGTH = 7.5f, STEAM_HALF = 34, CINDER_RADIUS = 2.4f, WHISTLE_RADIUS = 9;
    private static final int CINDERS_BURN = 100;
    /** Round 3, after the first buffer: how long it reels at the rim, and how long it then stands on the table before the warning of its second charge. */
    public static final int REEL = 60, AGAIN_IN = 70;
    /** Sparks off the rail while it runs, from round 2: only this far out, so that none ever reaches whoever stands at a lever. */
    private static final double SPARKS_FROM = 3, SPARKS_TO = 13;
    private static final float SPARK_DAMAGE = 3;
    /** Coals a round throws at once. */
    private static final int MOST_CINDERS = 5;

    /** For the playground: the next one to come in starts in this round. */
    private static int nextOpensAt;

    public static void nextOpensAt(int round) {
        nextOpensAt = round;
    }

    enum Attack {
        CHARGE("charge", 40), STEAM("steam", 22), CINDERS("cinders", 20), WHISTLE("whistle", 30);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(ExpressEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Vector3f> DATA_MIDDLE = SynchedEntityData.defineId(ExpressEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_CINDER_A = SynchedEntityData.defineId(ExpressEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_CINDER_B = SynchedEntityData.defineId(ExpressEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_CINDER_C = SynchedEntityData.defineId(ExpressEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_CINDER_D = SynchedEntityData.defineId(ExpressEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_CINDER_E = SynchedEntityData.defineId(ExpressEntity.class, EntityDataSerializers.VECTOR3);
    private static final List<EntityDataAccessor<Vector3f>> CINDERS = List.of(DATA_CINDER_A, DATA_CINDER_B, DATA_CINDER_C, DATA_CINDER_D, DATA_CINDER_E);

    private @Nullable ExamYard yard;
    private boolean begun;
    /** Where the table points, where it pointed a turn ago, where the buffer stands and where it goes next: 0 north, 1 east, 2 south, 3 west. */
    private int heading, before, buffer, nextBuffer = -1;
    private int attackIn = 50, restFor, actions;
    /** Round 2: the buffer rolls on to the lamp after its next attack. */
    private boolean rollDue;
    /** Round 3: buffers it has gone through since it was last open, and whether it is coming straight back for another charge. */
    private int dents;
    private boolean again;
    /** Set by {@link #openAt}: the round it jumps to once it has come in. */
    private int opensAt;
    /** The way of the charge that is being run. */
    private int runs;
    private boolean left;
    private final Set<UUID> run = new HashSet<>();
    private final List<Vec3> burning = new ArrayList<>();
    private int burnsFor;
    /** What was under the rails, the buffer and the lamp. */
    private final Map<BlockPos, BlockState> rails = new HashMap<>(), stop = new HashMap<>(), lamp = new HashMap<>();
    /** It has run into the buffer once: from then on nobody needs to be told. */
    private boolean told;
    private int buffered, sheds;
    /** Those that climbed down between rounds and out of the sheds: they go when it is free. */
    private final List<KcEnemyEntity> crew = new ArrayList<>();

    public ExpressEntity(EntityType<? extends ExpressEntity> type, Level level) {
        super(type, level);
    }

    public void setYard(ExamYard yard) {
        this.yard = yard;
    }

    private ExamYard yard() {
        if (yard == null) yard = ExamYard.none(new Vec3(getX(), floorBelow(), getZ()));
        return yard;
    }

    // ---------------------------------------------------------------- the table

    public static float yawOf(int heading) {
        return 180 + 90 * Math.floorMod(heading, 4);
    }

    private static Direction way(int heading) {
        return Direction.from2DDataValue((Math.floorMod(heading, 4) + 2) % 4);
    }

    /** Where the lever of a track stands, counted from the middle of the table. */
    public static BlockPos lever(int heading) {
        Direction out = way(heading), aside = out.getClockWise();
        return new BlockPos(out.getStepX() * LEVER_OUT + aside.getStepX() * LEVER_ASIDE, 1, out.getStepZ() * LEVER_OUT + aside.getStepZ() * LEVER_ASIDE);
    }

    /** Somebody threw the lever of this track: the table turns to face it. Not while it runs. */
    public boolean throwLever(int to) {
        to = Math.floorMod(to, 4);
        if (isFreed() || getEnemyState() == EnemyState.ATTACK && attackKind() == Attack.CHARGE || to == heading) return false;
        turnTable(to);
        return true;
    }

    private void turnTable(int to) {
        before = heading;
        heading = Math.floorMod(to, 4);
        layRails();
        playEnemySound(SoundEvents.PISTON_EXTEND, 2f, 0.6f);
        playEnemySound(SoundEvents.CHAIN_PLACE, 2f, 0.7f);
    }

    public int heading() {
        return heading;
    }

    public int buffer() {
        return buffer;
    }

    /** The track the lamp stands at, where the buffer goes next. -1 while it is dark. */
    public int lamp() {
        return nextBuffer;
    }

    /** For tests and the robot: buffers it went through in round 3 since it was last open. */
    public int dents() {
        return dents;
    }

    /** For tests and the playground: once it has come in it is in this round, as if the ones before were lost. */
    public void openAt(int round) {
        opensAt = round;
    }

    /** For tests and the robot. */
    public int buffered() {
        return buffered;
    }

    /** For tests and the robot: charges that went down a track with no buffer. */
    public int sheds() {
        return sheds;
    }

    private void put(Map<BlockPos, BlockState> kept, int x, int y, int z, BlockState state) {
        kept.putIfAbsent(new BlockPos(x, y, z), yard().get(x, y, z));
        yard().set(x, y, z, state);
    }

    private void takeUp(Map<BlockPos, BlockState> kept) {
        kept.forEach((at, was) -> yard().set(at.getX(), at.getY(), at.getZ(), was));
        kept.clear();
    }

    /** Two rails on sleepers across the table, the way it points. */
    private void layRails() {
        takeUp(rails);
        Direction along = way(heading), aside = along.getClockWise();
        BlockState sleeper = Blocks.DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, aside.getAxis());
        for (int i = -(int) RIM; i < RIM; i++) for (int side = -2; side <= 1; side++) {
            boolean rail = side == -2 || side == 1;
            if (!rail && Math.floorMod(i, 2) != 0) continue;
            put(rails, along.getStepX() * i + aside.getStepX() * side, -1, along.getStepZ() * i + aside.getStepZ() * side, rail ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : sleeper);
        }
    }

    /** The buffer across the end of its track, in hazard stripes, and gold under the lever that faces it. */
    private void setBuffer(int at) {
        takeUp(stop);
        buffer = Math.floorMod(at, 4);
        Direction out = way(buffer), aside = out.getClockWise();
        for (int side = -3; side <= 2; side++) for (int up = 0; up <= 2; up++) for (int deep = 0; deep <= 1; deep++) {
            int o = (int) RIM + 2 + deep;
            put(stop, out.getStepX() * o + aside.getStepX() * side, up, out.getStepZ() * o + aside.getStepZ() * side, (Math.floorMod(side + up, 2) == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE).defaultBlockState());
        }
        feet();
    }

    /** What each lever stands on: gold where the buffer is, the lamp's glow where it goes next. */
    private void feet() {
        for (int h = 0; h < 4; h++) {
            BlockPos lever = lever(h);
            put(stop, lever.getX(), 0, lever.getZ(), (h == buffer ? Blocks.GOLD_BLOCK : h == nextBuffer ? Blocks.SHROOMLIGHT : Blocks.STRIPPED_SPRUCE_LOG).defaultBlockState());
            put(stop, lever.getX(), 1, lever.getZ(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.FACING, way(h)));
        }
    }

    /** The shunter's lamp, at the end of the track the buffer goes to next. */
    private void setLamp(int at) {
        takeUp(lamp);
        nextBuffer = at < 0 ? -1 : Math.floorMod(at, 4);
        if (!stop.isEmpty()) feet();
        if (at < 0) return;
        at = nextBuffer;
        playEnemySound(SoundEvents.NOTE_BLOCK_BELL.value(), 2f, 1.4f);
        Direction out = way(at), aside = out.getClockWise();
        int o = (int) RIM + 2, x = out.getStepX() * o + aside.getStepX() * 4, z = out.getStepZ() * o + aside.getStepZ() * 4;
        for (int up = 0; up <= 2; up++) put(lamp, x, up, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
        put(lamp, x, 3, z, Blocks.SHROOMLIGHT.defaultBlockState());
    }

    /** Where the shunter takes the buffer next. Round 1: any other track. Round 2: one on, with the clock. Round 3: a quarter to either side. */
    private int pickNext() {
        return Math.floorMod(buffer + switch (round()) {
            case 1 -> 1 + random.nextInt(3);
            case 2 -> 1;
            default -> random.nextBoolean() ? 1 : 3;
        }, 4);
    }

    /** The buffer goes to the lamp. In round 3 the lamp lights again at once, a quarter on. */
    private void rollOn() {
        if (nextBuffer < 0) return;
        Vec3 was = end(buffer);
        setBuffer(nextBuffer);
        setLamp(round() >= ROUNDS ? pickNext() : -1);
        playEnemySound(SoundEvents.MINECART_RIDING, 2f, 0.8f);
        if (level() instanceof ServerLevel server) {
            Vec3 now = end(buffer);
            server.sendParticles(ParticleTypes.POOF, was.x, was.y + 1.5, was.z, 30, 1.5, 1, 1.5, 0.02);
            server.sendParticles(ParticleTypes.WAX_ON, now.x, now.y + 1.5, now.z, 30, 1.8, 1.2, 1.8, 0.02);
        }
        // Set down where the table points, it would be a crash nobody earned. From round 2 the table is the engine's too, and it turns on.
        if (round() > 1 && heading == buffer && !again) {
            turnTable(heading + 1);
            before = heading;
        }
        // Nor does its whistle put the table there by chance.
        if (before == buffer) before = heading;
    }

    private Vec3 end(int track) {
        Direction out = way(track);
        return middle().add(out.getStepX() * (RIM + 2.5), 0, out.getStepZ() * (RIM + 2.5));
    }

    /** What a charge that is over does to the buffer, round by round. */
    private void chargeOver() {
        if (round() == 2) {
            setLamp(pickNext());
            rollDue = true;
        } else {
            // Round 1: only a crash lit the lamp. Round 3: it is always lit.
            rollOn();
        }
    }

    /** In round 3 the lamp is never dark: the spare waits there. */
    private void shunt() {
        if (isFreed() || round() < ROUNDS || nextBuffer >= 0 || getEnemyState() == EnemyState.BREAKING) return;
        setLamp(pickNext());
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        actions = 0;
        rollDue = again = false;
        dents = 0;
        if (begun) {
            // The lamp a crash lit in round 1 is kept: the buffer goes there now. In round 3 it starts across the table.
            if (round == ROUNDS) setBuffer(buffer + 2);
            else if (nextBuffer >= 0) setBuffer(nextBuffer);
            setLamp(round == ROUNDS ? pickNext() : -1);
        }
        // Only its very first charge happens to point at the buffer. Later it has turned away.
        if (round > 1) {
            turnTable(buffer + 1);
            before = heading;
        }
        if (round > 1 && begun) crew(round);
        next(40);
    }

    /** How many of its own may be about at once: one more than the party in round 2, two more in round 3. */
    private int crewCap() {
        return Math.max(1, foes().size()) + round() - 1;
    }

    /**
     * Who climbs down from the cab's far side when a round begins, by the track across from the buffer: Tokens, one more than
     * the party, less those still about. In round 3 a Deadlock with them, two for three players or more.
     */
    private void crew(int round) {
        int party = Math.max(1, foes().size()), tokens = Math.max(0, 1 + party - crew()), guns = round < ROUNDS ? 0 : party >= 3 ? 2 : 1;
        Direction out = way(buffer + 2), aside = out.getClockWise();
        for (int i = 0; i < tokens; i++) {
            double off = (i - (tokens - 1) / 2.0) * 4;
            climbDown(false, middle().add(out.getStepX() * 15 + aside.getStepX() * off, 0, out.getStepZ() * 15 + aside.getStepZ() * off));
        }
        for (int i = 0; i < guns; i++) {
            double off = i * 10 - 5;
            climbDown(true, middle().add(out.getStepX() * 19 + aside.getStepX() * off, 0, out.getStepZ() * 19 + aside.getStepZ() * off));
        }
    }

    private void climbDown(boolean gun, Vec3 at) {
        if (!(level() instanceof ServerLevel server)) return;
        KcEnemyEntity mate = gun ? EnemyEntities.DEADLOCK.get().create(server) : EnemyEntities.TOKEN.get().create(server);
        if (mate == null) return;
        mate.moveTo(at.x, at.y, at.z, yawOf(buffer), 0);
        getTags().forEach(mate::addTag);
        server.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.5, at.z, 10, 0.3, 0.4, 0.3, 0.03);
        server.addFreshEntity(mate);
        crew.add(mate);
    }

    /** For tests and the robot: those of its own that are still about. */
    public int crew() {
        crew.removeIf(token -> !token.isAlive());
        return crew.size();
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING) return;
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

    private Attack attackKind() {
        return Attack.values()[Math.min(entityData.get(DATA_ATTACK) & 0xFF, Attack.values().length - 1)];
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive()) return;
        if (!begun) {
            begun = true;
            entityData.set(DATA_MIDDLE, yard().middle().toVector3f());
            // Its first charge happens to point at the buffer.
            layRails();
            setBuffer(heading);
            if (nextOpensAt > 1 && opensAt == 0) opensAt = nextOpensAt;
            nextOpensAt = 0;
        }
        if (isFreed()) return;
        if (opensAt > 0 && getEnemyState() != EnemyState.SPAWNING) {
            int round = Math.min(ROUNDS, opensAt);
            opensAt = 0;
            if (round > round()) {
                prepare(1, round);
                startRound(round);
            }
        }
        shunt();
        burn();
        lampGlints();
        EnemyState state = getEnemyState();
        boolean running = state == EnemyState.ATTACK && attackKind() == Attack.CHARGE;
        if (!running && !entering() && state != EnemyState.STUNNED && state != EnemyState.BREAKING) turnTo(yawOf(heading), 9);
        if (state == EnemyState.TELEGRAPH && attackKind() == Attack.CHARGE) lockTelegraph(yawOf(heading), (float) GONE, middle().y);
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                home();
                if (ticks >= attackIn && foes().size() > 0) begin(choose());
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
                if (attackKind() == Attack.CHARGE) {
                    runs = heading;
                    left = false;
                    run.clear();
                    faceYaw(yawOf(runs));
                    playEnemySound(SoundEvents.MINECART_RIDING, 2.5f, 1.3f);
                }
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case CHARGE -> charge(ticks);
                    case STEAM -> {
                        if (ticks == 2) steam();
                        if (ticks >= 12) after(Attack.STEAM);
                    }
                    case CINDERS -> {
                        if (ticks == 2) cinders();
                        if (ticks >= 16) after(Attack.CINDERS);
                    }
                    case WHISTLE -> {
                        if (ticks == 2) whistle();
                        if (ticks >= 20) after(Attack.WHISTLE);
                    }
                }
            }
            case RECOVER -> {
                boolean there = home();
                // Dented, it smokes: it is coming back for the second buffer.
                if (again && ticks % 3 == 0 && level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 2.5, getZ(), 3, 1.2, 0.8, 1.2, 0.01);
                    server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 1.5, getZ(), 2, 1.6, 0.6, 1.6, 0.05);
                }
                if (ticks >= restFor && there) next(again ? AGAIN_IN : new int[] {70, 55, 45}[round() - 1]);
            }
            case STUNNED -> {
                if (ticks == 1) shove(0.4);
                if (ticks >= STUN_TICKS) {
                    chargeOver();
                    rest(30);
                }
            }
            case YANKED -> enter(EnemyState.STUNNED);
            default -> enter(EnemyState.IDLE);
        }
    }

    /** Back to the middle of the table. @return true once there */
    private boolean home() {
        return rush(middle(), 0.6);
    }

    private Attack choose() {
        if (again) {
            // Straight back for the second buffer, and its turn starts over from there.
            again = false;
            actions = 1;
            return Attack.CHARGE;
        }
        actions++;
        if (actions % 3 == 1) return Attack.CHARGE;
        if (round() > 1 && actions % 3 == 0 && before != heading) return Attack.WHISTLE;
        boolean close = foes().stream().anyMatch(foe -> foe.position().subtract(position()).horizontalDistance() < STEAM_LENGTH);
        return close ? Attack.STEAM : Attack.CINDERS;
    }

    private void begin(Attack attack) {
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        if (attack == Attack.CINDERS) {
            // In a party the coals are never for whoever stands nearest the gold lever, so somebody is always free to throw it.
            List<Vec3> at = new ArrayList<>();
            Vec3 gold = middle().add(lever(buffer).getX(), 0, lever(buffer).getZ());
            Player spared = foes().size() < 2 ? null : foes().stream().min(java.util.Comparator.comparingDouble(foe -> foe.position().subtract(gold).horizontalDistanceSqr())).orElse(null);
            for (Player foe : foes()) if (foe != spared) at.add(foe.position());
            float y = (float) middle().y;
            // Three in round 1, four in round 2, five in round 3. Those for nobody fall round about, further out each.
            float turn = random.nextFloat() * 360;
            for (int i = 0; i < coals(); i++) {
                Vec3 spot = i < at.size() ? at.get(i) : (at.isEmpty() ? middle() : at.get(0)).add(dirOfYaw(turn + i * 137).scale(4.5 + i));
                // Those never fall on the gold lever: it can always be thrown.
                if (i >= at.size() && spot.subtract(gold).horizontalDistance() < CINDER_RADIUS + 2) spot = spot.add(middle().subtract(gold).multiply(1, 0, 1).normalize().scale(CINDER_RADIUS + 2.5));
                entityData.set(CINDERS.get(i), new Vector3f((float) spot.x, y, (float) spot.z));
            }
        }
        lockTelegraph(yawOf(heading), attack == Attack.CHARGE ? (float) GONE : attack == Attack.STEAM ? STEAM_LENGTH : WHISTLE_RADIUS, middle().y);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attack.anim);
        playEnemySound((switch (attack) {
            case CHARGE -> KcSounds.WARN_LINE;
            case STEAM, WHISTLE -> KcSounds.WARN_BLAST;
            case CINDERS -> KcSounds.WARN_THROW;
        }).value(), 1.6f, 1f);
    }

    /**
     * From round 2 it turns the table a quarter itself after everything but its whistle, and past the buffer's track: it never
     * points itself at that. In round 2 the buffer then rolls on to the lamp, if a charge lit it.
     */
    private void after(Attack attack) {
        if (round() > 1 && attack != Attack.WHISTLE) turnTable(heading + (Math.floorMod(heading + 1, 4) == buffer ? 2 : 1));
        if (rollDue) {
            rollDue = false;
            rollOn();
        }
        rest(20);
    }

    private void charge(int ticks) {
        Vec3 dir = dirOfYaw(yawOf(runs));
        double out = position().subtract(middle()).dot(dir);
        if (!left) {
            setPos(position().add(dir.scale(CHARGE_SPEED)));
            for (Player player : level().players()) {
                Vec3 to = player.position().subtract(position());
                double ahead = to.dot(dir), aside = Math.abs(to.x * dir.z - to.z * dir.x);
                if (!isValidTarget(player) || ahead < -2.5 || ahead > 3.5 || aside > HALF_WIDE || Math.abs(to.y) > 3 || !run.add(player.getUUID())) continue;
                Vec3 off = new Vec3(dir.z, 0, -dir.x).scale(to.x * dir.z - to.z * dir.x >= 0 ? 1 : -1);
                strike(player, "charge", CHARGE_DAMAGE, off.scale(1.1).add(0, 0.45, 0));
            }
            if (level() instanceof ServerLevel server && ticks % 2 == 0) server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 4.5, getZ(), 2, 0.2, 0.2, 0.2, 0.01);
            sparks(dir, out, ticks);
            if (runs == buffer && out >= RIM - 2.2) {
                told = true;
                buffered++;
                playEnemySound(SoundEvents.ANVIL_LAND, 2.5f, 0.5f);
                playEnemySound(SoundEvents.IRON_GOLEM_DAMAGE, 2f, 0.6f);
                if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CLOUD, getX() + dir.x * 2.5, getY() + 1.5, getZ() + dir.z * 2.5, 40, 1.2, 1, 1.2, 0.1);
                if (round() >= ROUNDS && dents == 0) {
                    // Round 3: the first buffer only dents it. It goes to splinters, the spare stands at the lamp, and it comes straight back.
                    dents = 1;
                    again = true;
                    playEnemySound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 2.5f, 0.7f);
                    if (level() instanceof ServerLevel server) server.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Blocks.YELLOW_CONCRETE.defaultBlockState()), getX() + dir.x * 4, getY() + 1.5, getZ() + dir.z * 4, 80, 2, 1.2, 2, 0.2);
                    rollOn();
                    rest(REEL);
                    return;
                }
                // Into the buffer: the plough buckles and the firebox door hangs open.
                dents = 0;
                enter(EnemyState.STUNNED);
                if (round() == 1) setLamp(pickNext());
            } else if (out >= GONE) {
                left = true;
                sheds++;
                playEnemySound(SoundEvents.FIRE_EXTINGUISH, 1.5f, 0.6f);
            }
            return;
        }
        // Out of the shed again, the way it went, and sooner at it than before.
        Vec3 back = middle().add(dir.scale(RIM));
        if (out > RIM) setPos(position().add(back.subtract(position()).normalize().scale(0.9)));
        else {
            // From round 2 somebody has climbed on in the shed, if there is room for one more.
            if (round() > 1 && crew() < crewCap()) {
                Vec3 aside = new Vec3(-dir.z, 0, dir.x).scale(random.nextBoolean() ? 4 : -4);
                climbDown(false, middle().add(dir.scale(RIM - 6)).add(aside));
            }
            chargeOver();
            rest(0);
            attackIn = 25;
        }
    }

    /**
     * From round 2 the rail throws sparks to both sides while it runs: every fifth of a second in round 2, a little oftener in
     * round 3. Only over the middle of the table. The charge's two seconds of warning are theirs too: they leave from the white strip.
     */
    private void sparks(Vec3 dir, double out, int ticks) {
        if (round() < 2 || out < SPARKS_FROM || out > SPARKS_TO || ticks % (round() >= ROUNDS ? 3 : 4) != 0 || !(level() instanceof ServerLevel server)) return;
        Vec3 side = new Vec3(-dir.z, 0, dir.x), from = middle().add(dir.scale(out)).add(0, 1, 0);
        for (int way = -1; way <= 1; way += 2) {
            com.killclaude.enemy.EnemyProjectiles.spawn(server, this, from.add(side.scale(way * (HALF_WIDE + 0.4))), side.scale(way), 6, com.killclaude.combat.ProjectileColor.ORANGE, SPARK_DAMAGE, KcIds.id("express_sparks"), 50);
        }
    }

    /** The lamp is seen from across the yard, and so is the lever under it. */
    private void lampGlints() {
        if (nextBuffer < 0 || tickCount % 10 != 0 || !(level() instanceof ServerLevel server)) return;
        Direction out = way(nextBuffer), aside = out.getClockWise();
        Vec3 at = middle().add(out.getStepX() * (RIM + 2) + aside.getStepX() * 4 + 0.5, 4.2, out.getStepZ() * (RIM + 2) + aside.getStepZ() * 4 + 0.5);
        server.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 3, 0.15, 0.6, 0.15, 0.01);
        BlockPos lever = lever(nextBuffer);
        server.sendParticles(ParticleTypes.WAX_ON, middle().x + lever.getX() + 0.5, middle().y + 1.6, middle().z + lever.getZ() + 0.5, 2, 0.25, 0.3, 0.25, 0);
    }

    private void steam() {
        for (int side = -1; side <= 1; side += 2) {
            Vec3 out = dirOfYaw(getYRot() + 90 * side);
            double cos = Math.cos(Math.toRadians(STEAM_HALF));
            for (Player player : level().players()) {
                Vec3 rel = player.position().subtract(position()).multiply(1, 0, 1);
                double far = rel.length();
                if (!isValidTarget(player) || far > STEAM_LENGTH || far < 0.1 || rel.scale(1 / far).dot(out) < cos || Math.abs(player.getY() - getY()) > 2.5) continue;
                strike(player, "steam", STEAM_DAMAGE, out.scale(0.7).add(0, 0.25, 0));
            }
            if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CLOUD, getX() + out.x * 4, getY() + 1, getZ() + out.z * 4, 40, 1.6, 0.5, 1.6, 0.08);
        }
        playEnemySound(SoundEvents.FIRE_EXTINGUISH, 1.8f, 0.7f);
    }

    /** Coals at once: three, four, five by round. */
    private int coals() {
        return Math.min(MOST_CINDERS, 2 + round());
    }

    private List<Vec3> spots() {
        return CINDERS.subList(0, coals()).stream().map(spot -> new Vec3(entityData.get(spot))).toList();
    }

    private void cinders() {
        burning.clear();
        burning.addAll(spots());
        burnsFor = CINDERS_BURN;
        scorch();
        playEnemySound(SoundEvents.FIRECHARGE_USE, 1.6f, 0.7f);
    }

    /** Coals lie where they fell and burn whoever stands in them, once a second. */
    private void burn() {
        if (burnsFor <= 0) return;
        burnsFor--;
        if (level() instanceof ServerLevel server && burnsFor % 4 == 0) for (Vec3 at : burning) server.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.2, at.z, 6, CINDER_RADIUS * 0.5, 0.1, CINDER_RADIUS * 0.5, 0.01);
        if (burnsFor % 20 == 0 && burnsFor > 0) scorch();
    }

    private void scorch() {
        for (Vec3 at : burning) for (Player player : level().players()) {
            if (!isValidTarget(player) || player.position().subtract(at).horizontalDistance() > CINDER_RADIUS + 0.3 || Math.abs(player.getY() - at.y) > 2.5) continue;
            strike(player, "cinders", CINDER_DAMAGE, new Vec3(0, 0.3, 0));
        }
    }

    /** Every lever jumps back to where it was a turn ago. */
    private void whistle() {
        playEnemySound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 3f, 1.9f);
        playEnemySound(SoundEvents.NOTE_BLOCK_FLUTE.value(), 3f, 1.6f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 5, getZ(), 30, 0.3, 1, 0.3, 0.1);
        if (before != heading) turnTable(before);
    }

    private void strike(Player player, String what, float damage, Vec3 push) {
        Combat.api().damage(DamageEvent.of(this, player, KcIds.id("express_" + what), DamageEvent.Kind.AREA, damage).knockback(push));
    }

    // ---------------------------------------------------------------- free

    @Override
    protected void tickFreed(int ticks) {
        if (ticks == 1) {
            burnsFor = 0;
            takeUp(lamp);
            takeUp(stop);
            takeUp(rails);
            yard().done();
            for (KcEnemyEntity token : crew) if (token.isAlive()) token.discard();
            crew.clear();
        }
        // Home, and then round to whoever freed it: the Keeper climbs out on their side.
        if (ticks > 1 && home() && ticks < keeperOutAt()) {
            Player near = level().getNearestPlayer(this, 64);
            if (near != null) turnTo(yawOf(near.getX() - getX(), near.getZ() - getZ()), 9);
        }
        super.tickFreed(ticks);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && begun) {
            takeUp(lamp);
            takeUp(stop);
            takeUp(rails);
        }
        // Gone for good, its own go with it: a fight that was lost leaves nobody on the table.
        if (!level().isClientSide && reason.shouldDestroy()) {
            for (KcEnemyEntity mate : crew) if (mate.isAlive()) mate.discard();
            crew.clear();
        }
        super.remove(reason);
    }

    /** Busier than a branch boss's, as every last boss's is (BOSSES §1b). The gate first: a wall that goes round, like its own. */
    @Override
    protected @Nullable Barrage.Kit barrageKit() {
        return Barrage.Kit.of(Barrage.Pattern.GATES, Barrage.Pattern.FANS, Barrage.Pattern.SPIRAL, Barrage.Pattern.RINGS).pace(0.75);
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
    protected double keeperSteps() {
        return 4.5;
    }

    /** Until it worked once the hint is the plain one, at once. */
    @Override
    public int firstHintAfter() {
        return told ? 900 : 400;
    }

    // ---------------------------------------------------------------- what clients see

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack kind = attackKind();
        float progress = telegraphProgress(partialTick), y = telegraphFloorY();
        boolean flash = FloorMarks.flashes(kind.telegraph - clientTelegraphTicks(partialTick));
        Vec3 here = new Vec3(getX(), y, getZ());
        return switch (kind) {
            case CHARGE -> List.of(Mark.line(here, aimYaw(), telegraphLength(), (float) HALF_WIDE, progress, flash, 0));
            case STEAM -> List.of(Mark.fan(here, getYRot() + 90, STEAM_LENGTH, STEAM_HALF, progress, flash), Mark.fan(here, getYRot() - 90, STEAM_LENGTH, STEAM_HALF, progress, flash));
            case CINDERS -> spots().stream().map(at -> Mark.disc(new Vec3(at.x, y, at.z), CINDER_RADIUS, progress, flash, 0)).toList();
            case WHISTLE -> List.of(Mark.ring(here, WHISTLE_RADIUS - 1.5f, WHISTLE_RADIUS, progress, flash));
        };
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
        builder.define(DATA_MIDDLE, new Vector3f());
        builder.define(DATA_CINDER_A, new Vector3f());
        builder.define(DATA_CINDER_B, new Vector3f());
        builder.define(DATA_CINDER_C, new Vector3f());
        builder.define(DATA_CINDER_D, new Vector3f());
        builder.define(DATA_CINDER_E, new Vector3f());
    }

    @Override
    protected String attackName() {
        return attackKind().anim;
    }

    @Override
    protected List<String> attackNames() {
        return List.of("charge", "steam", "cinders", "whistle");
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }
}
