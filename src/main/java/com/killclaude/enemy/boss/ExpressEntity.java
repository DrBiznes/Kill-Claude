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
 *   <li>Round 2: it turns the table a quarter after every attack, and its whistle throws the levers back.</li>
 *   <li>Round 3: the buffer is moved from track to track, and a lamp shows where it goes next.</li>
 * </ul>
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
    private static final int CINDERS_BURN = 100, SHUNT_EVERY = 300, SHUNT_WARNS = 120;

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

    private @Nullable ExamYard yard;
    private boolean begun;
    /** Where the table points, where it pointed a turn ago, where the buffer stands and where it goes next: 0 north, 1 east, 2 south, 3 west. */
    private int heading, before, buffer, nextBuffer = -1;
    private int attackIn = 50, restFor, actions, shuntIn;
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
    /** The Tokens that came between rounds: they go when it is free. */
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
        for (int h = 0; h < 4; h++) {
            BlockPos lever = lever(h);
            put(stop, lever.getX(), 0, lever.getZ(), (h == buffer ? Blocks.GOLD_BLOCK : Blocks.STRIPPED_SPRUCE_LOG).defaultBlockState());
            put(stop, lever.getX(), 1, lever.getZ(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.FACING, way(h)));
        }
    }

    /** The shunter's lamp, at the end of the track the buffer goes to next. */
    private void setLamp(int at) {
        takeUp(lamp);
        nextBuffer = at;
        if (at < 0) return;
        Direction out = way(at), aside = out.getClockWise();
        int o = (int) RIM + 2, x = out.getStepX() * o + aside.getStepX() * 4, z = out.getStepZ() * o + aside.getStepZ() * 4;
        for (int up = 0; up <= 2; up++) put(lamp, x, up, z, Blocks.DARK_OAK_FENCE.defaultBlockState());
        put(lamp, x, 3, z, Blocks.SHROOMLIGHT.defaultBlockState());
    }

    private void shunt() {
        if (round() < ROUNDS || isFreed()) return;
        if (--shuntIn == SHUNT_WARNS) setLamp((buffer + 1 + random.nextInt(3)) % 4);
        // Never out from under it, and never while it is on its way there.
        boolean busy = getEnemyState() == EnemyState.STUNNED || getEnemyState() == EnemyState.BREAKING || getEnemyState() == EnemyState.ATTACK && attackKind() == Attack.CHARGE;
        if (shuntIn > 0 || busy || nextBuffer < 0) return;
        setBuffer(nextBuffer);
        setLamp(-1);
        shuntIn = SHUNT_EVERY;
        playEnemySound(SoundEvents.MINECART_RIDING, 2f, 0.8f);
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        actions = 0;
        shuntIn = SHUNT_EVERY;
        // Only its very first charge happens to point at the buffer. Later it has turned away, and in round 3 the buffer has moved as well.
        if (round == ROUNDS && begun) {
            setBuffer(buffer + 2);
            setLamp(-1);
        }
        if (round > 1) turnTable(buffer + 1);
        if (round > 1 && begun) crew(foes().size() > 1 ? 2 : 1);
        next(40);
    }

    /** One Token between rounds, two for a party (README §4): they climb down from the cab's far side, by the track with no buffer. */
    private void crew(int many) {
        if (!(level() instanceof ServerLevel server)) return;
        crew.removeIf(token -> !token.isAlive());
        Direction out = way(buffer + 2), aside = out.getClockWise();
        for (int i = 0; i < many; i++) {
            KcEnemyEntity token = EnemyEntities.TOKEN.get().create(server);
            if (token == null) continue;
            Vec3 at = middle().add(out.getStepX() * 15 + aside.getStepX() * (i * 6 - 3), 0, out.getStepZ() * 15 + aside.getStepZ() * (i * 6 - 3));
            token.moveTo(at.x, at.y, at.z, yawOf(buffer), 0);
            getTags().forEach(token::addTag);
            server.addFreshEntity(token);
            crew.add(token);
        }
    }

    /** For tests and the robot: Tokens of its own that are still about. */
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
        }
        if (isFreed()) return;
        shunt();
        burn();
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
                if (ticks >= restFor && there) next(new int[] {70, 55, 45}[round() - 1]);
            }
            case STUNNED -> {
                if (ticks == 1) shove(0.4);
                if (ticks >= STUN_TICKS) rest(30);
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
            for (int i = 0; i < 3; i++) {
                Vec3 spot = i < at.size() ? at.get(i) : (at.isEmpty() ? middle() : at.get(0)).add(dirOfYaw(random.nextFloat() * 360).scale(4.5 + i));
                entityData.set(List.of(DATA_CINDER_A, DATA_CINDER_B, DATA_CINDER_C).get(i), new Vector3f((float) spot.x, y, (float) spot.z));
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

    /** From round 2 it turns the table a quarter itself after everything but its whistle. */
    private void after(Attack attack) {
        if (round() > 1 && attack != Attack.WHISTLE) turnTable(heading + 1);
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
            if (runs == buffer && out >= RIM - 2.2) {
                // Into the buffer: the plough buckles and the firebox door hangs open.
                told = true;
                buffered++;
                playEnemySound(SoundEvents.ANVIL_LAND, 2.5f, 0.5f);
                playEnemySound(SoundEvents.IRON_GOLEM_DAMAGE, 2f, 0.6f);
                if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CLOUD, getX() + dir.x * 2.5, getY() + 1.5, getZ() + dir.z * 2.5, 40, 1.2, 1, 1.2, 0.1);
                enter(EnemyState.STUNNED);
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
            rest(0);
            attackIn = 25;
        }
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

    private List<Vec3> spots() {
        return List.of(new Vec3(entityData.get(DATA_CINDER_A)), new Vec3(entityData.get(DATA_CINDER_B)), new Vec3(entityData.get(DATA_CINDER_C)));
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
