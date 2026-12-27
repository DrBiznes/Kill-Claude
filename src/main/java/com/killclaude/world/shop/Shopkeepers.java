package com.killclaude.world.shop;

import com.killclaude.KillClaude;
import com.killclaude.net.KcNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registers the shopkeeper. {@code rooms/level/ShopStaff} puts one behind every counter of a run. */
public final class Shopkeepers {
    private Shopkeepers() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ShopkeeperEntity>> SHOPKEEPER = ENTITIES.register("shopkeeper",
            () -> EntityType.Builder.of(ShopkeeperEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).fireImmune().noSave()
                    .clientTrackingRange(6).build("killclaude:shopkeeper"));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        ShopkeeperStation.init();
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(SHOPKEEPER.get(),
                Mob.createMobAttributes().add(Attributes.KNOCKBACK_RESISTANCE, 1).build()));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(KcNetwork.VERSION).playToServer(PokePayload.TYPE, PokePayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player && !player.isSpectator() && player.level().getEntity(payload.entity()) instanceof ShopkeeperEntity keeper
                    && player.canInteractWithEntity(keeper, 1)) keeper.skipAttackInteraction(player);
        }));
    }
}
