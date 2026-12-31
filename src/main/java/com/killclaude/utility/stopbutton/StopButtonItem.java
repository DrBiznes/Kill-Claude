package com.killclaude.utility.stopbutton;

import com.killclaude.KillClaude;
import com.killclaude.camera.Films;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.items.PackRules;
import com.killclaude.physics.Push;
import com.killclaude.utility.UtilityItem;
import com.killclaude.utility.UtilityModule;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Stop Button (docs/UTILITIES.md): the panic button. Every enemy shot in the room is gone and enemies near you are thrown back.
 * No damage. A press with no shot in the air and nothing near costs nothing.
 */
public final class StopButtonItem extends UtilityItem {
    /** How far a shot may be and still count as in the room. */
    public static final double CLEAR_RANGE = 40;
    /** Who is shoved. */
    public static final double SHOVE_RANGE = 7;
    /** Speed given to a light enemy and to any other, outwards and up. Knockback resistance takes from both. */
    private static final double LIGHT_OUT = 1.5, LIGHT_UP = 0.5, OUT = 1.0, UP = 0.35;

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    /** The button that slams down, and the ring. Only a sight: gone in under a second, never saved. */
    public static final DeferredHolder<EntityType<?>, EntityType<StopButtonSlamEntity>> SLAM = ENTITIES.register("stop_button_slam",
            () -> EntityType.Builder.<StopButtonSlamEntity>of(StopButtonSlamEntity::new, MobCategory.MISC)
                    .sized(4, 1.5f).clientTrackingRange(6).updateInterval(20).noSave().noSummon().fireImmune().build("stop_button_slam"));

    public StopButtonItem(Properties properties) {
        super(properties);
    }

    /** Its own registries and listeners; {@code UtilityModule} calls it once. */
    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
    }

    /** Sees that they have at least one: into the hotbar, or at their feet for them alone if it is full (docs/UTILITIES.md §3). */
    public static void topUp(ServerPlayer player) {
        Item button = UtilityModule.STOP_BUTTON.get();
        if (player.getInventory().contains(stack -> stack.is(button)) || player.containerMenu.getCarried().is(button)) return;
        PackRules.give(player, new ItemStack(button));
    }

    @Override
    protected Use use(ServerPlayer player, ItemStack stack, boolean secondary) {
        ServerLevel level = player.serverLevel();
        Vec3 at = player.position().add(0, 0.9, 0);
        List<Entity> shots = level.getEntities((Entity) null, new AABB(at, at).inflate(CLEAR_RANGE),
                e -> e instanceof KcEnemyProjectile && e.isAlive() && e.position().distanceTo(at) <= CLEAR_RANGE);
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(SHOVE_RANGE),
                e -> KitTargeting.isValidTarget(player, e) && e.getBoundingBox().getCenter().distanceTo(at) - e.getBbWidth() / 2 <= SHOVE_RANGE
                        && open(level, player, at, e.getBoundingBox().getCenter()));
        // A loose thing it can throw is something to do as well: everything that slams moves a crate (GAME_DESIGN §1b).
        int moved = Push.blast(level, at, SHOVE_RANGE, LooseHits.PULSE, player);
        if (shots.isEmpty() && near.isEmpty() && moved == 0) return Use.FAILED;

        for (Entity shot : shots) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, shot.getX(), shot.getY() + 0.2, shot.getZ(), 3, 0.05, 0.05, 0.05, 0.05);
            KitFx.particles(level, KitFx.TEAL, shot.position().add(0, 0.2, 0), 4, 0.15, 0);
            shot.discard();
        }
        near.forEach(e -> shove(player, e));

        StopButtonSlamEntity.slam(level, player);
        // The click of a big button, what it lands on, and everything powering down.
        KitFx.sound(player, SoundEvents.STONE_BUTTON_CLICK_ON, 2.0f, 0.5f);
        KitFx.sound(player, SoundEvents.ANVIL_LAND, 0.6f, 0.7f);
        KitFx.sound(player, SoundEvents.BEACON_DEACTIVATE, 1.2f, 1.6f);
        KitFx.sound(player, SoundEvents.WIND_CHARGE_BURST.value(), 1.0f, 0.8f);
        Films.shake(player, 0.6f);
        return Use.SPENT;
    }

    private static boolean open(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    private static void shove(ServerPlayer player, LivingEntity e) {
        // A boss stays where its fight has put it.
        if (e instanceof BossEntity) return;
        double give = 1 - Math.clamp(e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
        if (give <= 0) return;
        boolean light = e instanceof KcEnemy enemy && enemy.isLaunchable();
        Vec3 away = e.position().subtract(player.position()).multiply(1, 0, 1);
        Vec3 way = away.lengthSqr() > 1e-4 ? away.normalize() : new Vec3(1, 0, 0);
        double out = (light ? LIGHT_OUT : OUT) * give, up = (light ? LIGHT_UP : UP) * give;
        e.setDeltaMovement(way.x * out, up, way.z * out);
        e.hasImpulse = true;
        e.hurtMarked = true;
    }
}
