package com.killclaude.combat.belt;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitTargeting;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/** Belt wiring, and what a press does to whoever is under it. */
public final class Belts {
    private Belts() {}

    /** What a press is called in the damage it does. */
    public static final ResourceLocation PRESS = KcIds.id("press");

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(KillClaude.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredBlock<BeltBlock> BELT = BLOCKS.registerBlock("belt", BeltBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BROWN).strength(-1.0f, 3600000.0f).noLootTable().sound(SoundType.COPPER));

    /** Not saved: whoever put it there puts it back. */
    public static final DeferredHolder<EntityType<?>, EntityType<BeltSwitchEntity>> SWITCH = ENTITIES.register("belt_switch",
            () -> EntityType.Builder.<BeltSwitchEntity>of(BeltSwitchEntity::new, MobCategory.MISC)
                    .sized(1.1f, 1.1f).clientTrackingRange(8).updateInterval(2).noSave().fireImmune().build("belt_switch"));

    static {
        ITEMS.registerSimpleBlockItem(BELT);
    }

    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(SWITCH.get(), LivingEntity.createLivingAttributes().build()));
    }

    /** @param by who gets the kills, or null */
    public static void press(ServerLevel level, AABB under, @Nullable ServerPlayer by) {
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, under)) {
            Vec3 out = target.position().subtract(under.getCenter()).multiply(1, 0, 1);
            out = out.lengthSqr() < 1e-4 ? Vec3.ZERO : out.normalize();
            if (target instanceof Player player) {
                if (player.isSpectator()) continue;
                Combat.api().damage(DamageEvent.of(null, player, PRESS, DamageEvent.Kind.AREA, BeltTuning.PRESS_PLAYER_DAMAGE).noCrit().knockback(out.scale(0.8).add(0, 0.2, 0)));
            } else if (!(target instanceof BeltSwitchEntity) && KitTargeting.isValidTarget(by, target)) {
                if (target instanceof PressTarget special) special.onPress();
                Combat.api().damage(DamageEvent.of(by, target, PRESS, DamageEvent.Kind.AREA, BeltTuning.PRESS_DAMAGE).noCrit().proc(0, DamageEvent.MAX_PROC_DEPTH));
            }
        }
    }
}
