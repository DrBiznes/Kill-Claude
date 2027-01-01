package com.killclaude.world.hub.study;

import com.killclaude.KillClaude;
import com.killclaude.ai.ModelBrain;
import com.killclaude.ai.Pretend;
import com.killclaude.ai.model.Address;
import com.killclaude.ai.model.Keys;
import com.killclaude.ai.model.Ledger;
import com.killclaude.ai.model.Money;
import com.killclaude.ai.model.Setup;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.StudyAnswerPayload;
import com.killclaude.net.StudyOfferPayload;
import com.killclaude.net.StudyPayload;
import com.killclaude.net.StudyPayload.Bell;
import com.killclaude.net.StudyPayload.KeyState;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubStudy;
import com.killclaude.rooms.content.hub.HubStudy.Control;
import com.killclaude.world.hub.gate.GateCall;
import com.killclaude.run.Says;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * What the things in Claude's study do. They change the same {@link Setup} as the page in the options, so the two can't differ. Only the
 * host's hand counts, and that is decided here. The key itself is typed on the host's own screen and never passes through this class.
 * Server thread only.
 */
public final class Study {
    private Study() {}

    private static final double[] RUN_CAPS = {0.25, 0.5, 1, 2, 3, 5, 10}, MONTH_CAPS = {1, 2, 5, 10, 20, 50, 100};
    private static final int DAYS = 14, RUNS = 12, NEAR = 14;

    /** Client side: somebody used something. Assigned by {@code StudyClient}; null is the table. */
    public static volatile Consumer<@Nullable Control> onUseHere = control -> {};

    private static final Map<UUID, StudyPayload> SENT = new HashMap<>();
    /** On their way from the playground, to be put into the study once the land stands. */
    private static final Set<UUID> EXPECTED = new HashSet<>();
    /** Asked since the game was started. Whoever closes the offer without an answer is asked again next time. */
    private static final Set<UUID> OFFERED = new HashSet<>();
    private static boolean example;
    private static Bell bell = Bell.QUIET;
    private static String line = "";
    /** Goes up when an answer still on its way no longer counts. */
    private static int asking;

