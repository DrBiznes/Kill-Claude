package com.killclaude.world.miniature.client;

import com.killclaude.KcIds;
import com.killclaude.meta.Worlds;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.world.miniature.MiniWorld;
import com.killclaude.world.miniature.Unveiled;
import com.killclaude.world.miniature.WorldTableBlock;
import com.killclaude.world.miniature.WorldTables;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.instance.InstancedAnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.RenderUtil;

/** A worktable, the sheet or the world on it, and its label, as the player at this computer has earned it (docs/HUB.md §4a). */
public final class WorldTableRenderer implements BlockEntityRenderer<WorldTableBlock.Table> {
    private static final ResourceLocation TABLE = KcIds.id("world_table"), SHEET = KcIds.id("world_sheet");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), UNFINISHED = RawAnimation.begin().thenLoop("unfinished"), REVEAL = RawAnimation.begin().thenPlayAndHold("reveal");
    /** When in the sheet's way up the world under it may show, and when the sheet is gone. In seconds. */
    private static final double WORLD_SHOWS = 0.6, SHEET_GONE = 1.2;
    private static final double TOP = 12 / 16.0;
    /** What is off in the first version of the hub: the tables stand a little crooked. In degrees. */
    private static final float CROOKED = 6;

    /** One model being drawn, with a clock of its own. */
    private static final class Piece implements GeoAnimatable {
        private final AnimatableInstanceCache cache = new InstancedAnimatableInstanceCache(this);
        private RawAnimation plays = IDLE;

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, 0, state -> state.setAndContinue(plays)));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }

        @Override
        public double getTick(Object ignored) {
            return RenderUtil.getCurrentTick();
        }
    }

    /** What is known of one table while it is loaded. */
    private static final class Seen {
        final Piece table = new Piece(), sheet = new Piece(), world = new Piece();
        /** Less than nothing until it has been drawn once: what a player finds on arriving has not just happened. */
        int stage = -1;
        /** When the sheet was last taken off, or 0. */
        long pulled;
    }

    private final Map<WorldTableBlock.Table, Seen> seen = new WeakHashMap<>();
    private final Map<ResourceLocation, GeoObjectRenderer<Piece>> models = new HashMap<>();
    private final Map<ResourceLocation, Boolean> made = new HashMap<>();
    private final WorldLabel label;

    private WorldTableRenderer(BlockEntityRendererProvider.Context context) {
        label = new WorldLabel(context.getFont());
    }

    public static void init(IEventBus modBus) {
        WorldTables.own = () -> MyProfile.get(Worlds.PART);
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(WorldTables.ENTITY.get(), WorldTableRenderer::new));
    }

    @Override
    public void render(WorldTableBlock.Table table, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        int index = table.getBlockState().getValue(WorldTableBlock.WORLD);
        Worlds mine = MyProfile.get(Worlds.PART);
        Level level = table.getLevel();
        if (level == null || !MiniWorld.stands(index, mine)) return;
        MiniWorld world = MiniWorld.ALL.get(index);
        Seen now = seen.computeIfAbsent(table, t -> new Seen());
        follow(now, MyProfile.get(Unveiled.PART).get(world.id()), level, Vec3.atBottomCenterOf(table.getBlockPos()).add(0, TOP, 0));

        double since = now.pulled == 0 ? SHEET_GONE : (Util.getMillis() - now.pulled) / 1000.0;
        // The sheet stays on a world whose model is still being made.
        boolean covered = now.stage == MiniWorld.COVERED || !made(world.model());
        now.sheet.plays = covered ? IDLE : REVEAL;
        now.world.plays = now.stage == MiniWorld.FINISHED ? IDLE : UNFINISHED;
        Direction faces = table.getBlockState().getValue(WorldTableBlock.FACING);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        // The models look north.
        pose.mulPose(Axis.YP.rotationDegrees(180 - faces.toYRot() + (level.dimension() == KcIds.HOMESTEAD_BEFORE ? CROOKED : 0)));
        draw(TABLE, now.table, pose, buffers, light, partial);
        pose.translate(0, TOP, 0);
        if (!covered && since >= WORLD_SHOWS) draw(world.model(), now.world, pose, buffers, light, partial);
        if (covered || since < SHEET_GONE) draw(SHEET, now.sheet, pose, buffers, light, partial);
        pose.popPose();
        label.draw(table, world, now.stage == MiniWorld.COVERED ? null : mine.get(world.id()), pose, buffers);
    }

    private boolean made(ResourceLocation model) {
        return made.computeIfAbsent(model, id -> Minecraft.getInstance().getResourceManager().getResource(id.withPath(path -> "geo/block/" + path + ".geo.json")).isPresent());
    }

    private static void follow(Seen now, int stage, Level level, Vec3 at) {
        if (stage == now.stage) return;
        if (now.stage == MiniWorld.COVERED && stage > MiniWorld.COVERED) {
            now.pulled = Util.getMillis();
            puff(level, at, ParticleTypes.POOF, 10, SoundEvents.WOOL_BREAK, 0.8f);
        } else {
            now.pulled = 0;
            if (now.stage == MiniWorld.UNFINISHED && stage == MiniWorld.FINISHED) puff(level, at, ParticleTypes.HAPPY_VILLAGER, 24, SoundEvents.PLAYER_LEVELUP, 1.4f);
        }
        now.stage = stage;
    }

    private static void puff(Level level, Vec3 at, ParticleOptions what, int many, SoundEvent sound, float pitch) {
        for (int i = 0; i < many; i++) {
            double a = level.random.nextDouble() * Math.PI * 2;
            level.addParticle(what, at.x + Math.cos(a) * 0.9, at.y + 0.1 + level.random.nextDouble() * 1.4, at.z + Math.sin(a) * 0.9, 0, 0.02, 0);
        }
        level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.BLOCKS, 0.7f, pitch, false);
    }

    private void draw(ResourceLocation model, Piece piece, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        pose.pushPose();
        // The library puts an object in the middle of a block, a little above its floor.
        pose.translate(-0.5, -0.51, -0.5);
        models.computeIfAbsent(model, WorldTableRenderer::model).render(pose, piece, buffers, null, null, light, partial);
        pose.popPose();
    }

    private static GeoObjectRenderer<Piece> model(ResourceLocation id) {
        GeoObjectRenderer<Piece> renderer = new GeoObjectRenderer<>(new DefaultedBlockGeoModel<>(id));
        ResourceLocation glow = id.withPath(path -> "textures/block/" + path + "_glowmask.png");
        if (Minecraft.getInstance().getResourceManager().getResource(glow).isPresent()) renderer.addRenderLayer(new AutoGlowingGeoLayer<>(renderer));
        return renderer;
    }

    @Override
    public AABB getRenderBoundingBox(WorldTableBlock.Table table) {
        return new AABB(table.getBlockPos()).inflate(2.5, 0, 2.5).expandTowards(0, 4, 0);
    }

    /** They are seen from the yard, all the way up. */
    @Override
    public int getViewDistance() {
        return 96;
    }
}
