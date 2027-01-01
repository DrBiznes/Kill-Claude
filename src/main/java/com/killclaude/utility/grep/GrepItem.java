package com.killclaude.utility.grep;

import com.killclaude.combat.weapon.KitFx;
import com.killclaude.utility.UtilityItem;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Grep (docs/UTILITIES.md): a pulse, and for 15 s its user sees enemies, unopened chests and secrets through walls. */
public final class GrepItem extends UtilityItem {
    public GrepItem(Properties properties) {
        super(properties);
    }

    /** Its own registries and listeners; {@code UtilityModule} calls it once. */
    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(GrepPayload.TYPE, GrepPayload.CODEC, (payload, ctx) -> GrepPayload.onReceive.accept(payload)));
        Greps.init(NeoForge.EVENT_BUS);
    }

    @Override
    protected Use use(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (Greps.active(player)) {
            player.displayClientMessage(Component.translatable("killclaude.grep.already"), true);
            return Use.FAILED;
        }
        List<GrepPayload.Mark> found = Greps.find(player);
        if (found.isEmpty()) {
            player.displayClientMessage(Component.translatable("killclaude.grep.nothing"), true);
            return Use.FAILED;
        }
        Greps.start(player, found);
        long enemies = found.stream().filter(m -> m.kind() == GrepPayload.ENEMY).count();
        long chests = found.stream().filter(m -> m.kind() == GrepPayload.CHEST || m.kind() == GrepPayload.HIDDEN_CHEST).count();
        player.displayClientMessage(Component.translatable("killclaude.grep.found", enemies, chests, found.size() - enemies - chests), true);
        // Only they hear the answer.
        player.playNotifySound(SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0f, 1.8f);
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.4f, 1.2f);
        KitFx.particles(player.serverLevel(), ParticleTypes.SONIC_BOOM, player.position().add(0, 0.2, 0), 1, 0, 0);
        return Use.SPENT;
    }
}
