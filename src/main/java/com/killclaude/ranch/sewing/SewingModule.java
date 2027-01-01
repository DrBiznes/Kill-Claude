package com.killclaude.ranch.sewing;

import com.killclaude.net.KcNetwork;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.rooms.content.hub.RanchSewing;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.RanchStation;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Wires the sewing room. */
public final class SewingModule {
    private SewingModule() {}

    public static void init(IEventBus modBus) {
        Building.SEWING_ROOM.openUp();
        RanchLook.paint(Building.SEWING_ROOM, RanchSewing::paint);
        RanchStation.more(SewingStation::buttons);
        RanchBook.teach(RanchBook.Step.SEW);
        RanchBook.teach(RanchBook.Step.DYE);
        modBus.addListener((RegisterPayloadHandlersEvent event) -> Sewing.register(event.registrar(KcNetwork.VERSION)));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, Sewing::onUseBlock);
    }
}
