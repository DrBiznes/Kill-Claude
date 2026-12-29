package com.killclaude.world.hub.keepsakes.client;

import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubLighthouse;
import com.killclaude.world.hub.keepsakes.Curator;
import com.killclaude.world.hub.study.client.Holo;
import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Draws what a player keeps in the hub's buildings (docs/HUB.md §4c), for each player their own. */
public final class KeepsakesClient {
    private KeepsakesClient() {}

    static final Figures FIGURES = new Figures();

    public static void init() {
        NeoForge.EVENT_BUS.addListener(KeepsakesClient::render);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            if (Minecraft.getInstance().isPaused()) return;
            FIGURES.tick();
            BestiaryScreen.FIGURES.tick();
            KeepersCorner.tick();
        });
        Curator.onOpen = () -> Minecraft.getInstance().setScreen(new BestiaryScreen());
        // Before the weapons, which take a click for themselves.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, KeepsakesClient::onClick);
    }

    private static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || HubLayout.of(mc.level) != HubLayout.LAND) return;
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Holo h = new Holo(event.getPoseStack(), buffers, camera);
        Vec3 look = new Vec3(event.getCamera().getLookVector());
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MuseumCases.render(h, buffers, camera, look, partial);
        BossGallery.render(h, buffers, camera, look, partial);
        TrophyShelves.render(h, buffers, camera, look, partial);
        LogBook.renderShelves(h, buffers, camera);
        KeepersCorner.render(h, buffers, camera, partial);
        Lighting.setupLevel();
    }

    /** The keeper's log is each player's own, so the server never hears of it. */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isUseItem() || mc.player == null || mc.player.isSpectator() || HubLayout.of(mc.level) != HubLayout.LAND) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(HubLayout.LAND.world(HubLighthouse.LOG))) return;
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        event.getKeyMapping().setDown(false);
        LogBook.open();
    }

    // ---- Shared by the places -------------------------------------------------------------------

    static boolean near(BlockPos middle, Vec3 camera, double far) {
        return HubLayout.LAND.world(middle).closerToCenterThan(camera, far);
    }

    static int light(BlockPos at) {
        return LevelRenderer.getLightColor(Minecraft.getInstance().level, at);
    }

    /** A block that isn't there, {@code wide} and {@code high} of its size, around the middle of {@code at}'s floor. */
    static void block(Holo h, MultiBufferSource buffers, BlockState state, Vec3 at, float wide, float high, int light) {
        h.still(at);
        h.pose.scale(wide, high, wide);
        h.pose.translate(-0.5, 0, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, h.pose, buffers, light, OverlayTexture.NO_OVERLAY);
        h.end();
    }

    /** How well somebody looks at a point: the distance beside it, or a lot if it is behind them or farther than {@code far}. */
    static double beside(Vec3 camera, Vec3 look, Vec3 at, double far) {
        Vec3 to = at.subtract(camera);
        double along = to.dot(look);
        return along <= 0 || along > far ? 1e9 : to.subtract(look.scale(along)).length();
    }
}
