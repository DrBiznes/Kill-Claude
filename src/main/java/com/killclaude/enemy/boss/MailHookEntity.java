package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.rooms.content.frontier.hidden.heist.MailSackEntity;
import com.killclaude.rooms.content.frontier.hidden.heist.Passer;
import com.killclaude.sound.KcSounds;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Mail Hook, The Heist's boss (The Frontier's README §5e): the arm on the mail van that snatched bags from posts as the train
 * went by, with a gray claw bolted on, so that now it snatches whatever is on the roof.
 *
 * <p><b>It holds one thing at a time.</b> Give it a mail sack, and with its claw full it is open for seven seconds. Its claw comes down in a white
 * circle: whoever still stands there hangs out over the side for two seconds, unless a sack is in there too. Then it takes that.
 *
 * <ul>
 *   <li>Round 1: posts with sacks go by on one side. It snatches any sack that is thrown at it.</li>
 *   <li>Round 2: posts on both sides. Its claw stays shut until it reaches for something, and what is thrown at a shut claw comes back: leave
 *       the sack in the white circle, or throw it while it reaches. A signal arm sweeps one half of the roof, or the other.</li>
 *   <li>Round 3: a tunnel, and no posts. It throws the mail it still has. A sack that missed you lies there for you, and one still in its claw can be
 *       hooked out of it.</li>
 * </ul>
 */
