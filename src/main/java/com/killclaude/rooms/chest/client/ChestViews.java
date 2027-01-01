package com.killclaude.rooms.chest.client;

import com.killclaude.KcIds;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import com.killclaude.physics.SableBridge;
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
import net.minecraft.core.particles.ParticleTypes;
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

    /** Ticks between two chimes of a shut chest. */
    private static final int CHIMES = 72;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), STIRS = RawAnimation.begin().thenPlayAndHold("near"), STRAINS = RawAnimation.begin().thenPlayAndHold("strain"),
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
            case OPENS -> {} // presenting
            case FRIEND -> sound(view, "chest.open." + view.kind.model().substring("chest_".length()), 0.5f, 1);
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
            if (!view.open) calling(mc, view);
        }
    }

    private static boolean passes(ChestView view, double at) {
        double age = ticks - view.openedAt;
        return age >= at && age - 1 < at;
    }

    /** A shut one glints and chimes now and then. The hidden ones too, which is how to find them. */
    private static void calling(Minecraft mc, ChestView view) {
        if (view.kind == ChestKind.SUPPLY || view.kind == ChestKind.BIG || mc.player == null) return;
        double far = mc.player.distanceToSqr(SableBridge.toWorld(mc.level, Vec3.atCenterOf(view.pos)));
        int turn = Math.floorMod(ticks + view.pos.hashCode(), CHIMES);
        if (far < 14 * 14 && turn == 0) sound(view, "chest.calls", 0.35f, 1);
        if (far > 48 * 48 || turn % 9 != 0) return;
        double half = view.kind.width / 32 + 0.1;
        mc.level.addParticle(dust(view.kind.glow, 0.7f), view.pos.getX() + 0.5 + (mc.level.random.nextDouble() * 2 - 1) * half, view.pos.getY() + mc.level.random.nextDouble() * view.kind.top(),
                view.pos.getZ() + 0.5 + (mc.level.random.nextDouble() * 2 - 1) * half, 0, 0.06, 0);
    }

    private static DustParticleOptions dust(int colour, float size) {
        return new DustParticleOptions(new Vector3f((colour >> 16 & 255) / 255f, (colour >> 8 & 255) / 255f, (colour & 255) / 255f), size);
    }

    /** The colour of a drop. White is Common, so what has no tier, like ammo and Patches, is the colour of sand. */
    static int colour(@Nullable Tier tier) {
        return tier == null ? 0xD8C08A : tier.color;
    }

    /** It flies open: dust from under it, and a shower in the colour of the best thing inside. */
    private static void bursts(ClientLevel level, ChestView view) {
        sound(view, "chest.burst", 0.6f, 1);
        double x = view.pos.getX() + 0.5, y = view.pos.getY(), z = view.pos.getZ() + 0.5;
        for (int i = 0; i < 12; i++) {
            double way = i * Math.PI / 6;
            level.addParticle(ParticleTypes.POOF, x + Math.cos(way) * view.kind.width / 32, y + 0.1, z + Math.sin(way) * view.kind.depth / 32, Math.cos(way) * 0.08, 0.02, Math.sin(way) * 0.08);
        }
        DustParticleOptions dust = dust(view.tier < 0 ? view.kind.glow : Tier.values()[view.tier].color, 1.1f);
        for (int i = 0; i < 14 + 8 * (view.tier + 1); i++) level.addParticle(dust, x + level.random.nextGaussian() * 0.3, y + view.kind.top() + level.random.nextDouble() * 0.6, z + level.random.nextGaussian() * 0.3, 0, 0.1, 0);
    }

    private static void presenting(ClientLevel level, ChestView view) {
        for (int i = 0; view.price > 0 && view.wind() > 0 && i < ChestView.COINS; i++) if (passes(view, ChestView.COIN + i)) sound(view, "chest.coin", 0.5f, 0.9f + 0.18f * i);
        if (passes(view, view.wind() + 0.5)) sound(view, "chest.open." + view.kind.model().substring("chest_".length()), 0.9f, 1);
        if (view.kind != ChestKind.SUPPLY && passes(view, view.bursts() + 0.5)) bursts(level, view);
        for (ChestPayload.Item item : view.items) {
            double lands = view.starts(item) + view.rise();
            Tier tier = ItemTiers.of(item.stack());
            int notes = tier == null ? 0 : tier.ordinal();
            // A drop keeps quiet about its tier's tune until it has landed.
            for (int i = 0; i <= notes; i++) if (passes(view, lands + i * 2)) sound(view, "chest.item", 0.8f, MOTIF[i]);
            if (passes(view, lands)) sound(view, "chest.burst", 0.45f, 1.5f);
            if (tier == Tier.LEGENDARY && passes(view, lands - 1)) sound(view, "chest.legendary", 0.7f, 1);
            if (item.count() > 1) for (int i = 0; i < 4; i++) if (passes(view, lands + i * 2)) sound(view, "chest.count", 0.5f, 1.2f + 0.15f * i);
            float up = view.up(item, now());
            if (up > 0 && up < 1) {
                Vec3 at = view.at(item, now());
                level.addParticle(dust(colour(tier), 0.9f), at.x, at.y, at.z, 0, 0.02, 0);
            }
            if (!passes(view, lands - 1)) continue;
            Vec3 at = view.at(item, now());
            DustParticleOptions dust = dust(colour(tier), 0.8f);
            for (int i = 0; i < 5 + 5 * notes; i++)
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
        if (view != null && view.winding(now())) return state.setAndContinue(STRAINS);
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
        return player != null && !player.isSpectator() && player.position().distanceToSqr(SableBridge.toWorld(player.level(), Vec3.atBottomCenterOf(chest.getBlockPos()))) < reach * reach;
    }
}
