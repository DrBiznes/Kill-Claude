package com.killclaude.meta.unlock;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.run.RunEvents;
import java.util.function.Consumer;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Wires the unlocks. After the combat core. */
public final class UnlockModule {
    private UnlockModule() {}

    /** Wired by client.UnlockClient. */
    public static volatile Consumer<UnlockedPayload> onUnlocked = payload -> {};

    /** Wired by client.UnlockClient. */
    public static volatile Runnable onShow = () -> {};

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(UnlockedPayload.TYPE, UnlockedPayload.CODEC, (payload, ctx) -> onUnlocked.accept(payload))
                .playToClient(ShowAchievementsPayload.TYPE, ShowAchievementsPayload.CODEC, (payload, ctx) -> onShow.run())
                .playToClient(Ledger.Open.TYPE, Ledger.Open.CODEC, (payload, ctx) -> Ledger.onOpen.run()));
        Ledger.init();
        // Ours are the only achievements anybody reads of: in every save, also an old one and a server's.
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> event.getServer().getGameRules().getRule(GameRules.RULE_ANNOUNCE_ADVANCEMENTS).set(false, event.getServer()));
        RunEvents.listen(DeedWatch::told);
        Combat.api().registerTrigger(TriggerType.ON_KILL, DeedWatch::killed);
        Combat.api().registerTrigger(TriggerType.ON_HIT, DeedWatch::hit);
        Combat.api().registerTrigger(TriggerType.ON_CRIT, DeedWatch::crit);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> DeedWatch.tick());
        // Before the profiles are forgotten.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, (ServerStoppedEvent event) -> DeedWatch.stopped());
    }
}