public class MailHookEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 95;

    private static final int STUN_TICKS = 140, HOLDS = 40;
    private static final float GRAB_RADIUS = 2.1f, SACK_RADIUS = 1.7f, HELD_DAMAGE = 3, SACK_DAMAGE = 3;
    /** How far out its claw holds somebody. */
    private static final double ARM = 4.5;
    /** The lineside goes by at the pace of the land, in blocks a tick. */
    private static final double PACE = 0.8;
    /** Ticks between two posts, by round, and how long a sack lies on the roof. */
    private static final int[] POST_EVERY = {90, 70, 0};
    private static final int SACK_LASTS = 400;
    private static final int[] REST = {45, 38, 34};
    /** Ticks a sack it throws is in the air. */
    private static final int THROWN = 16;

    enum Attack {
        /** Its claw comes down where somebody stands. */
        GRAB("grab", 20),
        /** A signal arm comes down the line and over one half of the roof. */
        SIGNAL("signal", 36),
        /** It throws a sack at where somebody stands. */
        MAIL("mail", 26);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What it does in turn, round by round. */
    private static final Attack[][] TURNS = {
            {Attack.GRAB},
            {Attack.SIGNAL, Attack.GRAB, Attack.GRAB},
            {Attack.MAIL, Attack.GRAB, Attack.SIGNAL, Attack.GRAB}};

    /** What it needs to know of the roof it hangs over, which is long the way the hook looks. World coordinates. */
    public interface Roof {
        /** The middle of the roof, at foot height. */
        Vec3 centre();

        /** Half its width and half its length. */
        double halfWide();

        double halfLong();

        /** From the roof down to the ground. */
        default double high() {
            return 6;
        }

        /** How far ahead of the roof the lineside comes into sight. */
        default double ahead() {
            return 10;
        }
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(MailHookEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_SIDE = SynchedEntityData.defineId(MailHookEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Vector3f> DATA_AT = SynchedEntityData.defineId(MailHookEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_ROOF = SynchedEntityData.defineId(MailHookEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_SIZE = SynchedEntityData.defineId(MailHookEntity.class, EntityDataSerializers.VECTOR3);

    private @Nullable Roof roof;
    private boolean begun;
    private int attackIn = 50, restFor, turn, postIn = 20, postSide = 1, lampIn;
    private int fed, held, batted, snatched;
    private @Nullable ServerPlayer holds;
    private int heldSide;
    /** The sack it is about to throw. */
    private @Nullable MailSackEntity throwing;

    public MailHookEntity(EntityType<? extends MailHookEntity> type, Level level) {
        super(type, level);
    }

    public void setRoof(Roof roof) {
        this.roof = roof;
    }

    private Roof roof() {
        if (roof == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ()).add(dirOfYaw(getYRot()).scale(12));
            roof = new Roof() {
                @Override
                public Vec3 centre() {
                    return here;
                }

                @Override
                public double halfWide() {
                    return 3.5;
                }

                @Override
                public double halfLong() {
                    return 16;
                }
            };
        }
        return roof;
    }

    /** The way the roof runs, from the hook. The lineside goes that way too. */
    private float roofYaw() {
        return entityData.get(DATA_SIZE).y;
    }

    // ---------------------------------------------------------------- what goes by

    /** A point beside or over the roof's middle line, as far ahead as things come into sight. */
    private Vec3 upLine(double side, double up) {
        Vec3 way = dirOfYaw(roofYaw()), right = new Vec3(-way.z, 0, way.x);
        return roof().centre().subtract(way.scale(roof().halfLong() + roof().ahead())).add(right.scale(side)).add(0, up, 0);
    }

    private int passes() {
        return (int) ((roof().halfLong() * 2 + roof().ahead() * 2) / PACE);
    }

    private double lowest() {
        return roof().centre().y - 2.5;
    }

    private void lineside(ServerLevel level) {
        Vec3 goes = dirOfYaw(roofYaw()).scale(PACE);
        int every = POST_EVERY[round() - 1];
        if (every > 0 && --postIn <= 0) {
            postIn = every;
            if (round() > 1) postSide = -postSide;
            Passer.mail(level, upLine(postSide * (roof().halfWide() + 2.8), 3.4), goes, postSide, roof().high() + 3.4, passes(), lowest()).lasts(SACK_LASTS);
        }
        // The tunnel's own lamps, so that it goes by too.
        if (round() == ROUNDS && --lampIn <= 0) {
            lampIn = 14;
            for (int side = -1; side <= 1; side += 2) Passer.send(level, Passer.Kind.LAMP, upLine(side * (roof().halfWide() + 4.8), 4), goes, side, 1, passes());
        }
    }

    // ---------------------------------------------------------------- sacks

    private List<MailSackEntity> sacks() {
        Vec3 middle = roof().centre();
        return MailSackEntity.in(level(), AABB.ofSize(middle, 60, 24, 60));
    }

    private boolean reaches() {
        return attackKind() == Attack.GRAB && (getEnemyState() == EnemyState.TELEGRAPH || getEnemyState() == EnemyState.ATTACK && stateTicks <= 3) && holds == null;
    }

    /** A sack thrown at it: it can't help itself in round 1. After that only while its claw is open, and otherwise it knocks the sack back onto the roof. */
    private void takeThrown() {
        AABB body = getBoundingBox().inflate(0.7);
        for (MailSackEntity sack : sacks()) {
            if (sack.mode() != MailSackEntity.Mode.LOOSE || !sack.getBoundingBox().intersects(body)) continue;
            if (round() == 1 && holds == null || reaches()) {
                fill(sack);
                return;
            }
            // One that only lies at its feet is left alone.
            if (!sack.flies()) continue;
            Vec3 back = roof().centre().subtract(sack.position()).multiply(1, 0, 1).normalize();
            sack.setPos(position().add(back.scale(getBbWidth() / 2 + 1.3)).add(0, 1.6, 0));
            sack.loose(back.scale(0.45).add(0, 0.3, 0));
            sack.lasts(SACK_LASTS);
            batted++;
            clink();
            playEnemySound(SoundEvents.SHIELD_BLOCK, 1.6f, 0.7f);
            triggerAnim("claw", "throw");
            for (ServerPlayer foe : foes()) foe.displayClientMessage(Component.translatable("killclaude.boss.mail_hook.shut"), true);
        }
    }

    /** Its claw is full: open. */
    private void fill(MailSackEntity sack) {
        // From here on the one its own model holds is seen.
        sack.discard();
        fed++;
        dropThrowing();
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.WAX_ON, getX(), getY() + 3, getZ(), 30, 1, 1, 1, 1);
        for (ServerPlayer foe : foes()) foe.displayClientMessage(Component.translatable("killclaude.boss.mail_hook.full"), true);
        playEnemySound(SoundEvents.BUNDLE_INSERT, 2.5f, 0.6f);
        playEnemySound(SoundEvents.IRON_GOLEM_DAMAGE, 2f, 0.7f);
        enter(EnemyState.YANKED);
    }

    private void dropThrowing() {
        if (throwing != null && throwing.mode() == MailSackEntity.Mode.CLAW) throwing.discard();
        throwing = null;
    }

    // ---------------------------------------------------------------- for tests and the robot

    /** Sacks it took, players it held, sacks it knocked back, and sacks hooked out of its claw. */
    public int fed() {
        return fed;
    }

    public int held() {
        return held;
    }

    public int batted() {
        return batted;
    }

    public int snatched() {
        return snatched;
    }

    /** Where its claw or its sack comes down next, while it warns. */
    public Vec3 grabsAt() {
        return new Vec3(entityData.get(DATA_AT));
    }

    private boolean warns(Attack attack) {
        return getEnemyState() == EnemyState.TELEGRAPH && attackKind() == attack;
    }

    public boolean warnsOfGrab() {
        return warns(Attack.GRAB);
    }

    public boolean warnsOfMail() {
        return warns(Attack.MAIL);
    }

    public boolean warnsOfSignal() {
        return warns(Attack.SIGNAL);
    }

    /** The middle of the half of the roof the signal arm leaves alone. */
    public Vec3 freeSide() {
        Vec3 way = dirOfYaw(roofYaw()), right = new Vec3(-way.z, 0, way.x);
        return roof().centre().add(right.scale(-entityData.get(DATA_SIDE) * roof().halfWide() * 0.6));
    }

    /** The sack it holds up to throw, or null. */
    public @Nullable MailSackEntity throwing() {
        return throwing;
    }

    // ---------------------------------------------------------------- the fight

    /** It comes in as if the rounds before were won: for the playground. */
    public void comesInAt(int round) {
        double all = getMaxHealth();
        prepare(1, round);
        setHealth((float) (all * (ROUNDS + 1 - round) / ROUNDS));
    }

    @Override
    protected void startRound(int round) {
        turn = 0;
        attackIn = 40;
        postIn = 10;
        enter(EnemyState.MOVE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING) return;
        letGo(false);
        dropThrowing();
        enter(EnemyState.STUNNED);
    }

    private Attack attackKind() {
        return Attack.values()[Math.min(entityData.get(DATA_ATTACK) & 0xFF, Attack.values().length - 1)];
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive()) return;
        if (!begun) {
            begun = true;
            entityData.set(DATA_ROOF, roof().centre().toVector3f());
            Vec3 in = roof().centre().subtract(position());
            entityData.set(DATA_SIZE, new Vector3f((float) roof().halfWide(), in.horizontalDistance() < 0.5 ? getYRot() : yawOf(in.x, in.z), (float) roof().halfLong()));
        }
        if (isFreed()) return;
        EnemyState state = getEnemyState();
        if (state != EnemyState.SPAWNING && state != EnemyState.BREAKING) {
            lineside(level);
            if (state != EnemyState.YANKED && state != EnemyState.STUNNED) takeThrown();
        }
        hold();
        if (throwing != null && throwing.mode() == MailSackEntity.Mode.CLAW) {
            // Its arm goes up over its head, and the sack hangs from it.
            Vec3 up = position().add(dirOfYaw(getYRot()).scale(1.7)).add(0, 1.6 + 3.2 * Math.min(1, stateTicks / 12.0), 0);
            throwing.setPos(up.x, up.y, up.z);
        }
    }

    @Override
    protected void tickFight(EnemyState state, int ticks) {
        switch (state) {
            case IDLE -> {
                if (target != null) enter(EnemyState.MOVE);
            }
            case MOVE -> {
                if (target != null) turnTo(yawOf(target.getX() - getX(), target.getZ() - getZ()), 5);
                if (ticks >= attackIn && !foes().isEmpty()) begin();
            }
            case TELEGRAPH -> {
                // Sent on its way so that it is there when the warning ends.
                if (attackKind() == Attack.SIGNAL && ticks == telegraphDuration() - (int) ((roof().ahead() + 2) / PACE) && level() instanceof ServerLevel server) {
                    Passer.send(server, Passer.Kind.ARM, upLine(0, Passer.ARM_HIGH), dirOfYaw(roofYaw()).scale(PACE), entityData.get(DATA_SIDE), roof().high() + Passer.ARM_HIGH, passes());
                }
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                if (attackKind() != Attack.SIGNAL) triggerAction("attack_grab");
            }
            case ATTACK -> attack(ticks);
            case RECOVER -> {
                if (ticks >= restFor) {
                    attackIn = REST[round() - 1];
                    enter(EnemyState.MOVE);
                }
            }
            case YANKED -> {
                if (ticks >= 12) enter(EnemyState.STUNNED);
            }
            case STUNNED -> {
                if (ticks < STUN_TICKS) return;
                attackIn = 30;
                enter(EnemyState.MOVE);
            }
            default -> enter(EnemyState.IDLE);
        }
    }

    private void attack(int ticks) {
        switch (attackKind()) {
            // The arm is on its way by now. It does nothing more itself.
            case SIGNAL -> {
                if (ticks >= 24) rest(10);
            }
            case MAIL -> {
                if (ticks == 2 && throwing != null) {
                    MailSackEntity sack = throwing;
                    throwing = null;
                    Vec3 to = grabsAt();
                    sack.arc(to, THROWN, () -> lands(sack, to));
                    playEnemySound(SoundEvents.SNOWBALL_THROW, 2f, 0.5f);
                }
                if (ticks >= THROWN + 8) rest(20);
            }
            case GRAB -> {
                if (ticks == 3) grab();
                if (ticks >= 8 && holds == null && getEnemyState() == EnemyState.ATTACK) rest(25);
                if (ticks >= HOLDS && holds != null) {
                    letGo(true);
                    rest(30);
                }
            }
        }
    }

    private void rest(int ticks) {
        restFor = ticks;
        enter(EnemyState.RECOVER);
    }

    /** For tests: what it does next. */
    void next(int turn) {
        this.turn = turn;
    }

    private void begin() {
        Attack[] turns = TURNS[round() - 1];
        Attack attack = turns[turn++ % turns.length];
        // In the tunnel its own throws are the only mail there is: never a round without a sack to be had.
        if (round() == ROUNDS && attack == Attack.GRAB && sacks().isEmpty()) attack = Attack.MAIL;
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        ServerPlayer near = foes().stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        double floor = roof().centre().y;
        Vec3 at = near == null ? roof().centre() : new Vec3(near.getX(), floor, near.getZ());
        entityData.set(DATA_AT, at.toVector3f());
        Vec3 to = at.subtract(position());
        float yaw = yawOf(to.x, to.z);
        if (attack != Attack.SIGNAL) faceYaw(yaw);
        lockTelegraph(yaw, GRAB_RADIUS, floor);
        enter(EnemyState.TELEGRAPH);
        if (!(level() instanceof ServerLevel server)) return;
        if (attack == Attack.SIGNAL) {
            // The half somebody stands on, or it would be nothing to anybody.
            Vec3 way = dirOfYaw(roofYaw()), right = new Vec3(-way.z, 0, way.x);
            int side = at.subtract(roof().centre()).dot(right) >= 0 ? 1 : -1;
            entityData.set(DATA_SIDE, (byte) side);
            playEnemySound(SoundEvents.BELL_BLOCK, 3f, 1.6f);
        } else {
            triggerAction("telegraph_grab");
            if (attack == Attack.MAIL) {
                dropThrowing();
                throwing = MailSackEntity.inClaw(server, position().add(0, 2, 0), lowest(), () -> {
                    // Hooked out of its claw: nothing left to throw.
                    snatched++;
                    throwing = null;
                    playEnemySound(SoundEvents.CHAIN_HIT, 2f, 1.4f);
                    rest(35);
                }).lasts(SACK_LASTS);
            }
        }
        playEnemySound((attack == Attack.SIGNAL ? KcSounds.WARN_LINE : KcSounds.WARN_SLAM).value(), 1.5f, 1f);
    }

    /** One it threw comes down, and lies there for whoever wants it. */
    private void lands(MailSackEntity sack, Vec3 at) {
        playEnemySound(SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 1.5f);
        if (level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.2, at.z, 16, 0.8, 0.1, 0.8, 0.03);
        for (ServerPlayer foe : foes()) {
            if (foe.position().subtract(at).horizontalDistance() > SACK_RADIUS || Math.abs(foe.getY() - at.y) > 1.2) continue;
            Vec3 out = foe.position().subtract(at).multiply(1, 0, 1);
            out = out.lengthSqr() < 0.01 ? dirOfYaw(roofYaw()) : out.normalize();
            // Along the roof and not off it.
            Vec3 way = dirOfYaw(roofYaw());
            Combat.api().damage(DamageEvent.of(this, foe, KcIds.id("mail_hook_mail"), DamageEvent.Kind.AREA, SACK_DAMAGE).knockback(way.scale(Math.signum(out.dot(way) + 0.01) * 0.4).add(0, 0.25, 0)));
        }
    }

    /** Its claw comes down. A sack in the circle goes first, whoever has it; without one it is whoever is there. */
    private void grab() {
        Vec3 at = grabsAt();
        playEnemySound(SoundEvents.CHAIN_HIT, 2f, 0.7f);
        MailSackEntity mail = sacks().stream()
                .filter(sack -> sack.mode() == MailSackEntity.Mode.LOOSE || sack.mode() == MailSackEntity.Mode.HELD)
                .filter(sack -> inCircle(sack.position(), at) || sack.holder() != null && inCircle(sack.holder().position(), at))
                .min(Comparator.comparingDouble(sack -> sack.position().distanceToSqr(at))).orElse(null);
        if (mail != null) {
            fill(mail);
            return;
        }
        ServerPlayer caught = foes().stream().filter(foe -> inCircle(foe.position(), at)).min(Comparator.comparingDouble(foe -> foe.position().subtract(at).horizontalDistanceSqr())).orElse(null);
        if (caught == null) return;
        held++;
        holds = caught;
        caught.displayClientMessage(Component.translatable("killclaude.boss.mail_hook.held"), true);
        // It swings round to the side it hangs them out over, with its arm out.
        Vec3 f = dirOfYaw(roofYaw()), side = new Vec3(-f.z, 0, f.x), rel = caught.position().subtract(roof().centre());
        heldSide = rel.x * side.x + rel.z * side.z >= 0 ? 1 : -1;
        triggerAnim("claw", "hold");
    }

    private static boolean inCircle(Vec3 what, Vec3 at) {
        return what.subtract(at).horizontalDistance() <= GRAB_RADIUS + 0.2 && Math.abs(what.y - at.y) < 3;
    }

    /** Whoever it holds hangs out over the side. */
    private void hold() {
        if (holds == null) return;
        if (!holds.isAlive() || holds.isSpectator() || holds.level() != level() || getEnemyState() != EnemyState.ATTACK) {
            letGo(false);
            return;
        }
        // Out over the side they were caught nearest to, at the end of its arm.
        Vec3 f = dirOfYaw(roofYaw()), side = new Vec3(-f.z, 0, f.x).scale(heldSide);
        faceYaw(Mth.approachDegrees(getYRot(), yawOf(side.x, side.z), 18));
        Vec3 out = position().add(dirOfYaw(getYRot()).scale(ARM)).add(0, 3, 0);
        holds.teleportTo(out.x, out.y, out.z);
        holds.setDeltaMovement(Vec3.ZERO);
        holds.fallDistance = 0;
        holds.hurtMarked = true;
    }

    /** Back on the roof. @param hurts it had its time out there */
    private void letGo(boolean hurts) {
        if (holds == null) return;
        ServerPlayer was = holds;
        holds = null;
        heldSide = 0;
        triggerAnim("claw", "throw");
        // Whoever left for somewhere else stays there.
        if (was.level() != level() || !was.isAlive()) return;
        // Down on the roof, a little way before it.
        Vec3 back = position().add(dirOfYaw(roofYaw()).scale(6));
        was.teleportTo(back.x, roof().centre().y, back.z);
        was.fallDistance = 0;
        if (hurts) Combat.api().damage(DamageEvent.of(this, was, KcIds.id("mail_hook_held"), DamageEvent.Kind.AREA, HELD_DAMAGE));
    }

    /** Nothing of the fight stays on the roof or beside it. */
    private void clearLine() {
        dropThrowing();
        if (!(level() instanceof ServerLevel) || !begun) return;
        sacks().forEach(MailSackEntity::discard);
        level().getEntitiesOfClass(Passer.class, AABB.ofSize(roof().centre(), 80, 30, 80)).forEach(Passer::discard);
    }

    @Override
    protected void tickFreed(int ticks) {
        if (ticks == 1) {
            letGo(false);
            clearLine();
        }
        super.tickFreed(ticks);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && begun) {
            letGo(false);
            clearLine();
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------- what clients see

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack kind = attackKind();
        float progress = telegraphProgress(partialTick), y = telegraphFloorY();
        boolean flash = FloorMarks.flashes(kind.telegraph - clientTelegraphTicks(partialTick));
        Vector3f at = entityData.get(DATA_AT);
        if (kind == Attack.GRAB) return List.of(Mark.disc(new Vec3(at.x, y, at.z), GRAB_RADIUS, progress, flash, 0));
        if (kind == Attack.MAIL) return List.of(Mark.disc(new Vec3(at.x, y, at.z), SACK_RADIUS, progress, flash, 0));
        // The half of the roof the signal arm sweeps, from the hook on.
        Vector3f middle = entityData.get(DATA_ROOF), size = entityData.get(DATA_SIZE);
        float yaw = roofYaw();
        Vec3 way = dirOfYaw(yaw), right = new Vec3(-way.z, 0, way.x);
        Vec3 from = new Vec3(middle.x, y, middle.z).subtract(way.scale(size.z)).add(right.scale(entityData.get(DATA_SIDE) * size.x / 2));
        return List.of(Mark.line(from, yaw, size.z * 2, size.x / 2, progress, flash, 0));
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new software.bernie.geckolib.animation.AnimationController<MailHookEntity>(this, "claw", 2, state -> software.bernie.geckolib.animation.PlayState.STOP)
                .triggerableAnim("hold", software.bernie.geckolib.animation.RawAnimation.begin().thenPlay("carry").thenPlay("hold"))
                .triggerableAnim("throw", software.bernie.geckolib.animation.RawAnimation.begin().thenPlay("throw")));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
        builder.define(DATA_SIDE, (byte) 1);
        builder.define(DATA_AT, new Vector3f());
        builder.define(DATA_ROOF, new Vector3f());
        builder.define(DATA_SIZE, new Vector3f(3.5f, 0, 16));
    }

    @Override
    protected String attackName() {
        return "grab";
    }

    @Override
    public int telegraphDuration() {
        return attackKind().telegraph;
    }
}
