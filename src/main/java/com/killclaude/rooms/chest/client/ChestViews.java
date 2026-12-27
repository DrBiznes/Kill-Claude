package com.killclaude.rooms.chest.client;

import com.killclaude.KcIds;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import com.killclaude.rooms.chest.ChestBlock;
import com.killclaude.rooms.chest.ChestBlockEntity;
import com.killclaude.rooms.chest.ChestKind;
import com.killclaude.rooms.chest.ChestPayload;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/** Every chest as it is for us, how its model moves, and the sounds that go with it. Client thread only. */
final class ChestViews {
    private ChestViews() {}

    /** The lid stirs when we are this close. */
    private static final double NEAR = 4, NEAR_BIG = 6;
    /** One more note for each tier (docs/SOUND.md §4). */
    private static final float[] MOTIF = {1.0f, 1.26f, 1.5f, 2.0f};

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), STIRS = RawAnimation.begin().thenPlayAndHold("near"),
            RATTLES = RawAnimation.begin().thenPlay("refuse").thenPlayAndHold("near"), OPENS = RawAnimation.begin().thenPlay("open").thenLoop("opened"),
            IS_OPEN = RawAnimation.begin().thenLoop("opened"), EMPTY = RawAnimation.begin().thenPlayAndHold("empty");

    private static final Map<BlockPos, ChestView> VIEWS = new HashMap<>();
    private static @Nullable ClientLevel level;
    private static int ticks;

    static double now() {
        return ticks + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
    }

    static Collection<ChestView> all() {
        return VIEWS.values();
    }

    static @Nullable ChestView at(BlockPos pos) {
        return VIEWS.get(pos);
    }

    static void hear(ChestPayload news) {
        ClientLevel here = Minecraft.getInstance().level;
        if (here == null) return;
        if (here != level) forget(here);
        BlockState state = here.getBlockState(news.pos());
        // Its chunk may not have arrived. Then we are told again when we do something with it, and until then it looks shut.
        ChestView view = VIEWS.get(news.pos());
        if (state.getBlock() instanceof ChestBlock block && (view == null || view.kind != block.kind || view.facing != state.getValue(ChestBlock.FACING))) {
            view = new ChestView(news.pos(), block, state.getValue(ChestBlock.FACING));
            VIEWS.put(news.pos(), view);
        }
        if (view == null) {
            LATE.put(news.pos(), news);
            return;
        }
        int flew = view.flying.size();
        view.hear(news, now());
        switch (news.what()) {
            case OPENS, FRIEND -> sound(view, "chest.open." + view.kind.id.substring("chest_".length()), news.what() == ChestPayload.What.OPENS ? 0.9f : 0.5f, 1);
            case REFUSES -> sound(view, "chest.refuse", 0.7f, 1.2f);
            case IS -> {
                if (view.flying.size() > flew) sound(view, "chest.take", 0.5f, 1.1f);
            }
        }
    }

    /** News of chests whose chunk wasn't there yet. */
    private static final Map<BlockPos, ChestPayload> LATE = new HashMap<>();

    private static void forget(@Nullable ClientLevel now) {
        level = now;
        VIEWS.clear();
        LATE.clear();
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) forget(mc.level);
        if (mc.level == null || mc.isPaused()) return;
        ticks++;
        if (ticks % 10 == 0 && !LATE.isEmpty()) {
            for (ChestPayload news : java.util.List.copyOf(LATE.values())) {
                if (!(mc.level.getBlockState(news.pos()).getBlock() instanceof ChestBlock)) continue;
                LATE.remove(news.pos());
                hear(news);
            }
        }
        for (ChestView view : VIEWS.values()) {
            view.flying.removeIf(f -> ticks - f.since() > ChestRenderer.FLIGHT);
            if (view.open && ticks - view.openedAt < 90) presenting(mc.level, view);
        }
    }

    private static boolean passes(ChestView view, double at) {
        double age = ticks - view.openedAt;
        return age >= at && age - 1 < at;
    }

    private static void presenting(ClientLevel level, ChestView view) {
        for (ChestPayload.Item item : view.items) {
            double start = view.starts(item);
            Tier tier = ItemTiers.of(item.stack());
            int notes = tier == null ? 0 : tier.ordinal();
            for (int i = 0; i <= notes; i++) if (passes(view, start + 2 + i * 2)) sound(view, "chest.item", 0.8f, MOTIF[i]);
            if (tier == Tier.LEGENDARY && passes(view, start + 1)) sound(view, "chest.legendary", 0.7f, 1);
            if (item.count() > 1) for (int i = 0; i < 4; i++) if (passes(view, start + ChestView.RISE + i * 2)) sound(view, "chest.count", 0.5f, 1.2f + 0.15f * i);
            if (tier == null || !passes(view, start + ChestView.RISE - 1)) continue;
            Vec3 at = view.at(item, now());
            DustParticleOptions dust = new DustParticleOptions(new Vector3f((tier.color >> 16 & 255) / 255f, (tier.color >> 8 & 255) / 255f, (tier.color & 255) / 255f), 0.8f);
            for (int i = 0; i < 5 + 5 * tier.ordinal(); i++)
                level.addParticle(dust, at.x + level.random.nextGaussian() * 0.16, at.y + level.random.nextGaussian() * 0.16, at.z + level.random.nextGaussian() * 0.16, 0, 0.05, 0);
        }
    }

    private static void sound(ChestView view, String name, float volume, float pitch) {
        if (level == null) return;
        Vec3 at = Vec3.atCenterOf(view.pos);
        level.playLocalSound(at.x, at.y, at.z, SoundEvent.createVariableRangeEvent(KcIds.id(name)), SoundSource.BLOCKS, volume, pitch, false);
    }

    // ---- The model -------------------------------------------------------------------------------

    static PlayState pose(ChestBlockEntity chest, AnimationState<ChestBlockEntity> state) {
        ChestView view = at(chest.getBlockPos());
        var controller = state.getController();
        boolean friend = view != null && view.friendOpens(now());
        // Opening follows on what is there. Everything else goes over into the next softly.
        controller.transitionLength(view != null && (view.open && !view.items.isEmpty() || friend) ? 0 : 3);
        if (view != null && view.open) return state.setAndContinue(view.items.isEmpty() ? EMPTY : view.openedAt > ChestView.LONG_AGO ? OPENS : IS_OPEN);
        if (friend) return state.setAndContinue(OPENS);
        if (!near(chest)) return state.setAndContinue(IDLE);
        if (view == null || view.refusals == 0) return state.setAndContinue(STIRS);
        if (chest.rattled != view.refusals) {
            chest.rattled = view.refusals;
            controller.transitionLength(0);
            controller.forceAnimationReset();
        }
        return state.setAndContinue(RATTLES);
    }

    private static boolean near(ChestBlockEntity chest) {
        var player = Minecraft.getInstance().player;
        double reach = chest.kind() == ChestKind.BIG ? NEAR_BIG : NEAR;
        return player != null && !player.isSpectator() && player.position().distanceToSqr(Vec3.atBottomCenterOf(chest.getBlockPos())) < reach * reach;
    }
}
