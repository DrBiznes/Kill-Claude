package com.killclaude.world.miniature.client;

import com.killclaude.KcIds;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.meta.Branches;
import com.killclaude.meta.Worlds;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.world.miniature.MiniWorld;
import com.killclaude.world.miniature.Unveiled;
import com.killclaude.world.miniature.WorldTableBlock;
import com.killclaude.world.miniature.WorldTables;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.instance.InstancedAnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.RenderUtil;

/**
 * A worktable, the sheet or the world on it, its label, and the wool of its branches on the wall behind it, as the player at this
 * computer has earned them (docs/HUB.md §4a). A place whose world they can't know of yet is a bench with things on it.
 */
public final class WorldTableRenderer implements BlockEntityRenderer<WorldTableBlock.Table> {
    static final ResourceLocation TABLE = KcIds.id("world_table"), SHEET = KcIds.id("world_sheet");
    static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle"), UNFINISHED = RawAnimation.begin().thenLoop("unfinished"), REVEAL = RawAnimation.begin().thenPlayAndHold("reveal");
    /** When in the sheet's way up the world under it may show, and when the sheet is gone. In seconds. */
    private static final double WORLD_SHOWS = 0.6, SHEET_GONE = 1.2;
    private static final double TOP = 12 / 16.0;
    /** What is off in the first version of the hub: the tables stand a little crooked. In degrees. */
    private static final float CROOKED = 6;
    /** The wall is this far behind the middle of a table. A wool hangs on it as a cube this big, with this much from one to the next, at most so many in a row, the top row this high over the floor, under the beam: the card hangs lower. */
    private static final double WALL = 1.5, SWATCH = 0.44, STEP = 0.56, HIGHEST = 4.85;
    private static final int IN_A_ROW = 5;
    /** The peg of a branch that is not finished yet. */
    private static final double PEG = 0.12;
    /** What lies on a bench: a block, how big, and where on the top, from its middle. */
    private record Thing(BlockState what, float size, double x, double z, float turned) {}

