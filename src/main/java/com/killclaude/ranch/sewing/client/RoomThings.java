package com.killclaude.ranch.sewing.client;

import com.killclaude.ranch.client.RanchModel;
import com.killclaude.ranch.sewing.Sewing;
import com.killclaude.ranch.sewing.SewingSpot;
import com.killclaude.rooms.content.hub.HubLayout;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** The loom, the sewing machine, the dye pot and the mirror, each over the unseen blocks one clicks ({@link SewingSpot}). */
final class RoomThings {
    private RoomThings() {}

    private static final double SEEN_FROM = 48;
    /** What is in the pot and on the loom before anybody has used them. */
    private static final int WATER = 0x5AA9C7, LINEN = 0xE8DDC4;

    private static final Map<SewingSpot, RanchModel> THINGS = new EnumMap<>(Map.of(SewingSpot.MACHINE, new RanchModel("ranch_sewing_machine").blend(2), SewingSpot.LOOM, new RanchModel("ranch_loom").blend(2),
            SewingSpot.POT, new RanchModel("ranch_dye_pot").blend(2), SewingSpot.MIRROR, new RanchModel("ranch_mirror").blend(2)));
    /** How often each does its part when it is used once. */
    private static final Map<String, Integer> TIMES = Map.of("sew", 2, "weave", 2, "stir", 3);
    private static int dye = WATER, cloth = LINEN;

    static void init(IEventBus bus) {
        bus.addListener(RoomThings::render);
        bus.addListener((RenderHighlightEvent.Block event) -> {
            ClientLevel level = Minecraft.getInstance().level;
            // The block is not to be seen, so its edges aren't either.
            if (level != null && SewingSpot.of(level, event.getTarget().getBlockPos()) != null) event.setCanceled(true);
        });
    }

    static void used(Sewing.Used used) {
        if (used.colour() != 0 && used.spot() == SewingSpot.POT) dye = used.colour();
        if (used.colour() != 0 && used.spot() == SewingSpot.LOOM) cloth = used.colour();
        THINGS.get(used.spot()).play(used.how(), TIMES.getOrDefault(used.how(), 1));
    }

    private static void render(RenderLevelStageEvent event) {
        Minecraft game = Minecraft.getInstance();
        ClientLevel level = game.level;
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || level == null || HubLayout.of(level) != HubLayout.LAND) return;
        Vec3 eye = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
        PoseStack pose = event.getPoseStack();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (SewingSpot spot : SewingSpot.values()) {
            BlockPos at = HubLayout.LAND.world(spot.at());
            if (!at.closerToCenterThan(eye, SEEN_FROM) || !event.getFrustum().isVisible(new AABB(at).inflate(0.6, 1, 0.6)) || !level.getBlockState(at).is(Blocks.BARRIER)) continue;
            pose.pushPose();
            pose.translate(at.getX() + 0.5 - eye.x, at.getY() - eye.y, at.getZ() + 0.5 - eye.z);
            // The models look north. The mirror does too, and the rest looks east, into the room.
            if (spot != SewingSpot.MIRROR) pose.mulPose(Axis.YP.rotationDegrees(-90));
            THINGS.get(spot).tint(bone -> switch (spot) {
                case POT -> bone.equals("dye") || bone.equals("drips") || bone.startsWith("bubble") ? dye : 0;
                case LOOM -> bone.equals("cloth") ? cloth : 0;
                default -> 0;
            }).draw(pose, buffers, LevelRenderer.getLightColor(level, at), partial);
            pose.popPose();
        }
        buffers.endBatch();
    }
}
