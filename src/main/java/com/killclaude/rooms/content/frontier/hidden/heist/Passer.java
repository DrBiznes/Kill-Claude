package com.killclaude.rooms.content.frontier.hidden.heist;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.PlayerAlly;
import com.killclaude.items.tool.HookTarget;
import com.killclaude.rooms.content.frontier.FrontierModule;
import com.killclaude.rooms.level.Site;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * What stands beside the line and matters, as the train goes past it (README §5e). To whoever is on the train it comes from ahead at the
 * land's own pace, and both sides move it by the same rule, so that nobody sees it anywhere but where it is.
 *
 * <ul>
 *   <li>{@link Kind#POST}: a yellow lamp, and an arm a mail sack hangs from. The sack is a {@link MailSackEntity} that goes along.</li>
 *   <li>{@link Kind#HOOKS}: a bridge over the line with green lamps and a hook under it. The Hookshot takes hold of it and it takes you along.</li>
 *   <li>{@link Kind#ARM}: a red arm over one half of a roof. It hits whoever it touches: stand on the other half, duck or jump over it.</li>
 *   <li>{@link Kind#LAMP}: a lamp on a tunnel's wall.</li>
 * </ul>
 */
public final class Passer extends LivingEntity implements HookTarget, PlayerAlly {
    public enum Kind { POST, HOOKS, ARM, LAMP }

    /** The arm: from the middle of the roof out to its mast, and how high over the roof its middle is. Under it there is room for whoever ducks. */
    public static final double ARM_LONG = 7.5, ARM_HIGH = 1.8;
    private static final double ARM_THICK = 0.22;
    private static final float ARM_HURTS = 4;
    /** How often an arm has hit somebody since the game started: robots and tests ask. */
    public static int armHits;

    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(Passer.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> SIDE = SynchedEntityData.defineId(Passer.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> TALL = SynchedEntityData.defineId(Passer.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> GOES = SynchedEntityData.defineId(Passer.class, EntityDataSerializers.VECTOR3);

    private static final EntityDataAccessor<Boolean> LIGHT = SynchedEntityData.defineId(Passer.class, EntityDataSerializers.BOOLEAN);

    private int life;
    private final Set<UUID> hit = new HashSet<>();

    public Passer(EntityType<? extends Passer> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
        setNoGravity(true);
    }

    /**
     * @param at   the point that matters: the loop of the sack, the hook, or the middle of the roof the arm sweeps, at the arm's height
     * @param goes blocks a tick
     * @param side which side of the line it stands on: 1 is to the right of the way it goes, -1 to the left. {@link Kind#HOOKS} stands on both
     * @param tall from there down to the ground
     */
    public static Passer send(ServerLevel level, Kind kind, Vec3 at, Vec3 goes, int side, double tall, int life) {
        Passer passer = new Passer(FrontierModule.PASSER.get(), level);
        passer.entityData.set(KIND, (byte) kind.ordinal());
        passer.entityData.set(SIDE, (byte) side);
        passer.entityData.set(TALL, (float) tall);
        passer.entityData.set(GOES, goes.toVector3f());
        passer.life = life;
        passer.moveTo(at.x, at.y, at.z);
        passer.addTag(Site.RUN_TAG);
        level.addFreshEntity(passer);
        return passer;
    }

    /** A post with a sack on it, gone after so many ticks. */
    public static MailSackEntity mail(ServerLevel level, Vec3 loop, Vec3 goes, int side, double tall, int life, double lowest) {
        send(level, Kind.POST, loop, goes, side, tall, life);
        return MailSackEntity.hang(level, loop, goes, life, lowest);
    }

    public Kind kind() {
        return Kind.values()[entityData.get(KIND)];
    }

    public int side() {
        return entityData.get(SIDE);
    }

    public float tall() {
        return entityData.get(TALL);
    }

    /** With its lamps out, the hook under a bridge holds nobody. */
    public boolean lit() {
        return entityData.get(LIGHT);
    }

    public void light(boolean on) {
        entityData.set(LIGHT, on);
    }

    public Vec3 goes() {
        return new Vec3(entityData.get(GOES));
    }

    /** To the right of the way it goes. */
    public Vec3 right() {
        Vec3 way = goes().normalize();
        return new Vec3(-way.z, 0, way.x);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 was = position();
        setPos(was.add(goes()));
        if (!(level() instanceof ServerLevel level)) return;
        if (kind() == Kind.ARM) sweep(level, was);
        if (tickCount > life) discard();
    }

    private void sweep(ServerLevel level, Vec3 was) {
        Vec3 out = right().scale(side() * ARM_LONG);
        AABB box = new AABB(was, was.add(out)).minmax(new AABB(position(), position().add(out))).inflate(0.1, ARM_THICK, 0.1);
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative() || !player.isAlive() || !player.getBoundingBox().intersects(box) || !hit.add(player.getUUID())) continue;
            armHits++;
            level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 1f, 0.6f);
            Combat.api().damage(DamageEvent.of(null, player, KcIds.id("signal_arm"), DamageEvent.Kind.AREA, ARM_HURTS).noCrit().knockback(goes().normalize().scale(0.5).add(0, 0.2, 0)));
        }
    }

    // ---- For the hook ----------------------------------------------------------------------------

    @Override
    public Answer hooked(ServerPlayer player, boolean marked) {
        return canHook(player) ? Answer.REEL : Answer.SLIP;
    }

    @Override
    public boolean canHook(Player player) {
        return kind() == Kind.HOOKS && lit() && !isRemoved() && player.level() == level();
    }

    @Override
    public boolean comesToYou() {
        return false;
    }

    @Override
    public double cone() {
        return 9;
    }

    @Override
    public Vec3 aimPoint() {
        return position();
    }

    @Override
    public Vec3 hookPoint() {
        return position();
    }

    @Override
    public boolean holdsHook() {
        return !isRemoved() && lit();
    }

    // ---- A thing and not a creature --------------------------------------------------------------

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(KIND, (byte) 0);
        builder.define(SIDE, (byte) 1);
        builder.define(TALL, 8f);
        builder.define(LIGHT, true);
        builder.define(GOES, new Vector3f());
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        Vec3 off = new Vec3(x, y, z).subtract(position());
        setPos(position().add(off.scale(off.length() > 3 ? 1 : 0.1)));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public void travel(Vec3 way) {}

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public void push(Entity entity) {}

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return List.of();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {}

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }
}
