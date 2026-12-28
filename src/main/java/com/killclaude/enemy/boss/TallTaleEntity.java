package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.sound.KcSounds;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Tall Tale, boss of The Magic Lantern (docs/layers/fine_print/MAGIC_LANTERN.md §4): the shadow of a wolf puppet on the big screen.
 * It lives on the strip in front of the screen and only goes left and right.
 *
 * <p>Its size is its strength. Two lamps stand behind the stage and one is lit. It creeps to the lit one, and grows with every step.
 * Light the other lamp while it stands at this one and it is suddenly far from the light: a puppy, for 6 s, that everybody can hit.
 *
 * <ul>
 *   <li>Round 1: it walks to the lit lamp and stays there.</li>
 *   <li>Round 2: it comes halfway and waits for one attack of its own before it goes on.</li>
 *   <li>Round 3: the ledges sway (the stage does that), and it attacks faster.</li>
 * </ul>
 */
public class TallTaleEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 140;

    private static final int STUN_TICKS = 120, ROUND_PAUSE = 40;
    private static final double WALK = 0.2;
    private static final float PAW_DAMAGE = 5, HOWL_DAMAGE = 2.4f, BITE_DAMAGE = 4;
    /** Half the width of the paw. */
    private static final float PAW_HALF = 7;
    private static final double HOWL_SPEED = 0.8;
    /** How big it is at the lamp, and as a puppy. Between them it grows in four steps. */
    public static final float BIG = 3.0f, PUPPY = 0.9f;
    /** From this share of the way between the lamps it is far enough from the light to be a puppy. */
    private static final double FAR = 0.8;

    enum Attack {
        PAW("paw", 20),
        HOWL("howl", 20),
        BITE("bite", 18);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What it needs of its stage. World coordinates. The strip runs along x. */
    public interface Stage {
        /** The two ends of the strip. */
        double left();

        double right();

        /** The middle of the strip, across. */
        double z();

        double floor();

        /** How far the strip goes from its middle to the screen and to the pane. */
        float half();

        /** Where it stands when it is at this lamp: 0 is the left one. */
        double lampX(int lamp);

        /** Which lamp is lit. */
        int lit();

        /** A round begins, from 1. */
        void round(int round);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(TallTaleEntity.class, EntityDataSerializers.BYTE);
    /** Where the white mark begins and how long it is, along x. */
    private static final EntityDataAccessor<Float> DATA_FROM = SynchedEntityData.defineId(TallTaleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_LENGTH = SynchedEntityData.defineId(TallTaleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_HALF = SynchedEntityData.defineId(TallTaleEntity.class, EntityDataSerializers.FLOAT);

    /** Whether it bites the left half. */
    private static final EntityDataAccessor<Boolean> DATA_LEFT = SynchedEntityData.defineId(TallTaleEntity.class, EntityDataSerializers.BOOLEAN);

    private @Nullable Stage stage;
    private int attackIn = 40, waited, restFor, actions, fallbackLit;
    private boolean teased;
    private float size = 1;
    private final Set<UUID> howled = new HashSet<>();

    public TallTaleEntity(EntityType<? extends TallTaleEntity> type, Level level) {
        super(type, level);
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    /** Away from its stage it walks between two places 28 apart, and is a puppy after every third attack. */
    private Stage stage() {
        if (stage == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ());
            stage = new Stage() {
                @Override
                public double left() {
                    return here.x - 18;
                }

                @Override
                public double right() {
                    return here.x + 18;
                }

                @Override
                public double z() {
                    return here.z;
                }

                @Override
                public double floor() {
                    return here.y;
                }

                @Override
                public float half() {
                    return 2.5f;
                }

                @Override
                public double lampX(int lamp) {
                    return here.x + (lamp == 0 ? -14 : 14);
                }

                @Override
                public int lit() {
                    return fallbackLit;
                }

                @Override
                public void round(int round) {}
            };
        }
        return stage;
    }

    /** How far it is from the lit lamp, as a share of the way between the two. */
    public double far() {
        Stage st = stage();
        return Math.min(1, Math.abs(getX() - st.lampX(st.lit())) / Math.abs(st.lampX(1) - st.lampX(0)));
    }

    /** At the lit lamp, as big as it gets. */
    public boolean atLamp() {
        return far() < 0.03;
    }

    /** The stage says that the other lamp is lit now. Caught at the old one, it is a puppy. */
    public void lampChanged() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING || getEnemyState() == EnemyState.SPAWNING) return;
        if (far() >= FAR) open();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
        builder.define(DATA_FROM, 0f);
        builder.define(DATA_LENGTH, 0f);
        builder.define(DATA_HALF, 2.5f);
        builder.define(DATA_LEFT, true);
    }

    @Override
    protected void startRound(int round) {
        actions = 0;
        teased = false;
        stage().round(round);
        next(ROUND_PAUSE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING) return;
        fallbackLit = 1 - fallbackLit;
        open();
    }

    private void open() {
        playEnemySound(SoundEvents.WOLF_WHINE, 2f, 1.4f);
        playEnemySound(SoundEvents.BEACON_DEACTIVATE, 1.4f, 1.5f);
        howled.clear();
        enter(EnemyState.STUNNED);
    }

    private void next(int in) {
        attackIn = in;
        waited = 0;
        enter(EnemyState.MOVE);
    }

    private void rest(int ticks) {
        restFor = ticks;
        enter(EnemyState.RECOVER);
    }

    private Attack attackKind() {
        int i = entityData.get(DATA_ATTACK) & 0xFF;
        Attack[] all = Attack.values();
        return i < all.length ? all[i] : Attack.PAW;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel) || !isAlive()) return;
        Stage st = stage();
        entityData.set(DATA_HALF, st.half());
        // It is a shadow: it stays on the strip, and it is as big as it is near the light.
        if (Math.abs(getZ() - st.z()) > 0.01 || Math.abs(getY() - st.floor()) > 0.01) setPos(getX(), st.floor(), st.z());
        float wanted = isFreed() ? 1 : getEnemyState() == EnemyState.STUNNED ? PUPPY : PUPPY + 0.3f + (BIG - PUPPY - 0.3f) * Math.round((1 - far()) * 4) / 4f;
        if (Math.abs(wanted - size) > 0.01) {
            size += Mth.clamp(wanted - size, -0.12f, 0.06f);
            AttributeInstance scale = getAttribute(Attributes.SCALE);
            if (scale != null) scale.setBaseValue(size);
        }
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        Stage st = stage();
        switch (state) {
            case IDLE -> {
                if (target != null) next(attackIn);
            }
            case MOVE -> {
                if (target == null) return;
                double lamp = st.lampX(st.lit()), other = st.lampX(1 - st.lit());
                // In the later rounds it waits halfway until it has attacked once.
                double to = round() >= 2 && !teased && far() >= 0.5 ? (lamp + other) / 2 : lamp;
                double left = to - getX();
                if (Math.abs(left) > 0.05) {
                    setPos(getX() + Mth.clamp(left, -WALK, WALK), getY(), getZ());
                    turnTo(yawOf(left, 0), 25);
                    return;
                }
                turnTo(yawOf(target.getX() - getX(), 0), 25);
                if (++waited >= attackIn) begin(choose(), target);
            }
            case TELEGRAPH -> {
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                triggerAction("attack_" + attackKind().anim);
            }
            case ATTACK -> {
                switch (attackKind()) {
                    case PAW -> {
                        if (ticks == 2) doPaw();
                        if (ticks >= 12) rest(20);
                    }
                    case HOWL -> {
                        for (int ring = 0; ring < 3; ring++) howl(ticks - 1 - ring * 12, ring);
                        if (ticks >= 25 + (st.right() - st.left()) / HOWL_SPEED) rest(10);
                    }
                    case BITE -> {
                        if (ticks == 2) doBite();
                        if (ticks >= 12) rest(20);
                    }
                }
            }
            case RECOVER -> {
                if (ticks < restFor) return;
                teased = true;
                next(new int[] {50, 40, 26}[round() - 1]);
            }
            case STUNNED -> {
                if (ticks < STUN_TICKS) return;
                teased = false;
                next(30);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private Attack choose() {
        return Attack.values()[actions++ % 3];
    }

    private void begin(Attack attack, Player player) {
        Stage st = stage();
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        double middle = (st.left() + st.right()) / 2;
        switch (attack) {
            case PAW -> {
                double at = Mth.clamp(player.getX(), st.left() + PAW_HALF, st.right() - PAW_HALF);
                entityData.set(DATA_FROM, (float) (at - PAW_HALF));
                entityData.set(DATA_LENGTH, PAW_HALF * 2);
            }
            case BITE -> {
                boolean leftHalf = player.getX() < middle;
                entityData.set(DATA_LEFT, leftHalf);
                entityData.set(DATA_FROM, (float) (leftHalf ? st.left() : middle));
                entityData.set(DATA_LENGTH, (float) (middle - st.left()));
            }
            case HOWL -> {
                entityData.set(DATA_LENGTH, 0f);
                howled.clear();
            }
        }
        lockTelegraph(yawOf(1, 0), entityData.get(DATA_LENGTH), st.floor());
        enter(EnemyState.TELEGRAPH);
        triggerAction("telegraph_" + attack.anim);
        playEnemySound((switch (attack) {
            case PAW -> KcSounds.WARN_SLAM;
            case HOWL -> KcSounds.WARN_THROW;
            case BITE -> KcSounds.WARN_LINE;
        }).value(), 1.5f, 1f);
        if (attack == Attack.HOWL) playEnemySound(SoundEvents.WOLF_HOWL, 2.4f, 0.7f);
    }

    /** Its paw is over the stage, on its way down or just up again. For whoever draws it. */
    public boolean paws() {
        return attacks(Attack.PAW);
    }

    /** Its jaws come in from the side. */
    public boolean bites() {
        return attacks(Attack.BITE);
    }

    private boolean attacks(Attack attack) {
        EnemyState state = getEnemyState();
        return attackKind() == attack && (state == EnemyState.TELEGRAPH || state == EnemyState.ATTACK || state == EnemyState.RECOVER);
    }

    /** Whether they come from the left end of the stage. */
    public boolean fromLeft() {
        return entityData.get(DATA_LEFT);
    }

    /** Where along x what it hits begins, and how far it goes. */
    public float from() {
        return entityData.get(DATA_FROM);
    }

    public float length() {
        return entityData.get(DATA_LENGTH);
    }

    /** From the middle of the strip to the screen. */
    public float half() {
        return entityData.get(DATA_HALF);
    }

    /** From the seats. */
    @Override
    public Vec3 filmedFrom() {
        return new Vec3(0, 0, 1);
    }

    /** A shadow has two sides: it looks along the strip, one way or the other. */
    @Override
    protected void turnTo(float yaw, float degrees) {
        super.turnTo(dirOfYaw(yaw).x >= 0 ? -90 : 90, degrees);
    }

    private boolean onStrip(Player player) {
        Stage st = stage();
        return isValidTarget(player) && Math.abs(player.getZ() - st.z()) <= st.half() + 0.5 && player.getX() >= st.left() - 1 && player.getX() <= st.right() + 1;
    }

    /** Its paw comes down over a third of the stage, from the top of the screen to the floor. */
    private void doPaw() {
        float from = entityData.get(DATA_FROM), to = from + entityData.get(DATA_LENGTH);
        for (Player player : level().players()) {
            if (!onStrip(player) || player.getX() < from || player.getX() > to) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("tall_tale_paw"), DamageEvent.Kind.MELEE, PAW_DAMAGE).knockback(new Vec3(0, 0.3, 0)));
        }
        playEnemySound(SoundEvents.MACE_SMASH_GROUND, 1.8f, 0.6f);
        if (level() instanceof ServerLevel server) {
            Stage st = stage();
            for (float x = from; x <= to; x += 0.7f) server.sendParticles(ParticleTypes.SMOKE, x, st.floor() + 0.2, st.z(), 3, 0.2, 0.1, st.half(), 0.02);
        }
    }

    /** It snaps along the floor of one half of the stage. Who is up on a ledge is over it. */
    private void doBite() {
        float from = entityData.get(DATA_FROM), to = from + entityData.get(DATA_LENGTH);
        Stage st = stage();
        boolean leftHalf = from < (st.left() + st.right()) / 2 - 1;
        for (Player player : level().players()) {
            if (!onStrip(player) || player.getX() < from || player.getX() > to || player.getY() > st.floor() + 2.2) continue;
            Combat.api().damage(DamageEvent.of(this, player, KcIds.id("tall_tale_bite"), DamageEvent.Kind.MELEE, BITE_DAMAGE).knockback(new Vec3(leftHalf ? 0.7 : -0.7, 0.3, 0)));
        }
        playEnemySound(SoundEvents.EVOKER_FANGS_ATTACK, 2f, 0.6f);
        if (level() instanceof ServerLevel server) {
            for (float x = from; x <= to; x += 1.2f) server.sendParticles(ParticleTypes.CRIT, x, st.floor() + 0.6, st.z(), 2, 0.3, 0.3, st.half(), 0.05);
        }
    }

    /** One ring of a howl, {@code t} ticks old: it runs along the floor both ways. Jump it, or be off the floor. */
    private void howl(int t, int ring) {
        if (t < 0) return;
        Stage st = stage();
        double reach = t * HOWL_SPEED;
        if (t == 0) {
            playEnemySound(SoundEvents.WARDEN_SONIC_BOOM, 0.7f, 1.6f);
            howled.clear();
        }
        for (int way = -1; way <= 1; way += 2) {
            double x = getX() + way * reach;
            if (x < st.left() || x > st.right()) continue;
            if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.END_ROD, x, st.floor() + 0.15, st.z(), 4, 0.05, 0.05, st.half(), 0);
            for (Player player : level().players()) {
                if (!onStrip(player) || Math.abs(player.getX() - x) > HOWL_SPEED || player.getY() > st.floor() + 0.4) continue;
                if (!howled.add(new UUID(player.getUUID().getMostSignificantBits(), player.getUUID().getLeastSignificantBits() ^ ring))) continue;
                Combat.api().damage(DamageEvent.of(this, player, KcIds.id("tall_tale_howl"), DamageEvent.Kind.AREA, HOWL_DAMAGE).noCrit().knockback(new Vec3(way * 0.4, 0.3, 0)));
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
        return List.of("paw", "howl", "bite");
    }

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack kind = attackKind();
        float length = entityData.get(DATA_LENGTH);
        if (length <= 0) return List.of();
        float ticks = clientTelegraphTicks(partialTick), progress = telegraphProgress(partialTick);
        boolean flash = FloorMarks.flashes(kind.telegraph - ticks);
        return List.of(Mark.line(new Vec3(entityData.get(DATA_FROM), telegraphFloorY(), getZ()), yawOf(1, 0), length, entityData.get(DATA_HALF), progress, flash, 0f));
    }
}
