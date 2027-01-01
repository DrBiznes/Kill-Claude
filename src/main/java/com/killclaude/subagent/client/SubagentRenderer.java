package com.killclaude.subagent.client;

import com.killclaude.KcIds;
import com.killclaude.client.SpeechBubble;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.client.Holo;
import com.killclaude.ranch.life.HomePet;
import com.killclaude.ranch.life.Toy;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ForkEntity;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.LostEntity;
import com.killclaude.subagent.Outfit;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentSkin;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** One model for every kind, with only the gear of its own kind showing, painted in its skin. */
final class SubagentRenderer extends GeoEntityRenderer<SubagentEntity> {
    private static final Map<SubagentSkin, ResourceLocation> SKINS = new EnumMap<>(SubagentSkin.class);
    private static final String GEAR = "gear_", HURT = "hurt";
    private static final float ON_SHOULDER = 0.62f;

    static {
        for (SubagentSkin skin : SubagentSkin.values()) SKINS.put(skin, KcIds.id("textures/entity/subagent/" + skin.id() + ".png"));
    }

    private static final ItemStack BUNDLE = new ItemStack(Items.BUNDLE);

    private final ItemRenderer items;

    SubagentRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(KcIds.id("subagent")));
        this.items = context.getItemRenderer();
        this.shadowRadius = 0.3f;
        addRenderLayer(new ClothesLayer<>(this, ClothesLayer::pet));
    }

    @Override
    public ResourceLocation getTextureLocation(SubagentEntity pet) {
        return SKINS.get(pet.skin());
    }

    private static @Nullable Player carrier(SubagentEntity pet) {
        return pet.mode() == SubagentEntity.Mode.RIDE ? pet.owner() : null;
    }

    /** Not right in front of the eyes of whoever carries it. */
    @Override
    public boolean shouldRender(SubagentEntity pet, Frustum frustum, double x, double y, double z) {
        Minecraft game = Minecraft.getInstance();
        Player carrier = carrier(pet);
        if (carrier != null && carrier == game.getCameraEntity() && game.options.getCameraType().isFirstPerson()) return false;
        return super.shouldRender(pet, frustum, x, y, z);
    }

    /** Sits on the shoulder as it is drawn in this frame, not where it was at the last tick. */
    @Override
    public Vec3 getRenderOffset(SubagentEntity pet, float partialTick) {
        Vec3 lifted = pet.getVehicle() instanceof Toy toy ? RanchToys.carried(toy, partialTick) : null;
        if (lifted != null) return lifted.subtract(pet.getPosition(partialTick));
        Player carrier = carrier(pet);
        return carrier == null ? super.getRenderOffset(pet, partialTick) : SubagentEntity.shoulder(carrier, partialTick).subtract(pet.getPosition(partialTick));
    }

    @Override
    public void preRender(PoseStack pose, SubagentEntity pet, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int light, int overlay, int colour) {
        super.preRender(pose, pet, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        // No server knows those at home, so how their clothes are sewn and dyed comes from their owner's profile.
        if (pet instanceof RanchPet home && !isReRender) home.cut(MyProfile.get(Gear.PART).cut(home.key(), new Outfit(home.hat(), home.scarf(), home.back(), "")).cut());
        // The model is shared, so every bone is set for every pet.
        String own = GEAR + pet.kind().id();
        model.getBone("body").ifPresent(body -> {
            dress(body, own, pet.mode() == SubagentEntity.Mode.DOWN);
            // The four of a Fork keep the headset and not the satchel with the small ones in it.
            if (pet instanceof ForkEntity) model.getBone(GEAR + "fork_2").ifPresent(satchel -> satchel.setHidden(true));
            // Nobody wears two, and the Storm has one already.
            if (pet.kind() == SubagentKind.STORM && pet.hat() != null) model.getBone(own).ifPresent(hat -> hat.setHidden(true));
        });
    }

    private static void dress(GeoBone bone, String own, boolean down) {
        String name = bone.getName();
        if (name.startsWith(GEAR)) bone.setHidden(!name.equals(own) && !name.startsWith(own + "_"));
        if (name.equals(HURT)) bone.setHidden(!down);
        for (GeoBone child : bone.getChildBones()) dress(child, own, down);
    }

    @Override
    public void render(SubagentEntity pet, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        if (carrier(pet) != null) pose.scale(ON_SHOULDER, ON_SHOULDER, ON_SHOULDER);
        super.render(pet, yaw, partialTick, pose, buffers, light);
        if (pet.wrapped()) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partialTick, pet.yBodyRotO, pet.yBodyRot)));
            pose.translate(0, 0.92, 0.05);
            pose.scale(0.75f, 0.75f, 0.75f);
            items.renderStatic(BUNDLE, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, pet.level(), pet.getId());
            pose.popPose();
        }
        ItemStack held = pet.held();
        if (!held.isEmpty()) {
            float age = pet.tickCount + partialTick;
            pose.translate(0, 1.35 + Math.sin(age * 0.08) * 0.04, 0);
            pose.mulPose(Axis.YP.rotationDegrees(age * 2));
            pose.scale(0.5f, 0.5f, 0.5f);
            items.renderStatic(held, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, pet.level(), pet.getId());
        }
        pose.popPose();
        if (pet instanceof LostEntity lost) SpeechBubble.draw(pet, held.isEmpty() ? 1.2 : 1.6, lost.says().getString(), SpeechBubble.Look.PET, lost.saysFor() + partialTick, partialTick, pose, buffers, entityRenderDispatcher, getFont());
        if (pet instanceof HomePet home) SpeechBubble.draw(pet, held.isEmpty() ? 0.95 : 1.6, home.says().getString(), SpeechBubble.Look.PET, home.saysFor() + partialTick, partialTick, pose, buffers, entityRenderDispatcher, getFont());
    }

    /** Whether what floats over it is the ranch's hologram. */
    private static boolean atRanch(SubagentEntity pet) {
        return pet instanceof HomePet || !(pet instanceof LostEntity) && Ranch.at(pet);
    }

    @Override
    public boolean shouldShowName(SubagentEntity pet) {
        return atRanch(pet) ? pet == entityRenderDispatcher.crosshairPickEntity : super.shouldShowName(pet);
    }

    /** Over its hat, not across it. At the ranch it is a hologram with what it wears, and nothing at all while it speaks. */
    @Override
    protected void renderNameTag(SubagentEntity pet, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        if (atRanch(pet)) {
            if (pet instanceof HomePet home && !home.says().getString().isEmpty()) return;
            pose.pushPose();
            // Up as one sees it, and not in the world: whoever looks down at one at their feet would have it over the edge of the screen.
            double half = ClothesLayer.top(pet.kind()) / 32;
            pose.translate(0, half, 0);
            Holo.panel(pose, buffers, Math.sqrt(entityRenderDispatcher.distanceToSqr(pet)), half + (pet.hat() == null ? 0.25 : 0.5), about(pet));
            pose.popPose();
            return;
        }
        pose.pushPose();
        if (pet.hat() != null) pose.translate(0, ClothesLayer.top(pet.kind()) / 16 - 0.2, 0);
        super.renderNameTag(pet, name, pose, buffers, light, partialTick);
        pose.popPose();
    }

    /** Which friend it lives with, or null for one of your own. */
    private static @Nullable Component whose(SubagentEntity pet) {
        Minecraft game = Minecraft.getInstance();
        if (!(pet instanceof HomePet home) || game.player == null || home.whose() == null || home.of(game.player) || game.getConnection() == null) return null;
        var owner = game.getConnection().getPlayerInfo(home.whose());
        return owner == null ? null : Component.translatable("killclaude.ranch.life.whose", owner.getProfile().getName());
    }

    /** Its name, what it is, and what it wears. */
    private static Holo.Panel about(SubagentEntity pet) {
        Component whose = whose(pet);
        if (pet.wrapped()) return Holo.Panel.of(Component.translatable("killclaude.ranch.wrapped")).row(whose != null ? whose : Component.translatable("killclaude.ranch.wrapped.how", Component.keybind("key.use")));
        String tag = pet.tag();
        Holo.Panel panel = (tag.isEmpty() ? Holo.Panel.of(pet.kind().title()).row(pet.skin().title()) : Holo.Panel.of(Component.literal(tag)).row(Component.translatable("killclaude.ranch.name", pet.kind().title(), pet.skin().title())))
                .coloured(pet.skin() == SubagentSkin.STARRY ? 0xFFF2B632 : Ui.IVORY);
        if (whose != null) panel = panel.row(whose);
        GearSet whole = Outfit.whole(pet.hat(), pet.scarf(), pet.back());
        if (whole != null) return panel.row(Component.translatable("killclaude.ranch.outfit", whole.title()));
        for (Clothes piece : new Clothes[] {pet.hat(), pet.scarf(), pet.back()}) if (piece != null) panel = panel.row(piece.title());
        return panel;
    }

    static ResourceLocation texture(SubagentSkin skin) {
        return SKINS.get(skin);
    }
}
