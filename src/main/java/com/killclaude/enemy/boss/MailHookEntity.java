package com.killclaude.enemy.boss;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.sound.KcSounds;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The Mail Hook, The Heist's boss (The Frontier's README §5e): the arm on the mail van that snatched bags from posts as the train
 * went by, with a gray claw bolted on, so that now it snatches whatever is on the roof.
 *
 * <ul>
 *   <li>It grabs whoever is nearest where its claw comes down and hangs them out over the side for 3 seconds. It can only hold one
 *       thing: whoever carries a mail sack loses the sack instead, and with its claw full it is open for 7 seconds.</li>
 *   <li>Sacks hang on posts at the roof's edge, a new one every 10 seconds, and are taken by walking up to one.</li>
 *   <li>Round 2: posts on both sides, and a gantry sweeps the roof between grabs: duck. Round 3: a tunnel, dark but for the sparks.</li>
 * </ul>
 */
public class MailHookEntity extends BossEntity implements FloorMarks {
    public static final double HP_PER_ROUND = 95;

    private static final int STUN_TICKS = 140, HOLDS = 60, SACK_EVERY = 200;
    private static final float GRAB_RADIUS = 2.1f, HELD_DAMAGE = 3, GANTRY_DAMAGE = 4;
    /** How near a post somebody has to come to take its sack. */
    public static final double TAKES = 1.9;
    /** How far out its claw holds somebody. */
    private static final double ARM = 4.5;

    enum Attack {
        GRAB("grab", 20), GANTRY("gantry", 30);

        final String anim;
        final int telegraph;

        Attack(String anim, int telegraph) {
            this.anim = anim;
            this.telegraph = telegraph;
        }
    }

    /** What it needs of the roof it hangs over. World coordinates. */
    public interface Roof {
        /** The middle of the roof, at foot height. */
        Vec3 centre();

        /** Half its width and half its length. It is long the way the hook looks. */
        double halfWide();

        double halfLong();

        /** How many posts there are. The first half of them stand on one side. */
        int posts();

        Vec3 post(int post);

        /** Hangs a sack on a post or takes it off. */
        void sack(int post, boolean there);
    }

