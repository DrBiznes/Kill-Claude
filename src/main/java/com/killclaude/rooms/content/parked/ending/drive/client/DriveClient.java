package com.killclaude.rooms.content.parked.ending.drive.client;

import com.killclaude.camera.client.CameraClient;
import com.killclaude.rooms.content.parked.ending.EndingModule;
import com.killclaude.rooms.content.parked.ending.drive.DrivePayload;
import com.killclaude.rooms.content.parked.ending.drive.GuardianRideEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** At the controls of a machine: the mouse buttons are its fists, and the camera stands well behind it. */
public final class DriveClient {
    private DriveClient() {}

    private static final float DISTANCE = 9;
    /** What the camera was before getting in. Null while on foot. */
    private static @Nullable CameraType before;

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(EndingModule.RIDE.get(), GuardianRideRenderer::new));
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.HIGHEST, DriveClient::onClick);
        bus.addListener(EventPriority.HIGHEST, (ClientTickEvent.Pre event) -> tick(Minecraft.getInstance()));
        bus.addListener((CalculateDetachedCameraDistanceEvent event) -> {
            if (GuardianRideEntity.isDriving(event.getCamera().getEntity())) event.setDistance(DISTANCE);
        });
        // They sit inside.
        bus.addListener((RenderPlayerEvent.Pre event) -> {
            if (GuardianRideEntity.isDriving(event.getEntity())) event.setCanceled(true);
        });
    }

    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (!GuardianRideEntity.isDriving(Minecraft.getInstance().player)) return;
        event.setSwingHand(false);
        event.setCanceled(true);
        // The game asks once for each hand.
        if (event.isAttack() || event.isUseItem() && event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND) {
            PacketDistributor.sendToServer(new DrivePayload(event.isUseItem()));
        }
    }

    private static void tick(Minecraft mc) {
        boolean driving = GuardianRideEntity.isDriving(mc.player);
        if (driving && before == null) {
            before = CameraClient.vanilla();
            CameraClient.vanilla(CameraType.THIRD_PERSON_BACK);
        } else if (!driving && before != null) {
            CameraClient.vanilla(before);
            before = null;
        }
        // The click itself has been counted. Held weapons ask whether the button is down, and they are put away.
        if (driving) {
            mc.options.keyAttack.setDown(false);
            mc.options.keyUse.setDown(false);
        }
    }
}