    public static void init(IEventBus bus) {
        KcNetwork.onStudyAnswer = Study::answered;
        // Before the hub's own rule that furniture is only for looking at.
        bus.addListener(EventPriority.HIGH, Study::onUse);
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            SENT.remove(event.getEntity().getUUID());
            EXPECTED.remove(event.getEntity().getUUID());
        });
        bus.addListener((ServerStoppedEvent event) -> {
            SENT.clear();
            EXPECTED.clear();
            OFFERED.clear();
            example = false;
            quiet();
        });
    }

    private static void quiet() {
        bell = Bell.QUIET;
        line = "";
        asking++;
    }

    private static boolean here(@Nullable Level level) {
        return HubLayout.of(level) == HubLayout.LAND;
    }

    private static boolean isHost(ServerPlayer player) {
        return player.server.isSingleplayerOwner(player.getGameProfile());
    }

    // ---- The way there --------------------------------------------------------------------------

    /**
     * Claude at the gate offers to show the host his study, once, if nothing is set up yet.
     *
     * @return whether he did
     */
    public static boolean offer(ServerPlayer player) {
        Setup setup = Setup.get();
        if (!here(player.level()) || !isHost(player) || setup.asked || setup.on && setup.complete() || !OFFERED.add(player.getUUID())) return false;
        KcNetwork.sendToPlayer(player, StudyOfferPayload.INSTANCE);
        return true;
    }

    private static void answered(StudyAnswerPayload answer, ServerPlayer player) {
        if (!here(player.level()) || !isHost(player) || !OFFERED.contains(player.getUUID()) || Setup.get().asked) return;
        Setup.get().asked = true;
        Setup.get().save();
        if (answer.go()) {
            go(player);
        } else {
            player.sendSystemMessage(Says.chat(Component.translatable("killclaude.study.offer.without"), false));
            GateCall.show(player);
        }
    }

    /** The playground sends somebody: into the study as soon as they are on the land. {@code madeUp}: with usage nobody had. */
    public static void expect(ServerPlayer player, boolean madeUp) {
        EXPECTED.add(player.getUUID());
        example = madeUp;
        quiet();
    }

    /** To the bottom of the stairs. */
    public static void go(ServerPlayer player) {
        travel(player, HubStudy.ARRIVE, HubStudy.ARRIVE_YAW);
    }

    private static void travel(ServerPlayer player, Vec3 to, float yaw) {
        Vec3 at = HubLayout.LAND.world(to);
        player.stopRiding();
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), yaw, 0);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.playNotifySound(SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.6f, 1.2f);
    }

    // ---- Using things ---------------------------------------------------------------------------

    /** Whose block this is, on the land, or null. */
    public static @Nullable Control control(BlockPos world) {
        BlockPos pos = world.subtract(HubLayout.LAND.origin());
        for (Control c : Control.values()) if (pos.equals(c.at) || pos.equals(c.at.below())) return c;
        return null;
    }

    public static boolean table(BlockPos world) {
        BlockPos pos = world.subtract(HubLayout.LAND.origin());
        return pos.getY() == HubStudy.TABLE.getY() && Math.abs(pos.getX() - HubStudy.TABLE.getX()) <= 1 && Math.abs(pos.getZ() - HubStudy.TABLE.getZ()) <= 1;
    }

    private static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!here(event.getLevel())) return;
        Control control = control(event.getPos());
        if (control == null && !table(event.getPos())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        if (event.getLevel().isClientSide) onUseHere.accept(control);
        else if (control != null && event.getEntity() instanceof ServerPlayer player) use(player, control, player.isSecondaryUseActive());
    }

    /** @param back sneaking: the other way round */
    public static void use(ServerPlayer player, Control control, boolean back) {
        if (control == Control.BACK) {
            travel(player, HubLayout.LAND.gateMiddle().with(Direction.Axis.Y, HubLayout.LAND.gate().minY + 0.1).add(0, 0, 12), 180);
            return;
        }
        if (!isHost(player)) {
            player.displayClientMessage(Component.translatable("killclaude.study.host_only"), true);
            return;
        }
        Setup setup = Setup.get();
        SoundEvent sound = SoundEvents.UI_BUTTON_CLICK.value();
        switch (control) {
            // Opens the page on the host's own screen (StudyClient).
            case KEY -> {
                return;
            }
            case PROVIDER -> {
                setup.provider = setup.provider == Setup.Provider.ANTHROPIC ? Setup.Provider.OPENAI_STYLE : Setup.Provider.ANTHROPIC;
                sound = SoundEvents.LEVER_CLICK;
            }
            case MODEL -> {
                // Other companies' models have names, and names are typed: the page again.
                if (setup.provider != Setup.Provider.ANTHROPIC) return;
                Setup.Choice[] all = Setup.Choice.values();
                setup.choice = all[Math.floorMod(setup.choice.ordinal() + (back ? -1 : 1), all.length)];
            }
            case SWITCH -> {
                setup.on = !setup.on;
                sound = setup.on ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE;
            }
            case CAP_RUN -> setup.capRun = next(RUN_CAPS, setup.capRun, back);
            case CAP_MONTH -> setup.capMonth = next(MONTH_CAPS, setup.capMonth, back);
            case BELL -> {
                ring(player.serverLevel());
                return;
            }
            default -> {}
        }
        if (!setup.save()) player.displayClientMessage(Component.translatable("killclaude.claude.cant_save"), true);
        // What he said was said with other settings.
        if (bell != Bell.THINKING) quiet();
        ServerLevel level = player.serverLevel();
        Vec3 at = Vec3.atCenterOf(HubLayout.LAND.world(control.at));
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, 0.7f, back ? 0.8f : 1.1f);
        level.sendParticles(ParticleTypes.WAX_ON, at.x, at.y + 0.3, at.z, 5, 0.2, 0.2, 0.2, 0);
        update(player.server);
    }

    /** The next step up or down. What was typed on the page may lie between two. */
    static double next(double[] steps, double now, boolean down) {
        if (down) {
            for (int i = steps.length - 1; i >= 0; i--) if (steps[i] < now - 1e-9) return steps[i];
            return Math.min(now, steps[0]);
        }
        for (double step : steps) if (step > now + 1e-9) return step;
        return Math.max(now, steps[steps.length - 1]);
    }

    /** The Test button of the page. */
    private static void ring(ServerLevel level) {
        BlockPos at = HubLayout.LAND.world(Control.BELL.at);
        BlockState state = level.getBlockState(at);
        if (state.getBlock() instanceof BellBlock block) block.attemptToRing(level, at, state.getValue(BlockStateProperties.HORIZONTAL_FACING).getClockWise());
        if (bell == Bell.THINKING) return;
        MinecraftServer server = level.getServer();
        CompletableFuture<String> ask;
        if (!example && !Setup.get().complete()) {
            failed("killclaude.claude.incomplete");
            update(server);
            return;
        }
        try {
            ask = (example ? Pretend.brain() : ModelBrain.host()).test();
        } catch (RuntimeException e) {
            ask = CompletableFuture.failedFuture(e);
        }
        bell = Bell.THINKING;
        line = "";
        int mine = ++asking;
        update(server);
        ask.whenComplete((said, e) -> server.execute(() -> {
            if (mine != asking) return;
            if (e == null) {
                bell = Bell.ANSWERED;
                line = said;
            } else {
                KillClaude.LOGGER.warn("[claude] the bell in the study failed: {}", e.getCause() == null ? e : String.valueOf(e.getCause()));
                failed(ModelBrain.problem(e).key());
            }
            Vec3 table = Vec3.atCenterOf(HubLayout.LAND.world(HubStudy.TABLE));
            level.playSound(null, table.x, table.y, table.z, e == null ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1, 1);
            update(server);
        }));
    }

    private static void failed(String key) {
        bell = Bell.FAILED;
        line = key;
    }

    // ---- Showing it -----------------------------------------------------------------------------

    private static void tick(MinecraftServer server) {
        if (!EXPECTED.isEmpty()) {
            for (ServerPlayer player : List.copyOf(server.getPlayerList().getPlayers())) if (here(player.level()) && EXPECTED.remove(player.getUUID())) go(player);
        }
        if (server.getTickCount() % 10 == 0) update(server);
    }

    /** Sends what has changed to everybody in the room, and turns the levers to where they belong. */
    private static void update(MinecraftServer server) {
        StudyPayload now = null;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!here(player.level()) || !HubLayout.LAND.world(HubStudy.TABLE).closerToCenterThan(player.position(), NEAR)) {
                SENT.remove(player.getUUID());
                continue;
            }
            if (now == null) now = look();
            if (now.equals(SENT.put(player.getUUID(), now))) continue;
            KcNetwork.sendToPlayer(player, now);
            lever(player.serverLevel(), Control.SWITCH, now.on());
            lever(player.serverLevel(), Control.PROVIDER, now.other());
        }
    }

    private static void lever(ServerLevel level, Control control, boolean on) {
        BlockPos at = HubLayout.LAND.world(control.at);
        BlockState state = level.getBlockState(at);
        if (state.hasProperty(BlockStateProperties.POWERED) && state.getValue(BlockStateProperties.POWERED) != on) level.setBlockAndUpdate(at, state.setValue(BlockStateProperties.POWERED, on));
    }

    /** Everything as it is now, and nothing a friend shouldn't have. */
    static StudyPayload look() {
        Setup s = Setup.get();
        boolean other = s.provider != Setup.Provider.ANTHROPIC;
        Address where = s.where();
        KeyState key = where != null && Keys.of(where) != null ? KeyState.THERE : where != null && where.atHome() ? KeyState.NOT_NEEDED : KeyState.NONE;
        if (example) {
            List<Double> days = List.of(0.0, 0.21, 0.44, 0.0, 0.0, 0.63, 1.12, 0.38, 0.0, 0.42, 0.85, 0.2, 0.0, 0.57);
            return new StudyPayload(s.on, other, s.choice.ordinal(), s.planModel(), s.talkModel(), key, s.capRun, s.capMonth, 0.36, 4.82, 11.4, true, days,
                    List.of(0.21, 0.23, 0.21, 0.63, 0.4, 0.72, 0.38, 0.42, 0.44, 0.41, 0.2, 0.36), 214, 9, 412_000, 1_630_000, 96_500, bell, line);
        }
        Money money = Money.host();
        Ledger ledger = Ledger.host();
        Ledger.Sum sum = ledger.sum(30);
        return new StudyPayload(s.on, other, s.choice.ordinal(), s.planModel(), s.talkModel(), key, s.capRun, s.capMonth, money.run(), money.month(), money.total(), false,
                ledger.days(DAYS), ledger.runs(RUNS), sum.calls, sum.failed, sum.read, sum.cached, sum.wrote, bell, line);
    }

    /** For the robot and the tests. */
    public static Bell bell() {
        return bell;
    }
}
