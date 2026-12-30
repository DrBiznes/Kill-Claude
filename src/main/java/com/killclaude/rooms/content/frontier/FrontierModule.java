package com.killclaude.rooms.content.frontier;

import com.killclaude.KillClaude;
import com.killclaude.rooms.content.frontier.built.few_shot.FewShot;
import com.killclaude.rooms.content.frontier.hidden.heist.MailSackEntity;
import com.killclaude.rooms.content.frontier.hidden.heist.Passer;
import com.killclaude.rooms.content.frontier.hidden.short_fuse.Dynamite;
import com.killclaude.rooms.content.frontier.hidden.short_fuse.FuseStick;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Single entry point for The Frontier's wiring, called once from {@link com.killclaude.KillClaude}. */
public final class FrontierModule {
    private FrontierModule() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    /** Not saved: whoever needs one makes it. Minecraft's horse in size and seat, so that our own model can take its place. */
    public static final DeferredHolder<EntityType<?>, EntityType<FrontierHorse>> HORSE = ENTITIES.register("frontier_horse",
            () -> EntityType.Builder.<FrontierHorse>of(FrontierHorse::new, MobCategory.MISC).sized(1.3964844f, 1.6f).eyeHeight(1.52f).passengerAttachments(1.44375f)
                    .clientTrackingRange(12).noSave().build("frontier_horse"));

    /** The targets, which bring no glow of their own. */
    public static final DeferredHolder<EntityType<?>, EntityType<TinEntity>> TIN = ENTITIES.register("tin_target",
            () -> EntityType.Builder.<TinEntity>of(TinEntity::new, MobCategory.MISC).sized(0.6f, 0.8f).clientTrackingRange(10).updateInterval(1).noSave().build("tin_target"));
    /** The Barker, Odds-On and his horse, which do. */
    public static final DeferredHolder<EntityType<?>, EntityType<TinEntity>> TIN_MACHINE = ENTITIES.register("tin_machine",
            () -> EntityType.Builder.<TinEntity>of(TinEntity::new, MobCategory.MISC).sized(1.2f, 2f).clientTrackingRange(12).updateInterval(1).noSave().build("tin_machine"));

    public static final DeferredHolder<EntityType<?>, EntityType<FuseStick>> FUSE_STICK = ENTITIES.register("fuse_stick",
            () -> EntityType.Builder.<FuseStick>of(FuseStick::new, MobCategory.MISC).sized(0.4f, 0.4f).clientTrackingRange(8).updateInterval(2).noSave().build("fuse_stick"));

    /** The Heist's mail sacks, and what stands beside its line. */
    public static final DeferredHolder<EntityType<?>, EntityType<MailSackEntity>> MAIL_SACK = ENTITIES.register("mail_sack",
            () -> EntityType.Builder.<MailSackEntity>of(MailSackEntity::new, MobCategory.MISC).sized(0.9f, 1.2f).clientTrackingRange(10).updateInterval(1).noSave().fireImmune().build("mail_sack"));
    public static final DeferredHolder<EntityType<?>, EntityType<Passer>> PASSER = ENTITIES.register("heist_passer",
            () -> EntityType.Builder.<Passer>of(Passer::new, MobCategory.MISC).sized(1f, 1f).clientTrackingRange(10).updateInterval(2).noSave().fireImmune().build("heist_passer"));

    public static final DeferredItem<Dynamite> DYNAMITE = ITEMS.register("dynamite", () -> new Dynamite(new Item.Properties().stacksTo(Dynamite.MOST)));

    public static final DeferredItem<RanchCarrotItem> CARROT = ITEMS.register("ranch_carrot", () -> new RanchCarrotItem(new Item.Properties().stacksTo(RanchCarrotItem.MOST)));

    /**
     * The Pea Shooter, Few-Shot's tool (README §5a): a .22 gallery rifle on Iron's Arms, which finds its model by its name. Six in
     * it, 0.8 s to load, one shot at a time and exactly where you aim. It hurts nobody: {@link FewShot} hears the shot and
     * says what tin it rang. Lent at the counter and handed back at the door.
     */
    public static final DeferredItem<io.redspace.irons_artifice.item.GunItem> PEA_SHOOTER = ITEMS.registerItem("pea_shooter",
            properties -> new io.redspace.irons_artifice.item.GunItem(properties, peaShooter()));

    private static io.redspace.irons_artifice.gun.GunProfile peaShooter() {
        return io.redspace.irons_artifice.gun.GunProfile.builder(FewShot.LOADS, 0, FewShot.RELOAD_TICKS, io.redspace.irons_artifice.data.FireMode.SEMI,
                        io.redspace.irons_artifice.gun.ArmPoseKind.RIFLE,
                        io.redspace.irons_artifice.data.ShotComponentTemplate.builder(0, 0, 0, FewShot.BETWEEN_TICKS, io.redspace.irons_artifice.data.RecoilProfile.of(1.2f, .3f, 1.3f, 4096))
                                .gunshotSound(
                                        io.redspace.irons_artifice.client.sounds.GunShotSoundSettings.standardShot(io.redspace.irons_artifice.registry.IronsArtificeSounds.CLOCKWORK_RIFLE_SHOOT, 1.9f),
                                        io.redspace.irons_artifice.client.sounds.GunShotSoundSettings.standardEcho(io.redspace.irons_artifice.registry.IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 1.8f),
                                        io.redspace.irons_artifice.data.PlayableSound.holder(net.minecraft.sounds.SoundEvents.DISPENSER_FAIL))
                                .build())
                .build();
    }

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(HORSE.get(), FrontierHorse.attributes().build());
            event.put(MAIL_SACK.get(), net.minecraft.world.entity.LivingEntity.createLivingAttributes().build());
            event.put(PASSER.get(), net.minecraft.world.entity.LivingEntity.createLivingAttributes().build());
        });
        modBus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) -> event.registrar("1").playToServer(SpurPayload.TYPE, SpurPayload.CODEC, (payload, context) -> {
            if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) RanchCarrotItem.spur(player);
        }));
        FrontierWalk.init();
        FewShot.init();
    }
}
