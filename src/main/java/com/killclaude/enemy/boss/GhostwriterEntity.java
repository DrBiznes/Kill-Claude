package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.enemy.PatchEntity;
import com.killclaude.rooms.content.fine_print.PaperBlocks;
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
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Ghostwriter, The Fine Print's final boss (docs/layers/fine_print/GHOSTWRITER.md): an old hand press that somebody set to
 * <i>The end</i> and locked. The court is two half pages with a red crease between them, and it sits on one.
 *
 * <p><b>What it stamps stays, and then it turns the page.</b> Its capitals are blocks of type that stay lying where somebody stood.
 * After two attacks it turns the page: every letter, every puddle and everybody on the floor lands at the mirrored place on the other
 * half. A letter that comes down on the press knocks its plate open. So you choose where it stamps: stand where the press would
 * land, step off, and wait for the page.
 *
 * <ul>
 *   <li>Round 1: it sits still. The first letter it prints lands beside it by itself, to show how.</li>
 *   <li>Round 2: it rolls along its rail between attacks. A lamp on the rail shows where it will take the page.</li>
 *   <li>Round 3: the crease turns by a quarter after each page, and the press goes round with it.</li>
 * </ul>
 *
 * It uses nothing of the map but the floor it is given ({@link ExamYard}), and puts back every block it changed.
 */
