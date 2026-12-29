package com.killclaude.sound.client;

import com.killclaude.sound.Jukebox;
import com.killclaude.sound.SoundModule;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Wires what the music needs on the player's side. */
public final class SoundClient {
    private SoundClient() {}

    public static void init(IEventBus modBus) {
        MenuMusic.init(modBus);
        GameMusic.init();
        Ambience.init();
        Jukebox.onNow = GameMusic::record;
        SoundModule.sounding = GameMusic::playing;
        SoundModule.entrance = () -> GameMusic.entrance().name();
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(Jukebox.ENTITY.get(), context -> new JukeboxRenderer()));
        // Before the weapons, which would swing or shoot instead.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, SoundClient::onClick);
    }

    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isUseItem() || mc.player == null || mc.level == null || mc.player.isSpectator()) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockState state = mc.level.getBlockState(hit.getBlockPos());
        if (!state.is(Jukebox.BLOCK.get())) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        event.getKeyMapping().setDown(false);
        BlockPos foot = state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER ? hit.getBlockPos().below() : hit.getBlockPos();
        mc.setScreen(new JukeboxScreen(foot.immutable()));
    }
}