    private static final EntityDataAccessor<Byte> DATA_ATTACK = SynchedEntityData.defineId(MailHookEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Vector3f> DATA_AT = SynchedEntityData.defineId(MailHookEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_ROOF = SynchedEntityData.defineId(MailHookEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> DATA_SIZE = SynchedEntityData.defineId(MailHookEntity.class, EntityDataSerializers.VECTOR3);

    private @Nullable Roof roof;
    private boolean begun;
    private int attackIn = 50, restFor, actions, sackIn = 40, nextPost, fed, held;
    private boolean[] hangs = new boolean[0];
    private final Set<UUID> carriers = new HashSet<>();
    /** The sack over the head of whoever carries one: a picture of a block that rides them. */
    private final java.util.Map<UUID, net.minecraft.world.entity.Entity> worn = new java.util.HashMap<>();
    private @Nullable ServerPlayer holds;
    private int heldSide;

    public MailHookEntity(EntityType<? extends MailHookEntity> type, Level level) {
        super(type, level);
    }

    public void setRoof(Roof roof) {
        this.roof = roof;
    }

    private Roof roof() {
        if (roof == null) {
            Vec3 here = new Vec3(getX(), floorBelow(), getZ()).add(dirOfYaw(getYRot()).scale(12));
            float yaw = getYRot();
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

                @Override
                public int posts() {
                    return 6;
                }

                @Override
                public Vec3 post(int post) {
                    Vec3 f = dirOfYaw(yaw), right = new Vec3(-f.z, 0, f.x);
                    return here.add(right.scale(post < 3 ? -3 : 3)).add(f.scale((post % 3 - 1) * 8));
                }

                @Override
                public void sack(int post, boolean there) {}
            };
        }
        return roof;
    }

    /** The way the roof runs, from the hook. */
    private float roofYaw() {
        return entityData.get(DATA_SIZE).y;
    }

    // ---------------------------------------------------------------- sacks

    /** Round 1 uses the posts of one side, later rounds all of them. */
    private int postsNow() {
        return round() == 1 ? roof().posts() / 2 : roof().posts();
    }

    private void hang(int post, boolean there) {
        if (hangs[post] == there) return;
        hangs[post] = there;
        roof().sack(post, there);
    }

    private void sacks() {
        if (--sackIn <= 0) {
            sackIn = SACK_EVERY;
            for (int i = 0; i < postsNow(); i++) {
                int post = (nextPost + i) % postsNow();
                if (hangs[post]) continue;
                hang(post, true);
                nextPost = post + 1;
                playEnemySound(SoundEvents.BUNDLE_DROP_CONTENTS, 2f, 0.8f);
                for (ServerPlayer foe : foes()) if (!carriers.contains(foe.getUUID())) foe.displayClientMessage(Component.translatable("killclaude.boss.mail_hook.hangs"), true);
                break;
            }
        }
        for (ServerPlayer foe : foes()) {
            if (carriers.contains(foe.getUUID())) {
                if (tickCount % 10 == 0 && level() instanceof ServerLevel server) server.sendParticles(ParticleTypes.WAX_ON, foe.getX(), foe.getY() + 2.3, foe.getZ(), 2, 0.15, 0.1, 0.15, 0);
                if (tickCount % 40 == 0) foe.displayClientMessage(Component.translatable("killclaude.boss.mail_hook.carrying"), true);
                continue;
            }
            for (int post = 0; post < hangs.length; post++) {
                if (!hangs[post] || roof().post(post).subtract(foe.position()).horizontalDistance() > TAKES) continue;
                hang(post, false);
                carriers.add(foe.getUUID());
                wear(foe);
                foe.displayClientMessage(Component.translatable("killclaude.boss.mail_hook.carrying"), true);
                playEnemySound(SoundEvents.BUNDLE_INSERT, 2f, 1f);
                break;
            }
        }
    }

    private void wear(ServerPlayer player) {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag(), shape = new net.minecraft.nbt.CompoundTag();
        tag.putString("id", "minecraft:block_display");
        tag.put("block_state", net.minecraft.nbt.NbtUtils.writeBlockState(net.minecraft.world.level.block.Blocks.BROWN_WOOL.defaultBlockState()));
        shape.put("translation", floats(-0.35f, 0.25f, -0.35f));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        shape.put("scale", floats(0.7f, 0.8f, 0.7f));
        tag.put("transformation", shape);
        net.minecraft.world.entity.Entity sack = EntityType.loadEntityRecursive(tag, level(), e -> e);
        if (sack == null) return;
        sack.moveTo(player.getX(), player.getY() + 2, player.getZ());
        sack.addTag(com.killclaude.rooms.level.Site.RUN_TAG);
        level().addFreshEntity(sack);
        sack.startRiding(player, true);
        unwear(player.getUUID());
        worn.put(player.getUUID(), sack);
    }

    private void unwear(UUID player) {
        net.minecraft.world.entity.Entity sack = worn.remove(player);
        if (sack != null) sack.discard();
    }

    private static net.minecraft.nbt.ListTag floats(float... values) {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (float value : values) list.add(net.minecraft.nbt.FloatTag.valueOf(value));
        return list;
    }

    /** For tests and the robot. */
    public boolean carries(Player player) {
        return carriers.contains(player.getUUID());
    }

    /** For tests and the robot: the posts with a sack on them. */
    public List<Vec3> sacksHanging() {
        List<Vec3> out = new java.util.ArrayList<>();
        for (int post = 0; post < hangs.length; post++) if (hangs[post]) out.add(roof().post(post));
        return out;
    }

    /** For tests and the robot: sacks it was given, and players it held. */
    public int fed() {
        return fed;
    }

    public int held() {
        return held;
    }

    /** Where its claw comes down next, while it warns. */
    public Vec3 grabsAt() {
        return new Vec3(entityData.get(DATA_AT));
    }

    public boolean warnsOfGrab() {
        return getEnemyState() == EnemyState.TELEGRAPH && attackKind() == Attack.GRAB;
    }

    public boolean warnsOfGantry() {
        return (getEnemyState() == EnemyState.TELEGRAPH || getEnemyState() == EnemyState.ATTACK) && attackKind() == Attack.GANTRY;
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void startRound(int round) {
        actions = 0;
        attackIn = 40;
        sackIn = 20;
        enter(EnemyState.MOVE);
    }

    @Override
    public void forceDown() {
        if (isDown() || isFreed() || getEnemyState() == EnemyState.BREAKING) return;
        letGo(false);
        enter(EnemyState.STUNNED);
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
            hangs = new boolean[roof().posts()];
            entityData.set(DATA_ROOF, roof().centre().toVector3f());
            Vec3 in = roof().centre().subtract(position());
            entityData.set(DATA_SIZE, new Vector3f((float) roof().halfWide(), in.horizontalDistance() < 0.5 ? getYRot() : yawOf(in.x, in.z), (float) roof().halfLong()));
        }
        if (isFreed()) return;
        EnemyState state = getEnemyState();
        if (state != EnemyState.SPAWNING && state != EnemyState.BREAKING) sacks();
        hold();
        // A tunnel: dark but for the sparks.
        if (round() == ROUNDS && tickCount % 40 == 0) {
            for (ServerPlayer foe : foes()) foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, false));
            if (level() instanceof ServerLevel server) for (int i = 0; i < hangs.length; i++) {
                Vec3 at = roof().post(i);
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 2.5, at.z, 6, 0.3, 0.3, 0.3, 0.05);
            }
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
                if (ticks < telegraphDuration()) return;
                setEnemyState(EnemyState.ATTACK);
                if (attackKind() == Attack.GRAB) triggerAction("attack_grab");
            }
            case ATTACK -> {
                if (attackKind() == Attack.GANTRY) {
                    if (ticks == 2) gantry();
                    if (ticks >= 10) rest(20);
                    return;
                }
                if (ticks == 3) grab();
                if (ticks >= 8 && holds == null && getEnemyState() == EnemyState.ATTACK) rest(25);
                if (ticks >= HOLDS && holds != null) {
                    letGo(true);
                    rest(30);
                }
            }
            case RECOVER -> {
                if (ticks >= restFor) {
                    attackIn = new int[] {45, 35, 28}[round() - 1];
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

    private void rest(int ticks) {
        restFor = ticks;
        enter(EnemyState.RECOVER);
    }

    /** It reaches for whoever is nearest. From round 2 every third thing it does is to let a gantry by. */
    private void begin() {
        actions++;
        Attack attack = round() > 1 && actions % 3 == 0 ? Attack.GANTRY : Attack.GRAB;
        entityData.set(DATA_ATTACK, (byte) attack.ordinal());
        ServerPlayer near = foes().stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        Vec3 at = near == null ? roof().centre() : new Vec3(near.getX(), roof().centre().y, near.getZ());
        entityData.set(DATA_AT, at.toVector3f());
        Vec3 to = at.subtract(position());
        float yaw = yawOf(to.x, to.z);
        if (attack == Attack.GRAB) faceYaw(yaw);
        lockTelegraph(yaw, GRAB_RADIUS, roof().centre().y);
        enter(EnemyState.TELEGRAPH);
        if (attack == Attack.GRAB) triggerAction("telegraph_grab");
        else for (ServerPlayer foe : foes()) foe.displayClientMessage(Component.translatable("killclaude.frontier.gantry"), true);
        playEnemySound((attack == Attack.GRAB ? KcSounds.WARN_SLAM : KcSounds.WARN_LINE).value(), 1.5f, 1f);
    }

    private void grab() {
        Vec3 at = grabsAt();
        ServerPlayer caught = foes().stream().filter(foe -> foe.position().subtract(at).horizontalDistance() <= GRAB_RADIUS + 0.3 && Math.abs(foe.getY() - at.y) < 3)
                .min(Comparator.comparingDouble(foe -> foe.position().subtract(at).horizontalDistanceSqr())).orElse(null);
        playEnemySound(SoundEvents.CHAIN_HIT, 2f, 0.7f);
        if (caught == null) return;
        if (carriers.remove(caught.getUUID())) {
            // The sack instead: its claw is full.
            unwear(caught.getUUID());
            for (ServerPlayer foe : foes()) foe.displayClientMessage(Component.translatable("killclaude.boss.mail_hook.full"), true);
            fed++;
            playEnemySound(SoundEvents.BUNDLE_INSERT, 2.5f, 0.6f);
            playEnemySound(SoundEvents.IRON_GOLEM_DAMAGE, 2f, 0.7f);
            enter(EnemyState.YANKED);
            return;
        }
        held++;
        holds = caught;
        // It swings round to the side it hangs them out over, with its arm out.
        Vec3 f = dirOfYaw(roofYaw()), side = new Vec3(-f.z, 0, f.x), rel = caught.position().subtract(roof().centre());
        heldSide = rel.x * side.x + rel.z * side.z >= 0 ? 1 : -1;
        triggerAnim("claw", "hold");
    }

    /** Whoever it holds hangs out over the side. */
    private void hold() {
        if (holds == null) return;
        if (!holds.isAlive() || holds.isSpectator() || getEnemyState() != EnemyState.ATTACK) {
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

    /** Back on the roof. @param hurts it had its three seconds */
    private void letGo(boolean hurts) {
        if (holds == null) return;
        ServerPlayer was = holds;
        holds = null;
        heldSide = 0;
        triggerAnim("claw", "throw");
        // Down on the roof, a little way before it.
        Vec3 back = position().add(dirOfYaw(roofYaw()).scale(6));
        was.teleportTo(back.x, roof().centre().y, back.z);
        was.fallDistance = 0;
        if (hurts) Combat.api().damage(DamageEvent.of(this, was, KcIds.id("mail_hook_held"), DamageEvent.Kind.AREA, HELD_DAMAGE));
    }

    /** A bar across the whole roof at head height: whoever does not duck is hit. Whoever hangs in the claw is out of its way. */
    private void gantry() {
        playEnemySound(SoundEvents.ANVIL_PLACE, 2f, 0.5f);
        for (ServerPlayer foe : foes()) {
            if (foe == holds || foe.isCrouching() || !onRoof(foe.position())) continue;
            Combat.api().damage(DamageEvent.of(this, foe, KcIds.id("mail_hook_gantry"), DamageEvent.Kind.AREA, GANTRY_DAMAGE).knockback(dirOfYaw(getYRot()).scale(0.8).add(0, 0.3, 0)));
        }
    }

    private boolean onRoof(Vec3 at) {
        Vec3 rel = at.subtract(new Vec3(entityData.get(DATA_ROOF)));
        Vec3 f = dirOfYaw(roofYaw());
        Vector3f size = entityData.get(DATA_SIZE);
        return Math.abs(rel.x * f.z - rel.z * f.x) <= size.x + 1 && Math.abs(rel.x * f.x + rel.z * f.z) <= size.z + 1;
    }

    @Override
    protected void tickFreed(int ticks) {
        if (ticks == 1) {
            letGo(false);
            for (int post = 0; post < hangs.length; post++) hang(post, false);
            carriers.clear();
            List.copyOf(worn.keySet()).forEach(this::unwear);
        }
        super.tickFreed(ticks);
    }

    @Override
    public void remove(RemovalReason reason) {
        List.copyOf(worn.keySet()).forEach(this::unwear);
        if (!level().isClientSide && begun) {
            letGo(false);
            for (int post = 0; post < hangs.length; post++) hang(post, false);
        }
        super.remove(reason);
    }

    @Override
    public String hint() {
        return fed == 0 ? "hint1" : super.hint();
    }

    // ---------------------------------------------------------------- what clients see

    @Override
    public List<Mark> floorMarks(float partialTick) {
        if (getEnemyState() != EnemyState.TELEGRAPH) return List.of();
        Attack kind = attackKind();
        float progress = telegraphProgress(partialTick), y = telegraphFloorY();
        boolean flash = FloorMarks.flashes(kind.telegraph - clientTelegraphTicks(partialTick));
        if (kind == Attack.GRAB) {
            Vector3f at = entityData.get(DATA_AT);
            return List.of(Mark.disc(new Vec3(at.x, y, at.z), GRAB_RADIUS, progress, flash, 0));
        }
        // The gantry: a bar that crosses the roof from the far end to the hook.
        Vector3f middle = entityData.get(DATA_ROOF), size = entityData.get(DATA_SIZE);
        float yaw = roofYaw();
        Vec3 f = dirOfYaw(yaw);
        Vec3 from = new Vec3(middle.x, y, middle.z).add(f.scale(size.z));
        return List.of(Mark.line(from, yaw + 180, size.z * 2, size.x + 0.5f, progress, flash, 0));
    }

    @Override
    public void registerControllers(software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers) {
        super.registerControllers(controllers);
        controllers.add(new software.bernie.geckolib.animation.AnimationController<MailHookEntity>(this, "claw", 2, state -> software.bernie.geckolib.animation.PlayState.STOP)
                .triggerableAnim("hold", software.bernie.geckolib.animation.RawAnimation.begin().thenPlay("carry").thenPlayXTimes("hold", 2))
                .triggerableAnim("throw", software.bernie.geckolib.animation.RawAnimation.begin().thenPlay("throw")));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK, (byte) 0);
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