public class GhostwriterEntity extends FinalBossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 160;
    public static final int STUN_TICKS = 150;

    /** A letter is this wide and deep, and this high. */
    public static final int SIZE = TypeCase.SIZE, HIGH = 2;
    /** More letters than this, and the oldest crumbles. */
    public static final int MOST = 8;
    /** How far from the crease it sits, and how far apart the stops on its rail are. */
    public static final double OUT = 13, STOP = 10;
    private static final int STOPS = 3, RAIL = 12;
    /** Half its footprint: a letter that reaches into it lands on it. */
    private static final double HALF = 2.0;
    private static final double ROLL = 0.4;

    private static final float CAPITAL_DAMAGE = 5, ROLLER_DAMAGE = 4, PAGE_DAMAGE = 4;
    /** Ticks a page takes to go over. */
    public static final int FLIGHT = 12;
    /** How high what flies over gets, at most. */
    public static final double ARC = 9;
    private static final int TURN_TICKS = 30, HEAVE = 10;
    /** Blocks a tick. */
    public static final double ROLLER_SPEED = 1.1;
    /** Feet this high over the floor are over the roller. Behind a letter it is lifted for this many blocks. */
    private static final double KNEE = 0.75, SHELTER = 4;
    private static final int DISCS = 5;
    private static final double DEMO = 5;
    /** Ticks it waits before an attack, by round. */
    private static final int[] GAP = {30, 24, 18};

    public enum Attack {
        CAPITAL("capital", 24),
        ROLLER("roller", 22),
        STOPS("stops", 20),
        PAGE("page", 40);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /**
     * A block of type on the floor. @param x its lowest corner, in blocks from the middle as {@link ExamYard} counts them
     *
     * @param face where its top is cream, {@link TypeCase}
     */
    public record Letter(int x, int z, int face) {}

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(GhostwriterEntity.class, EntityDataSerializers.BYTE);
    /** How often the crease has turned by a quarter, 0 to 3. At 0 it runs along z and the press sits in the east. */
    private static final EntityDataAccessor<Byte> DATA_QUARTER = SynchedEntityData.defineId(GhostwriterEntity.class, EntityDataSerializers.BYTE);
    /** The roller: bit 0 for the half it runs over, bit 1 for which way. */
    private static final EntityDataAccessor<Byte> DATA_ROLL = SynchedEntityData.defineId(GhostwriterEntity.class, EntityDataSerializers.BYTE);
    /** The squares that are white just now: where capitals come down, or where letters land. */
    private static final EntityDataAccessor<CompoundTag> DATA_SQUARES = SynchedEntityData.defineId(GhostwriterEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Vector3f> DATA_MIDDLE = SynchedEntityData.defineId(GhostwriterEntity.class, EntityDataSerializers.VECTOR3);
    /** The words stand over it. */
    private static final EntityDataAccessor<Boolean> DATA_CUE = SynchedEntityData.defineId(GhostwriterEntity.class, EntityDataSerializers.BOOLEAN);
    /** Enough letters are on course for it. */
    private static final EntityDataAccessor<Boolean> DATA_COURSE = SynchedEntityData.defineId(GhostwriterEntity.class, EntityDataSerializers.BOOLEAN);

    private static final int[][] ACROSS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

    private @Nullable ExamYard yard;
    private boolean begun;
    /** What was there before it changed a block. */
    private final Map<BlockPos, BlockState> before = new HashMap<>();
    private final List<Letter> letters = new ArrayList<>();
    private final List<Letter> printing = new ArrayList<>();
    private final List<PatchEntity> puddles = new ArrayList<>();
    private final Set<UUID> riders = new HashSet<>(), rolled = new HashSet<>();

    /** Where it is on its rail, where it is going, and where it will take the next page. */
    private int stop = 1, heading = 1, pageStop = 1;
    private int cycle, step, wait, restFor, party = 1;
    private boolean inked, taught, told, opened;
    private int rollSide = 1, rollDir = 1;
    private String word = TypeCase.WORDS.getFirst();
    private int set;
    private @Nullable Attack only;

    public GhostwriterEntity(EntityType<? extends GhostwriterEntity> type, Level level) {
        super(type, level);
    }

    public void setYard(ExamYard yard) {
        this.yard = yard;
    }

    private ExamYard yard() {
        if (yard == null) yard = ExamYard.none(new Vec3(getX(), floorBelow(), getZ()));
        return yard;
    }

    // ---------------------------------------------------------------- the two half pages

    public int quarter() {
        return entityData.get(DATA_QUARTER);
    }

    /** Whether a turn of the page changes x: the crease runs along z. */
    public boolean overX() {
        return quarter() % 2 == 0;
    }

    private static Vec3 across(int quarter) {
        return new Vec3(ACROSS[quarter & 3][0], 0, ACROSS[quarter & 3][1]);
    }

    /** From the crease to where it sits, one block long. */
    public Vec3 across() {
        return across(quarter());
    }

    /** Along the crease, and along its rail. */
    public Vec3 along() {
        return across(quarter() + 1);
    }

    /** How far the middle lies from the corner of its block: 0, or a half. */
    private double fx() {
        return middle().x - Math.floor(middle().x);
    }

    private double fz() {
        return middle().z - Math.floor(middle().z);
    }

    /** From the middle of the floor. */
    private Vec3 local(Vec3 world) {
        return new Vec3(world.x - middle().x, 0, world.z - middle().z);
    }

    private Vec3 world(Vec3 local) {
        return middle().add(local.x, 0, local.z);
    }

    /** Where this lands when the page turns. */
    public Vec3 mirrored(Vec3 local) {
        return overX() ? new Vec3(-local.x, local.y, local.z) : new Vec3(local.x, local.y, -local.z);
    }

    public Letter mirrored(Letter letter) {
        int face = TypeCase.mirrored(letter.face, overX());
        if (overX()) return new Letter((int) Math.round(2 * fx()) - SIZE - letter.x, letter.z, face);
        return new Letter(letter.x, (int) Math.round(2 * fz()) - SIZE - letter.z, face);
    }

    /** Where it stands at a stop of its rail, from the middle. */
    private Vec3 home(int quarter, int stop) {
        return across(quarter).scale(OUT).add(across(quarter + 1).scale((stop - 1) * STOP));
    }

    /** The place that lands on it at the next page: stand here for a capital. In the world. */
    public Vec3 landsOnIt() {
        return world(mirrored(home(quarter(), pageStop)));
    }

    private boolean onIt(Letter letter, Vec3 it) {
        double x0 = letter.x - fx(), z0 = letter.z - fz();
        return x0 < it.x + HALF && x0 + SIZE > it.x - HALF && z0 < it.z + HALF && z0 + SIZE > it.z - HALF;
    }

    private boolean within(Letter letter, Vec3 local, double margin) {
        double x0 = letter.x - fx(), z0 = letter.z - fz();
        return local.x > x0 - margin && local.x < x0 + SIZE + margin && local.z > z0 - margin && local.z < z0 + SIZE + margin;
    }

    private static boolean overlap(Letter a, Letter b) {
        return a.x < b.x + SIZE && b.x < a.x + SIZE && a.z < b.z + SIZE && b.z < a.z + SIZE;
    }

    private boolean onCourt(int x, int z) {
        return Math.hypot(x + 0.5 - fx(), z + 0.5 - fz()) <= yard().radius() - 0.5 && !yard().get(x, -1, z).isAir();
    }

    private boolean onCourt(Vec3 local) {
        return local.horizontalDistance() <= yard().radius();
    }

    // ---------------------------------------------------------------- blocks

    private void put(int x, int y, int z, BlockState state) {
        BlockState there = yard().get(x, y, z);
        if (there == state) return;
        before.putIfAbsent(new BlockPos(x, y, z), there);
        yard().set(x, y, z, state);
    }

    private void back(int x, int y, int z) {
        BlockState was = before.remove(new BlockPos(x, y, z));
        if (was != null) yard().set(x, y, z, was);
    }

    /** The crease, the rail and its lamps go into the floor itself, so it stays flat. */
    private void layFloor(boolean lit) {
        takeFloor();
        int r = (int) Math.ceil(yard().radius());
        boolean overX = overX();
        int off = (int) Math.round(2 * (overX ? fx() : fz()));
        BlockState crease = PaperBlocks.crease(overX ? Direction.Axis.Z : Direction.Axis.X, lit);
        for (int k = -r; k <= r; k++) {
            // One block wide where the middle is the middle of a block, two where it is a corner.
            for (int c = off - 1; c <= 0; c++) {
                int x = overX ? c : k, z = overX ? k : c;
                if (onCourt(x, z)) put(x, -1, z, crease);
            }
        }
        for (int a = -RAIL; a <= RAIL; a++) {
            Vec3 at = across().scale(OUT).add(along().scale(a));
            int x = Mth.floor(at.x + fx()), z = Mth.floor(at.z + fz());
            if (!onCourt(x, z)) continue;
            boolean isStop = a % (int) STOP == 0;
            boolean next = isStop && a / (int) STOP + 1 == pageStop;
            put(x, -1, z, (!isStop ? Blocks.DARK_OAK_PLANKS : next ? PaperBlocks.SHADE.get() : PaperBlocks.CARD_PALE.get()).defaultBlockState());
        }
    }

    private void takeFloor() {
        for (BlockPos at : List.copyOf(before.keySet())) if (at.getY() < 0) back(at.getX(), at.getY(), at.getZ());
    }

    private static final BlockState TYPE = PaperBlocks.CARD_BLACK.get().defaultBlockState(), FACE = PaperBlocks.PAGE.get().defaultBlockState();

    private void print(Letter letter) {
        for (int x = 0; x < SIZE; x++) for (int z = 0; z < SIZE; z++) {
            for (int y = 0; y < HIGH - 1; y++) put(letter.x + x, y, letter.z + z, TYPE);
            put(letter.x + x, HIGH - 1, letter.z + z, TypeCase.has(letter.face, x, z) ? FACE : TYPE);
        }
    }

    private void lift(Letter letter) {
        for (int x = 0; x < SIZE; x++) for (int z = 0; z < SIZE; z++) for (int y = 0; y < HIGH; y++) back(letter.x + x, y, letter.z + z);
    }

    private Vec3 centre(Letter letter) {
        return world(new Vec3(letter.x - fx() + SIZE / 2.0, 0, letter.z - fz() + SIZE / 2.0));
    }

    private void crumble(Letter letter) {
        lift(letter);
        letters.remove(letter);
        dust(centre(letter), 60);
        Vec3 at = centre(letter);
        level().playSound(null, at.x, at.y, at.z, SoundEvents.DECORATED_POT_SHATTER, getSoundSource(), 1.6f, 0.7f);
    }

    private void dust(Vec3 at, int many) {
        if (level() instanceof ServerLevel server) server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, TYPE), at.x, at.y + 1, at.z, many, 1.2, 0.7, 1.2, 0.1);
    }

    private void clearAll() {
        List.copyOf(letters).forEach(this::lift);
        letters.clear();
        printing.clear();
        puddles.forEach(PatchEntity::discard);
        puddles.clear();
        for (BlockPos at : List.copyOf(before.keySet())) back(at.getX(), at.getY(), at.getZ());
        squares(List.of());
    }

    private void squares(List<Letter> shown) {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("x", shown.stream().mapToInt(Letter::x).toArray());
        tag.putIntArray("z", shown.stream().mapToInt(Letter::z).toArray());
        tag.putIntArray("face", shown.stream().mapToInt(Letter::face).toArray());
        entityData.set(DATA_SQUARES, tag);
    }

    /** The squares that are white just now, or in flight. On both sides. */
    public List<Letter> squares() {
        CompoundTag tag = entityData.get(DATA_SQUARES);
        int[] x = tag.getIntArray("x"), z = tag.getIntArray("z"), face = tag.getIntArray("face");
        List<Letter> out = new ArrayList<>();
        for (int i = 0; i < x.length && i < z.length && i < face.length; i++) out.add(new Letter(x[i], z[i], face[i]));
        return out;
    }

    // ---------------------------------------------------------------- the fight

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive()) return;
        if (!begun) {
            begun = true;
            entityData.set(DATA_MIDDLE, yard().middle().toVector3f());
            word = TypeCase.WORDS.get(random.nextInt(TypeCase.WORDS.size()));
        }
        // What it rolls over is in its way no longer.
        Vec3 here = local(position());
        for (Letter letter : List.copyOf(letters)) if (onIt(letter, here)) crumble(letter);
        puddles.removeIf(puddle -> !puddle.isAlive());
        EnemyState state = getEnemyState();
        if (state != EnemyState.SPAWNING && state != EnemyState.FREED && !isDown() && state != EnemyState.BREAKING && tickCount % 10 == 0) shove(0);
    }

    @Override
    protected void startRound(int round) {
        if (before.isEmpty()) layFloor(false);
        if (round == 1) {
            stop = 1;
            moveTo(world(home(quarter(), stop)));
        }
        entityData.set(DATA_CUE, !told);
        cycle = 0;
        newCycle(40);
    }

    /** Two attacks and a page. In round 3 the crease turns first. */
    private void newCycle(int pause) {
        step = 0;
        opened = false;
        party = Math.max(party, foes().size());
        int at = stop, way = heading;
        if (round() >= 2) {
            for (int i = 0; i < 2; i++) {
                if (at + way < 0 || at + way >= STOPS) way = -way;
                at += way;
            }
        }
        pageStop = at;
        if (round() >= ROUNDS && (cycle > 0 || quarter() == 0)) {
            cycle++;
            wait = pause;
            takeFloor();
            playEnemySound(SoundEvents.BOOK_PAGE_TURN, 3f, 0.5f);
            enter(EnemyState.AIM);
            return;
        }
        cycle++;
        layFloor(false);
        pause(pause);
    }

    private void pause(int ticks) {
        wait = ticks;
        enter(EnemyState.MOVE);
    }

    private void rest(int ticks) {
        restFor = ticks;
        enter(EnemyState.RECOVER);
    }

    private void advance() {
        if (round() < 2) return;
        if (stop + heading < 0 || stop + heading >= STOPS) heading = -heading;
        stop += heading;
    }

    /** How many letters have to land on it at once. */
    public int need() {
        return party >= 3 ? 2 : 1;
    }

    @Override
    public void forceDown() {
        switch (getEnemyState()) {
            case IDLE, MOVE, AIM, TELEGRAPH, ATTACK, RECOVER -> {
                if (getEnemyState() == EnemyState.ATTACK && attack() == Attack.PAGE) land();
                if (getEnemyState() == EnemyState.AIM) entityData.set(DATA_QUARTER, (byte) (quarter() + 1 & 3));
                open();
            }
            default -> {}
        }
    }

    private void open() {
        told = true;
        opened = true;
        entityData.set(DATA_CUE, false);
        entityData.set(DATA_COURSE, false);
        squares(List.of());
        layFloor(false);
        playEnemySound(SoundEvents.ANVIL_LAND, 2f, 0.6f);
        playEnemySound(SoundEvents.BELL_BLOCK, 3f, 0.7f);
        enter(EnemyState.YANKED);
    }

    public Attack attack() {
        int i = entityData.get(DATA_ATTACK) & 0xFF;
        return i < Attack.values().length ? Attack.values()[i] : Attack.CAPITAL;
    }

    private void begin(Attack attack) {
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        lockTelegraph(0, 0, middle().y);
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attack.anim);
        playEnemySound((switch (attack) {
            case CAPITAL -> KcSounds.WARN_SLAM;
            case ROLLER -> KcSounds.WARN_LINE;
            case STOPS -> KcSounds.WARN_THROW;
            case PAGE -> KcSounds.WARN_BLAST;
        }).value(), 1.8f, 1f);
    }

    /** What comes at this step of the cycle. */
    private void stepOn() {
        if (target == null) return;
        if (step >= 2) {
            beginPage();
            return;
        }
        boolean demo = round() == 1 && !taught;
        boolean capital = demo || (step == 0) == (cycle % 2 == 1);
        Attack attack = only != null ? only : capital ? Attack.CAPITAL : inked ? Attack.STOPS : Attack.ROLLER;
        if (attack != Attack.CAPITAL) inked = !inked;
        switch (attack) {
            case CAPITAL -> beginCapital(demo);
            case ROLLER -> beginRoller();
            default -> beginStops();
        }
        // The page comes straight after the letter that shows how.
        if (demo) step = 1;
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) startRound(round());
            }
            case MOVE -> {
                boolean there = glide(world(home(quarter(), stop)), ROLL);
                turnTo(yawOf(-across().x, -across().z), 6);
                if (there && --wait <= 0) stepOn();
            }
            case AIM -> turnCrease(ticks);
            case TELEGRAPH -> {
                if (attack() == Attack.PAGE && ticks % 10 == 1) playEnemySound(SoundEvents.NOTE_BLOCK_HAT.value(), 2f, 0.6f + ticks / 60f);
                if (ticks < telegraphDuration()) return;
                rolled.clear();
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attack().anim);
            }
            case ATTACK -> {
                switch (attack()) {
                    case CAPITAL -> {
                        if (ticks == 2) stamp();
                        if (ticks >= 12) rest(20);
                    }
                    case ROLLER -> {
                        roll(ticks);
                        if (ROLLER_SPEED * ticks > 2 * yard().radius()) rest(10);
                    }
                    case STOPS -> {
                        if (ticks >= 8) rest(24);
                    }
                    case PAGE -> {
                        if (ticks == 1) liftOff();
                        if (ticks >= FLIGHT) {
                            int hits = land();
                            taught = true;
                            if (hits >= need()) open();
                            else rest(24);
                        }
                    }
                }
            }
            case RECOVER -> {
                if (ticks < restFor) return;
                if (attack() == Attack.PAGE) {
                    newCycle(GAP[round() - 1]);
                    return;
                }
                step++;
                advance();
                pause(GAP[round() - 1]);
            }
            case YANKED -> {
                if (ticks >= HEAVE) enter(EnemyState.STUNNED);
            }
            case STUNNED -> {
                if (ticks >= STUN_TICKS) newCycle(30);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    // ---------------------------------------------------------------- the crease turns

    /** The red line sweeps round by a quarter, and the press goes with it on its half. */
    private void turnCrease(int ticks) {
        double share = Mth.clamp(ticks / (double) TURN_TICKS, 0, 1);
        double angle = (quarter() + share * share * (3 - 2 * share)) * Math.PI / 2;
        Vec3 out = new Vec3(Math.cos(angle), 0, Math.sin(angle)), side = new Vec3(-out.z, 0, out.x);
        Vec3 to = world(out.scale(OUT).add(side.scale((stop - 1) * STOP)));
        setPos(to.x, middle().y, to.z);
        turnTo(yawOf(-out.x, -out.z), 12);
        if (level() instanceof ServerLevel server) {
            double r = yard().radius();
            for (double a = -r; a <= r; a += 1.5) {
                Vec3 at = world(side.scale(a));
                server.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.15, at.z, 1, 0.1, 0, 0.1, 0);
            }
        }
        if (ticks < TURN_TICKS) return;
        entityData.set(DATA_QUARTER, (byte) (quarter() + 1 & 3));
        layFloor(false);
        playEnemySound(SoundEvents.WOODEN_TRAPDOOR_CLOSE, 2.5f, 0.6f);
        pause(wait);
    }

    // ---------------------------------------------------------------- capital

    /** A letter with this place in its middle, moved until it lies on one half of the court, or null where it would lie on the press. */
    private @Nullable Letter letterAt(Vec3 local) {
        int x = (int) Math.round(local.x + fx() - SIZE / 2.0), z = (int) Math.round(local.z + fz() - SIZE / 2.0);
        // Never across the crease: it would land on itself.
        int off = (int) Math.round(2 * (overX() ? fx() : fz()));
        int k = overX() ? x : z;
        if (2 * k < off && 2 * (k + SIZE) > off) k = (overX() ? local.x : local.z) >= 0 ? (off + 1) / 2 : off / 2 - SIZE;
        if (overX()) x = k;
        else z = k;
        for (int tries = 0; tries < 12; tries++) {
            boolean in = true;
            for (int dx = 0; dx < SIZE; dx += SIZE - 1) for (int dz = 0; dz < SIZE; dz += SIZE - 1) in &= Math.hypot(x + dx + 0.5 - fx(), z + dz + 0.5 - fz()) <= yard().radius() - 1;
            if (in) break;
            // Inwards, along the crease first.
            if (overX()) z -= Integer.signum(z + SIZE / 2);
            else x -= Integer.signum(x + SIZE / 2);
            if (tries >= 6) {
                if (overX()) x -= Integer.signum(x + SIZE / 2);
                else z -= Integer.signum(z + SIZE / 2);
            }
        }
        Letter letter = new Letter(x, z, TypeCase.face(word.charAt(set % word.length())));
        return onIt(letter, local(position())) ? null : letter;
    }

    private void beginCapital(boolean demo) {
        printing.clear();
        if (demo) {
            // Nobody is there: it lands by itself beside the press.
            Letter shown = letterAt(mirrored(local(position()).add(along().scale(DEMO))));
            if (shown != null) printing.add(shown);
        } else {
            for (ServerPlayer foe : foes()) {
                Vec3 at = local(foe.position());
                if (!onCourt(at)) continue;
                Letter letter = letterAt(at);
                if (letter == null || printing.stream().anyMatch(other -> overlap(other, letter))) continue;
                printing.add(letter);
                set++;
            }
        }
        if (printing.isEmpty()) {
            beginStops();
            return;
        }
        set++;
        squares(printing);
        begin(Attack.CAPITAL);
    }

    private void stamp() {
        for (Letter letter : printing) {
            for (Letter old : List.copyOf(letters)) if (overlap(old, letter)) crumble(old);
            print(letter);
            letters.add(letter);
            dust(centre(letter), 30);
            for (Player player : level().players()) {
                if (!isValidTarget(player) || !within(letter, local(player.position()), 0.3) || player.getY() > middle().y + HIGH) continue;
                strike(player, "capital", CAPITAL_DAMAGE, new Vec3(0, 0.3, 0));
                // Nobody stays under it.
                move(player, new Vec3(player.getX(), middle().y + HIGH, player.getZ()));
            }
        }
        while (letters.size() > MOST) crumble(letters.getFirst());
        printing.clear();
        squares(List.of());
        playEnemySound(SoundEvents.MACE_SMASH_GROUND_HEAVY, 2f, 0.7f);
        playEnemySound(SoundEvents.ANVIL_PLACE, 1.4f, 0.5f);
    }

    // ---------------------------------------------------------------- ink roller

    private void beginRoller() {
        if (target == null) return;
        rollSide = local(target.position()).dot(across()) >= 0 ? 1 : -1;
        rollDir = -rollDir;
        entityData.set(DATA_ROLL, (byte) ((rollSide > 0 ? 1 : 0) | (rollDir > 0 ? 2 : 0)));
        begin(Attack.ROLLER);
    }

    /** Where the roller is along the crease, this many ticks into its run. */
    public double rollerAt(float ticks) {
        return rollDir() * (ROLLER_SPEED * ticks - radius());
    }

    public int rollSide() {
        return (entityData.get(DATA_ROLL) & 1) != 0 ? 1 : -1;
    }

    public int rollDir() {
        return (entityData.get(DATA_ROLL) & 2) != 0 ? 1 : -1;
    }

    /** The radius of its floor, on both sides. */
    public double radius() {
        return level().isClientSide ? 26 : yard().radius();
    }

    private void roll(int ticks) {
        double at = rollerAt(ticks), r = yard().radius();
        if (ticks % 6 == 1) playEnemySound(SoundEvents.MINECART_RIDING, 1.2f, 0.6f);
        if (level() instanceof ServerLevel server && Math.abs(at) < r) {
            double wide = Math.sqrt(r * r - at * at);
            for (double a = 0.5; a < wide; a += 2) {
                Vec3 spot = world(along().scale(at - rollDir * 0.8).add(across().scale(a * rollSide)));
                server.sendParticles(ParticleTypes.SQUID_INK, spot.x, spot.y + 0.1, spot.z, 1, 0.3, 0.02, 0.3, 0.005);
            }
        }
        for (Player player : level().players()) {
            if (!isValidTarget(player)) continue;
            Vec3 l = local(player.position());
            if (l.dot(across()) * rollSide < 0 || !onCourt(l) || Math.abs(l.dot(along()) - at) > 0.8) continue;
            if (player.getY() - middle().y > KNEE || sheltered(l) || !rolled.add(player.getUUID())) continue;
            strike(player, "roller", ROLLER_DAMAGE, along().scale(rollDir * 0.6).add(0, 0.3, 0));
        }
    }

    /** Behind a letter the roller is still in the air. */
    private boolean sheltered(Vec3 local) {
        double across = local.dot(across()), ahead = local.dot(along()) * rollDir;
        for (Letter letter : letters) {
            Vec3 a = new Vec3(letter.x - fx(), 0, letter.z - fz()), b = a.add(SIZE, 0, SIZE);
            double a0 = Math.min(a.dot(across()), b.dot(across())), a1 = Math.max(a.dot(across()), b.dot(across()));
            double far = Math.max(a.dot(along()) * rollDir, b.dot(along()) * rollDir);
            if (across > a0 - 0.3 && across < a1 + 0.3 && ahead > far - 0.5 && ahead < far + SHELTER) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- full stops

    private void beginStops() {
        List<Vec3> spots = new ArrayList<>();
        List<ServerPlayer> foes = foes();
        for (ServerPlayer foe : foes) if (spots.size() < 3 && onCourt(local(foe.position()))) spots.add(local(foe.position()));
        for (int tries = 0; tries < 60 && spots.size() < DISCS && !foes.isEmpty(); tries++) {
            Vec3 near = local(foes.get(random.nextInt(foes.size())).position());
            Vec3 at = near.add(dirOfYaw(random.nextFloat() * 360).scale(3.5 + random.nextDouble() * 5));
            if (at.horizontalDistance() > yard().radius() - 2 || at.distanceTo(local(position())) < HALF + 2) continue;
            if (spots.stream().anyMatch(other -> other.distanceTo(at) < 3.5)) continue;
            spots.add(at);
        }
        for (Vec3 spot : spots) {
            double top = letters.stream().anyMatch(letter -> within(letter, spot, 0)) ? HIGH : 0;
            PatchEntity puddle = PatchEntity.place(PatchEntity.Kind.INK, this, world(spot).add(0, top + 0.5, 0));
            if (puddle != null) puddles.add(puddle);
        }
        begin(Attack.STOPS);
    }

    // ---------------------------------------------------------------- the page turns

    private void beginPage() {
        List<Letter> landing = letters.stream().map(this::mirrored).toList();
        Vec3 it = local(position());
        squares(landing);
        entityData.set(DATA_COURSE, landing.stream().filter(letter -> onIt(letter, it)).count() >= need());
        layFloor(true);
        playEnemySound(SoundEvents.BOOK_PAGE_TURN, 3f, 0.6f);
        begin(Attack.PAGE);
    }

    /** Everything leaves the floor. Whoever is in the air just now stays on their side. */
    private void liftOff() {
        letters.forEach(this::lift);
        riders.clear();
        for (ServerPlayer foe : foes()) if (foe.onGround() && onCourt(local(foe.position()))) riders.add(foe.getUUID());
        playEnemySound(SoundEvents.ENDER_DRAGON_FLAP, 2.5f, 0.7f);
        playEnemySound(SoundEvents.BOOK_PAGE_TURN, 3f, 0.8f);
    }

    /** @return how many letters came down on the press */
    private int land() {
        Vec3 it = local(position());
        List<Letter> landed = letters.stream().map(this::mirrored).toList();
        letters.clear();
        int hits = 0;
        boolean close = false;
        for (Letter letter : landed) {
            if (onIt(letter, it)) {
                hits++;
                dust(centre(letter), 90);
                continue;
            }
            close |= centre(letter).distanceTo(position()) < HALF + SIZE;
            print(letter);
            letters.add(letter);
        }
        for (PatchEntity puddle : puddles) {
            Vec3 to = world(mirrored(local(puddle.position())));
            puddle.setPos(to.x, puddle.getY(), to.z);
        }
        for (ServerPlayer foe : foes()) {
            Vec3 at = local(foe.position());
            if (riders.contains(foe.getUUID()) && onCourt(at)) {
                // The ride itself hurts nobody.
                Vec3 to = world(mirrored(at));
                move(foe, new Vec3(to.x, foe.getY(), to.z));
                continue;
            }
            for (Letter letter : letters) {
                if (!within(letter, at, 0.3) || foe.getY() > middle().y + HIGH) continue;
                strike(foe, "page", PAGE_DAMAGE, new Vec3(0, 0.3, 0));
                move(foe, new Vec3(foe.getX(), middle().y + HIGH, foe.getZ()));
                break;
            }
        }
        riders.clear();
        squares(List.of());
        entityData.set(DATA_COURSE, false);
        layFloor(false);
        shove(0.3);
        playEnemySound(SoundEvents.MACE_SMASH_GROUND, 2.5f, 0.6f);
        if (hits > 0 || close) {
            // Its plate rattles: that was nearly it.
            playEnemySound(SoundEvents.CHAIN_BREAK, 2.5f, 0.6f);
            playEnemySound(SoundEvents.BELL_RESONATE, 1.6f, 1.6f);
            if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.CRIT, getX(), getY(0.6), getZ(), 24, 1.2, 1.2, 1.2, 0.2);
        }
        return hits;
    }

    /** Moves somebody without turning their head. */
    private static void move(Player player, Vec3 to) {
        if (player instanceof ServerPlayer server && server.connection != null) {
            server.connection.teleport(to.x, to.y, to.z, 0, 0, Set.of(RelativeMovement.X_ROT, RelativeMovement.Y_ROT));
        } else {
            player.teleportTo(to.x, to.y, to.z);
        }
        player.resetFallDistance();
    }

    private void strike(Player player, String what, float damage, Vec3 push) {
        Combat.api().damage(DamageEvent.of(this, player, KcIds.id("ghostwriter_" + what), DamageEvent.Kind.AREA, damage).knockback(push));
    }

    // ---------------------------------------------------------------- free

    @Override
    protected void tickFreed(int ticks) {
        if (ticks == 1) {
            clearAll();
            entityData.set(DATA_CUE, false);
            yard().done();
        }
        // It prints one sheet, slowly.
        if (ticks > 20 && ticks < 90 && ticks % 10 == 0 && level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.WAX_ON, getX(), getY(0.5), getZ(), 10, 1, 1, 1, 1);
            playEnemySound(SoundEvents.BOOK_PAGE_TURN, 1.5f, 0.8f + ticks / 200f);
        }
        super.tickFreed(ticks);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && yard != null) clearAll();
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
        return 900;
    }

    // ---------------------------------------------------------------- for tests and the robot

    public List<Letter> letters() {
        return List.copyOf(letters);
    }

    /** Only this attack between pages, or null for all of them. */
    public void attackOnly(@Nullable Attack attack) {
        this.only = attack;
    }

    /** It has shown how, with the letter that lands beside it. */
    public boolean hasShown() {
        return taught;
    }

    // ---------------------------------------------------------------- what clients see

    public boolean cue() {
        return entityData.get(DATA_CUE) && getEnemyState() != EnemyState.SPAWNING;
    }

    public boolean onCourse() {
        return entityData.get(DATA_COURSE);
    }

    /** The lowest corner of a square, in the world. */
    public Vec3 corner(Letter letter) {
        return middle().add(letter.x - fx(), 0, letter.z - fz());
    }

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack attack = attack();
        float ticks = clientTelegraphTicks(partialTick), progress = telegraphProgress(partialTick);
        boolean flash = FloorMarks.flashes(attack.telegraph - ticks);
        double floor = telegraphFloorY(), r = radius();
        List<Mark> marks = new ArrayList<>();
        if (attack == Attack.CAPITAL || attack == Attack.PAGE) {
            for (Letter letter : squares()) {
                Vec3 at = corner(letter).add(SIZE / 2.0, 0, 0);
                marks.add(Mark.line(new Vec3(at.x, floor, at.z), 0, SIZE, SIZE / 2f, progress, flash, 0));
            }
        }
        if (attack == Attack.PAGE) {
            Vec3 from = middle().subtract(along().scale(r));
            marks.add(Mark.line(new Vec3(from.x, floor, from.z), yawOf(along().x, along().z), (float) (2 * r), 0.7f, progress, flash, 0));
        }
        if (attack == Attack.ROLLER) {
            // The half page, in four strips that fit its round edge.
            int strips = 4;
            float deep = (float) (r / strips);
            Vec3 way = along().scale(rollDir());
            for (int i = 0; i < strips; i++) {
                double out = (i + 0.5) * deep, half = Math.sqrt(r * r - i * deep * i * deep);
                Vec3 from = middle().add(across().scale(out * rollSide())).subtract(way.scale(half));
                marks.add(Mark.line(new Vec3(from.x, floor, from.z), yawOf(way.x, way.z), (float) (2 * half), deep / 2, progress, flash, 0));
            }
        }
        return marks;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
        builder.define(DATA_QUARTER, (byte) 0);
        builder.define(DATA_ROLL, (byte) 0);
        builder.define(DATA_SQUARES, new CompoundTag());
        builder.define(DATA_MIDDLE, new Vector3f());
        builder.define(DATA_CUE, false);
        builder.define(DATA_COURSE, false);
    }

    @Override
    protected String attackName() {
        return attack().anim;
    }

    @Override
    protected List<String> attackNames() {
        return List.of("capital", "roller", "stops", "page");
    }

    @Override
    public int telegraphDuration() {
        return attack().telegraph;
    }
}
