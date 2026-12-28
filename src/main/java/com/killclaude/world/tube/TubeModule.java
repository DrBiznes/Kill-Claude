package com.killclaude.world.tube;

import com.killclaude.KillClaude;
import com.killclaude.net.KcNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Mail tube wiring. */
public final class TubeModule {
    private TubeModule() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    /** Both sides know where a rider is, so the position is never sent. */
    public static final DeferredHolder<EntityType<?>, EntityType<TubeRideEntity>> RIDE = ENTITIES.register("tube_ride",
            () -> EntityType.Builder.<TubeRideEntity>of(TubeRideEntity::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).passengerAttachments(0f).clientTrackingRange(16).updateInterval(Integer.MAX_VALUE).noSave().noSummon().fireImmune().build("tube_ride"));

    /** Claude with the mailbag. Never saved: where he is, {@link Mailman} knows. */
    public static final DeferredHolder<EntityType<?>, EntityType<MailmanEntity>> MAILMAN = ENTITIES.register("mailman",
            () -> EntityType.Builder.of(MailmanEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).fireImmune().noSave().clientTrackingRange(8).build("mailman"));

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(MAILMAN.get(), Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.32).build()));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar(KcNetwork.VERSION).playToServer(TubePickPayload.TYPE, TubePickPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) Tubes.pick(player, payload.stop());
        }));
        Tubes.init(NeoForge.EVENT_BUS);
    }
}
