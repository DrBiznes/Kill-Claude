package com.killclaude.rooms.content.frontier.hidden.short_fuse;

import com.killclaude.items.ItemKind;
import com.killclaude.physics.Push;
import com.killclaude.rooms.content.frontier.FrontierHorse;
import com.killclaude.rooms.content.frontier.FrontierModule;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Short Fuse's tool (README §5d): a bundle of sticks. Use it on a block to set one there with its fuse lit; sneak and use to cut
 * the fuse to 1, 3 or 6 seconds. A blast breaks marked rock, throws what is loose (sticks too), hurts enemies and hurts you for 1.
 */
public class Dynamite extends Item implements ItemKind.Kinded {
    public static final int MOST = 5;
    static final int[] FUSES = {20, 60, 120};
    static final double REACH = 3.6, STRENGTH = 9;
    static final float TO_ENEMIES = 14, TO_PLAYERS = 1;
    /** Which fuse everybody has cut theirs to; three seconds to begin with. */
    private static final Map<UUID, Integer> CUT = new HashMap<>();

    public Dynamite(Properties properties) {
        super(properties);
    }

    @Override
    public ItemKind kind() {
        return ItemKind.CONSUMABLE;
    }

    static int fuse(Player player) {
        return FUSES[CUT.getOrDefault(player.getUUID(), 1)];
    }

    /** Five again, however many are left. */
    public static void fill(ServerPlayer player) {
        Item sticks = FrontierModule.DYNAMITE.get();
        int has = player.getInventory().countItem(sticks);
        if (has < MOST) player.getInventory().add(new ItemStack(sticks, MOST - has));
    }

    private static void cut(Player player) {
        int next = (CUT.getOrDefault(player.getUUID(), 1) + 1) % FUSES.length;
        CUT.put(player.getUUID(), next);
        player.displayClientMessage(Component.translatable("killclaude.frontier.fuse", FUSES[next] / 20), true);
        player.playNotifySound(SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.7f, 1.4f);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player.isShiftKeyDown()) cut(player);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (context.getLevel() instanceof ServerLevel level && player instanceof ServerPlayer by) {
            if (player.isShiftKeyDown()) cut(player);
            else {
                Vec3 at = context.getClickLocation().add(Vec3.atLowerCornerOf(context.getClickedFace().getNormal()).scale(0.3));
                set(level, at, fuse(player), by);
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    /** A stick with its fuse lit, there. */
    public static FuseStick set(ServerLevel level, Vec3 at, int fuse, @Nullable ServerPlayer by) {
        FuseStick stick = new FuseStick(FrontierModule.FUSE_STICK.get(), level).lit(fuse, by);
        stick.setPos(at.x, at.y, at.z);
        level.addFreshEntity(stick);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.TNT_PRIMED, SoundSource.PLAYERS, 1, 1.3f);
        return stick;
    }

    static void blast(ServerLevel level, Vec3 at, @Nullable ServerPlayer by) {
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 3, 1);
        Push.blast(level, at, REACH + 1, STRENGTH, by);
        for (FuseStick other : level.getEntitiesOfClass(FuseStick.class, new AABB(at, at).inflate(REACH))) {
            Vec3 away = other.position().subtract(at);
            other.thrown((away.lengthSqr() < 0.01 ? new Vec3(0, 1, 0) : away.normalize()).add(0, 0.5, 0).scale(0.6));
        }
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(REACH))) {
            if (near.position().distanceTo(at) > REACH || near instanceof FrontierHorse) continue;
            Vec3 away = near.position().subtract(at);
            Vec3 push = (away.lengthSqr() < 0.01 ? new Vec3(0, 1, 0) : away.normalize()).add(0, 0.6, 0).scale(0.7);
            if (near instanceof ServerPlayer player) {
                if (player.isSpectator()) continue;
                player.hurt(level.damageSources().explosion(null, null), TO_PLAYERS);
                player.setDeltaMovement(player.getDeltaMovement().add(push));
                player.hurtMarked = true;
            } else {
                near.hurt(level.damageSources().explosion(null, by), TO_ENEMIES);
                near.setDeltaMovement(near.getDeltaMovement().add(push.scale(0.6)));
            }
        }
        Run run = RunManager.current();
        if (run == null) return;
        for (LiveSite live : run.sites()) {
            if (!live.site.id.equals(ShortFuse.ID)) continue;
            ShortFuse.blasted(live, at.subtract(Vec3.atLowerCornerOf(live.site.origin)));
        }
    }
}