    private static final List<List<Thing>> CLUTTER = List.of(
            List.of(new Thing(Blocks.BOOKSHELF.defaultBlockState(), 0.4f, -0.45, -0.2, 12), new Thing(Blocks.BOOKSHELF.defaultBlockState(), 0.34f, 0.2, 0.3, -30),
                    new Thing(Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false), 0.8f, 0.45, -0.4, 0), new Thing(Blocks.FLOWER_POT.defaultBlockState(), 0.8f, -0.4, 0.45, 0)),
            List.of(new Thing(Blocks.BARREL.defaultBlockState(), 0.45f, 0.3, -0.3, 20), new Thing(Blocks.POTTED_FERN.defaultBlockState(), 0.8f, -0.45, -0.35, 0),
                    new Thing(Blocks.SPRUCE_PLANKS.defaultBlockState(), 0.3f, -0.3, 0.35, 40), new Thing(Blocks.OAK_PLANKS.defaultBlockState(), 0.22f, 0.4, 0.4, 8)),
            List.of(new Thing(Blocks.CRAFTING_TABLE.defaultBlockState(), 0.42f, -0.35, 0.25, -15), new Thing(Blocks.CAKE.defaultBlockState(), 0.5f, 0.4, -0.35, 0),
                    new Thing(Blocks.WHITE_WOOL.defaultBlockState(), 0.25f, 0.35, 0.4, 30), new Thing(Blocks.STONE_BRICKS.defaultBlockState(), 0.25f, -0.4, -0.45, -10)));

    /** One model being drawn, with a clock of its own. */
    static final class Piece implements GeoAnimatable {
        private final AnimatableInstanceCache cache = new InstancedAnimatableInstanceCache(this);
        /** Null for one that stands still. */
        @Nullable RawAnimation plays = IDLE;

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, 0, state -> plays == null ? PlayState.STOP : state.setAndContinue(plays)));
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
        if (level == null) return;
        Direction faces = table.getBlockState().getValue(WorldTableBlock.FACING);
        float turn = 180 - faces.toYRot() + (level.dimension() == KcIds.HOMESTEAD_BEFORE ? CROOKED : 0);
        if (!MiniWorld.stands(index, mine)) {
            bench(table, turn, pose, buffers, light, partial);
            return;
        }
        MiniWorld world = MiniWorld.ALL.get(index);
        Seen now = seen.computeIfAbsent(table, t -> new Seen());
        follow(now, MyProfile.get(Unveiled.PART).get(world.id()), level, Vec3.atBottomCenterOf(table.getBlockPos()).add(0, TOP, 0));

        double since = now.pulled == 0 ? SHEET_GONE : (Util.getMillis() - now.pulled) / 1000.0;
        // The sheet stays on a world whose model is still being made.
        boolean covered = now.stage == MiniWorld.COVERED || !made(world.model());
        now.sheet.plays = covered ? IDLE : REVEAL;
        now.world.plays = now.stage == MiniWorld.FINISHED ? IDLE : UNFINISHED;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        // The models look north.
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        draw(TABLE, now.table, pose, buffers, light, partial);
        pose.translate(0, TOP, 0);
        if (!covered && since >= WORLD_SHOWS) draw(world.model(), now.world, pose, buffers, light, partial);
        if (covered || since < SHEET_GONE) draw(SHEET, now.sheet, pose, buffers, light, partial);
        pose.popPose();
        wool(table, world, faces, pose, buffers);
        label.draw(table, world, now.stage == MiniWorld.COVERED ? null : mine.get(world.id()), pose, buffers);
    }

    /** The table with what piles up on one that isn't in use. Which pile comes from where it stands. */
    private void bench(WorldTableBlock.Table table, float turn, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
        Seen now = seen.computeIfAbsent(table, t -> new Seen());
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        draw(TABLE, now.table, pose, buffers, light, partial);
        pose.translate(0, TOP, 0);
        BlockPos at = table.getBlockPos();
        for (Thing thing : CLUTTER.get(Math.floorMod(at.getX() * 31 + at.getZ(), CLUTTER.size()))) {
            pose.pushPose();
            pose.translate(thing.x, 0, thing.z);
            pose.mulPose(Axis.YP.rotationDegrees(thing.turned));
            pose.scale(thing.size, thing.size, thing.size);
            pose.translate(-0.5, 0, -0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(thing.what, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
    }

    /**
     * On the wall behind the table: a wool for each of the world's branches that the player has finished, and a peg for each of the
     * others. Rows from the top, each centered. A new branch gets its place by itself.
     */
    private static void wool(WorldTableBlock.Table table, MiniWorld world, Direction faces, PoseStack pose, MultiBufferSource buffers) {
        Layer layer = Layers.get(world.id());
        Level level = table.getLevel();
        if (layer == null || level == null) return;
        List<Wings.Wing> branches = layer.branches();
        Branches mine = MyProfile.get(Branches.PART);
        Direction back = faces.getOpposite(), along = faces.getClockWise();
        int light = LevelRenderer.getLightColor(level, table.getBlockPos().above(3));
        for (int i = 0; i < branches.size(); i++) {
            int row = i / IN_A_ROW, inRow = Math.min(IN_A_ROW, branches.size() - row * IN_A_ROW);
            boolean has = mine.has(branches.get(i).id());
            double size = has ? SWATCH : PEG, side = (i % IN_A_ROW - (inRow - 1) / 2.0) * STEP, out = WALL - size / 2 - 0.01;
            pose.pushPose();
            pose.translate(0.5 + back.getStepX() * out + along.getStepX() * side, HIGHEST - row * STEP - size / 2, 0.5 + back.getStepZ() * out + along.getStepZ() * side);
            pose.scale((float) size, (float) size, (float) size);
            pose.translate(-0.5, 0, -0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock((has ? branches.get(i).wool() : Blocks.SPRUCE_LOG).defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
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

    static GeoObjectRenderer<Piece> model(ResourceLocation id) {
        GeoObjectRenderer<Piece> renderer = new GeoObjectRenderer<>(new DefaultedBlockGeoModel<>(id));
        ResourceLocation glow = id.withPath(path -> "textures/block/" + path + "_glowmask.png");
        if (Minecraft.getInstance().getResourceManager().getResource(glow).isPresent()) renderer.addRenderLayer(new AutoGlowingGeoLayer<>(renderer));
        return renderer;
    }

    @Override
    public AABB getRenderBoundingBox(WorldTableBlock.Table table) {
        return new AABB(table.getBlockPos()).inflate(2.5, 0, 2.5).expandTowards(0, 5, 0);
    }

    /** They are seen from the road. */
    @Override
    public int getViewDistance() {
        return 96;
    }
}
