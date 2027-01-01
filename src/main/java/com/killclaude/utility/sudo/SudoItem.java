package com.killclaude.utility.sudo;

import com.killclaude.utility.UtilityItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** sudo (docs/UTILITIES.md): 8 s with no reloading and no waiting for wand big spells or melee specials. */
public final class SudoItem extends UtilityItem {
    public SudoItem(Properties properties) {
        super(properties);
    }

    /** Its own registries and listeners; {@code UtilityModule} calls it once. */
    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(TimerPayload.TYPE, TimerPayload.CODEC, (payload, ctx) -> TimerPayload.onReceive.accept(payload)));
        Sudo.init(NeoForge.EVENT_BUS);
    }

    @Override
    protected Use use(ServerPlayer player, ItemStack stack, boolean secondary) {
        if (Sudo.active(player)) {
            player.displayClientMessage(Component.translatable("killclaude.sudo.already"), true);
            return Use.FAILED;
        }
        Sudo.start(player);
        return Use.SPENT;
    }
}
